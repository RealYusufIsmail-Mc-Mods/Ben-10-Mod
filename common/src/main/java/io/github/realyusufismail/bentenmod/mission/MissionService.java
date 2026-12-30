/*
 * Copyright 2026 Yusuf Ismail
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.realyusufismail.bentenmod.mission;

import io.github.realyusufismail.bentenmod.advancement.OmnitrixTriggers;
import io.github.realyusufismail.bentenmod.entity.DittoCloneEntity;
import io.github.realyusufismail.bentenmod.entity.PlumberEntity;
import io.github.realyusufismail.bentenmod.entity.PrisonWardenEntity;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixService;
import io.github.realyusufismail.bentenmod.worldgen.PlumberOutposts;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Everything that happens to a mission. It all runs on the server: the mission screen only asks,
 * and each request is checked again here.
 */
public final class MissionService {
    public static final int MAX_ACTIVE = 3;
    public static final double PLUMBER_RANGE = 8.0;
    /** How near a helper has to be to share a kill, and how recently they have to have hit. */
    public static final double SHARE_RANGE = 32.0;
    public static final int SHARE_TICKS = 200;
    private static final int CHECK_TICKS = 20;
    private static final int OUTPOST_CHECK_TICKS = 40;

    /** Who has hit each mob lately, so a kill can be shared. */
    private static final Map<LivingEntity, Map<UUID, Hit>> HITS = new WeakHashMap<>();

    private record Hit(WeakReference<ServerPlayer> player, long at) {
    }

    public enum Status {
        OPEN,
        ACTIVE,
        READY,
        LOCKED,
        COOLDOWN,
        DONE
    }

    public enum Result {
        OK,
        UNKNOWN,
        NO_PLUMBER,
        LOCKED,
        ALREADY_ACTIVE,
        TOO_MANY,
        NOT_ACTIVE,
        NOT_READY,
        DEAD
    }

    private MissionService() {}

    public static long now(ServerPlayer player) {
        return player.serverLevel().getServer().overworld().getGameTime();
    }

    private static MissionSavedData data(ServerPlayer player) {
        return MissionSavedData.get(player.serverLevel());
    }

    // ------------------------------------------------------------------ what a player sees

    public static Status status(ServerPlayer player, ResourceLocation id) {
        Mission mission = Missions.get(id).orElse(null);
        if (mission == null) {
            return Status.LOCKED;
        }
        MissionSavedData.PlayerMissions state = data(player).of(player);
        if (state.isActive(id)) {
            return isReady(player, mission, state.active.get(id)) ? Status.READY : Status.ACTIVE;
        }
        if (state.timesDone(id) > 0) {
            if (!mission.repeatable()) {
                return Status.DONE;
            }
            if (cooldownLeft(player, id) > 0) {
                return Status.COOLDOWN;
            }
        }
        return mission.requires().stream().allMatch(required -> state.timesDone(required) > 0)
                ? Status.OPEN
                : Status.LOCKED;
    }

    /** Ticks until a repeatable mission can be taken again. */
    public static long cooldownLeft(ServerPlayer player, ResourceLocation id) {
        MissionSavedData.Done done = data(player).of(player).done.get(id);
        Mission mission = Missions.get(id).orElse(null);
        if (done == null || mission == null) {
            return 0;
        }
        return Math.max(0, done.at() + mission.cooldown() - now(player));
    }

    /** One count for each objective, capped at what it asks for. */
    public static int[] progress(ServerPlayer player, ResourceLocation id) {
        Mission mission = Missions.get(id).orElse(null);
        if (mission == null) {
            return new int[0];
        }
        MissionSavedData.Active active = data(player).of(player).active.get(id);
        int[] counts = new int[mission.objectives().size()];
        if (active == null) {
            return counts;
        }
        int[] stored = data(player).progress(active, mission.objectives());
        for (int i = 0; i < counts.length; i++) {
            Objective objective = mission.objectives().get(i);
            counts[i] = objective.type() == Objective.Type.COLLECT ? carried(player, objective)
                    : Math.min(stored[i], objective.count());
        }
        return counts;
    }

    public static int activeCount(ServerPlayer player) {
        return (int) data(player).of(player).active.keySet()
            .stream()
            .filter(id -> Missions.get(id).isPresent())
            .count();
    }

    // ------------------------------------------------------------------ requests

    public static Result accept(ServerPlayer player, ResourceLocation id) {
        if (!player.isAlive()) {
            return Result.DEAD;
        }
        if (Missions.get(id).isEmpty()) {
            return Result.UNKNOWN;
        }
        Optional<PlumberEntity> plumber = nearbyPlumber(player);
        if (plumber.isEmpty()) {
            return Result.NO_PLUMBER;
        }
        Status status = status(player, id);
        if (status == Status.ACTIVE || status == Status.READY) {
            return Result.ALREADY_ACTIVE;
        }
        if (status != Status.OPEN) {
            return Result.LOCKED;
        }
        if (activeCount(player) >= MAX_ACTIVE) {
            return Result.TOO_MANY;
        }
        Mission mission = Missions.get(id).orElseThrow();
        data(player).of(player).begin(id, mission.objectives().size());
        data(player).setDirty();
        plumber.get().accepted(player);
        update(player, (missionId, objective, count) -> count);
        return Result.OK;
    }

    public static Result drop(ServerPlayer player, ResourceLocation id) {
        if (data(player).of(player).active.remove(id) == null) {
            return Result.NOT_ACTIVE;
        }
        data(player).setDirty();
        return Result.OK;
    }

    public static Result turnIn(ServerPlayer player, ResourceLocation id) {
        if (!player.isAlive()) {
            return Result.DEAD;
        }
        Mission mission = Missions.get(id).orElse(null);
        if (mission == null) {
            return Result.UNKNOWN;
        }
        MissionSavedData.PlayerMissions state = data(player).of(player);
        MissionSavedData.Active active = state.active.get(id);
        if (active == null) {
            return Result.NOT_ACTIVE;
        }
        Optional<PlumberEntity> plumber = nearbyPlumber(player);
        if (plumber.isEmpty()) {
            return Result.NO_PLUMBER;
        }
        int[][] taken = handOver(player, mission);
        if (taken == null || !countsMet(player, mission, active)) {
            return Result.NOT_READY;
        }

        // closed before anything is handed out, so a second request finds nothing to turn in
        state.finish(id, now(player));
        data(player).setDirty();
        List<ItemStack> items = player.getInventory().items;
        List<ItemStack> offhand = player.getInventory().offhand;
        for (int i = 0; i < items.size(); i++) {
            items.get(i).shrink(taken[0][i]);
        }
        for (int i = 0; i < offhand.size(); i++) {
            offhand.get(i).shrink(taken[1][i]);
        }
        for (Mission.Reward reward : mission.rewards()) {
            // counted down by the size asked for: an empty stack reports 0 and would never end
            int size = Math.max(1, new ItemStack(reward.item()).getMaxStackSize());
            for (int left = reward.count(); left > 0; left -= size) {
                give(player, new ItemStack(reward.item(), Math.min(left, size)));
            }
        }
        player.giveExperiencePoints(mission.experience());
        player.inventoryMenu.broadcastChanges();
        plumber.get().rewarded(player);

        OmnitrixTriggers.EVENT.trigger(player, OmnitrixTriggers.EVENT_MISSION_COMPLETE);
        if (Missions.DATA.all().keySet().stream().allMatch(known -> state.timesDone(known) > 0)) {
            OmnitrixTriggers.EVENT.trigger(player, OmnitrixTriggers.EVENT_ALL_MISSIONS);
        }
        return Result.OK;
    }

    private static Optional<PlumberEntity> nearbyPlumber(ServerPlayer player) {
        return player.serverLevel()
            .getEntitiesOfClass(PlumberEntity.class, player.getBoundingBox().inflate(PLUMBER_RANGE),
                    plumber -> plumber.isAlive()
                            && plumber.distanceToSqr(player) <= PLUMBER_RANGE * PLUMBER_RANGE)
            .stream()
            .findFirst();
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (player.getInventory().add(stack) && stack.isEmpty()) {
            return;
        }
        ItemEntity dropped = player.drop(stack, false);
        if (dropped != null) {
            dropped.setNoPickUpDelay();
            dropped.setTarget(player.getUUID());
        }
    }

    // ------------------------------------------------------------------ objectives

    private static boolean isReady(ServerPlayer player, Mission mission,
            MissionSavedData.Active active) {
        return countsMet(player, mission, active) && handOver(player, mission) != null;
    }

    /** Whether every objective that is counted as it happens has been reached. */
    private static boolean countsMet(ServerPlayer player, Mission mission,
            MissionSavedData.Active active) {
        int[] progress = data(player).progress(active, mission.objectives());
        for (int i = 0; i < progress.length; i++) {
            Objective objective = mission.objectives().get(i);
            if (objective.type() != Objective.Type.COLLECT && progress[i] < objective.count()) {
                return false;
            }
        }
        return true;
    }

    /**
     * How much to take from each main inventory and offhand slot to meet every collect objective,
     * or null if the player does not carry enough. Worn armour is never taken.
     */
    @Nullable
    private static int[][] handOver(ServerPlayer player, Mission mission) {
        List<List<ItemStack>> pockets =
                List.of(player.getInventory().items, player.getInventory().offhand);
        int[][] taken = {new int[pockets.get(0).size()], new int[pockets.get(1).size()]};
        // exact items first, so a tag cannot use up what only one item can meet
        List<Objective> collect = mission.objectives()
            .stream()
            .filter(objective -> objective.type() == Objective.Type.COLLECT)
            .sorted(Comparator.comparing((Objective objective) -> objective.item().tag()))
            .toList();
        for (Objective objective : collect) {
            int needed = objective.count();
            for (int pocket = 0; pocket < pockets.size(); pocket++) {
                for (int slot = 0; slot < pockets.get(pocket).size() && needed > 0; slot++) {
                    ItemStack stack = pockets.get(pocket).get(slot);
                    if (objective.item().matches(stack)) {
                        int take = Math.min(needed, stack.getCount() - taken[pocket][slot]);
                        taken[pocket][slot] += take;
                        needed -= take;
                    }
                }
            }
            if (needed > 0) {
                return null;
            }
        }
        return taken;
    }

    private static int carried(ServerPlayer player, Objective objective) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (objective.item().matches(stack)) {
                count += stack.getCount();
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (objective.item().matches(stack)) {
                count += stack.getCount();
            }
        }
        return Math.min(count, objective.count());
    }

    /** A new count for one objective of one active mission. */
    private interface Step {
        int apply(ResourceLocation mission, Objective objective, int count);
    }

    /** Applies the step to every active objective and tells the player what changed. */
    private static void update(ServerPlayer player, Step step) {
        MissionSavedData data = data(player);
        List<Component> news = new ArrayList<>();
        data.of(player).active.forEach((id, active) -> {
            Mission mission = Missions.get(id).orElse(null);
            if (mission == null) {
                return;
            }
            int[] progress = data.progress(active, mission.objectives());
            MutableComponent changed = null;
            for (int i = 0; i < progress.length; i++) {
                Objective objective = mission.objectives().get(i);
                int count = objective.type() == Objective.Type.COLLECT ? carried(player, objective)
                        : Math.min(step.apply(id, objective, progress[i]), objective.count());
                if (count != progress[i]) {
                    if (count > progress[i]) {
                        changed = Component.empty()
                            .append(objective.describe())
                            .append(" " + count + "/" + objective.count());
                    }
                    progress[i] = count;
                    data.setDirty();
                }
            }
            if (!active.announced && isReady(player, mission, active)) {
                active.announced = true;
                data.setDirty();
                Component ready = Component.translatable("message.bentenmod.mission_ready",
                        Component.translatable(mission.title()));
                news.add(changed == null ? ready : changed.append(". ").append(ready));
            } else if (changed != null) {
                news.add(changed);
            }
        });
        if (!news.isEmpty()) {
            MutableComponent line = Component.empty().append(news.get(0));
            news.stream().skip(1).forEach(more -> line.append(", ").append(more));
            player.displayClientMessage(line, true);
        }
    }

    // ------------------------------------------------------------------ the world

    /** Fake players (machines, other mods' stand-ins) never make progress. */
    private static boolean isRealPlayer(@Nullable Entity entity) {
        return entity != null && entity.getClass() == ServerPlayer.class;
    }

    /** Called from each loader's damage hook. */
    public static void onHurt(LivingEntity target, DamageSource source) {
        if (target.level().isClientSide) {
            return;
        }
        ServerPlayer player = attacker(target, source);
        if (player != null) {
            HITS.computeIfAbsent(target, ignored -> new java.util.HashMap<>())
                .put(player.getUUID(),
                        new Hit(new WeakReference<>(player), target.level().getGameTime()));
        }
    }

    /** The real player behind a blow, counting projectiles and Ditto's clones. */
    @Nullable
    private static ServerPlayer attacker(LivingEntity target, DamageSource source) {
        Entity entity = source.getEntity();
        MinecraftServer server = target.getServer();
        if (entity instanceof DittoCloneEntity clone && server != null
                && clone.getOwnerUUID() != null) {
            entity = server.getPlayerList().getPlayer(clone.getOwnerUUID());
        }
        return isRealPlayer(entity) ? (ServerPlayer) entity : null;
    }

    /** Called from each loader's death hook, once the death can no longer be called off. */
    public static void onDeath(LivingEntity dead, DamageSource source) {
        if (dead.level().isClientSide) {
            return;
        }
        Map<UUID, Hit> hits = HITS.remove(dead);
        ServerPlayer killer = attacker(dead, source);
        // a fall or a fire that follows a player's blow is still their kill, as vanilla counts it
        if (killer == null && !(source.getEntity() instanceof ServerPlayer)
                && isRealPlayer(dead.getKillCredit())) {
            killer = (ServerPlayer) dead.getKillCredit();
        }
        if (killer == null || killer == dead) {
            return;
        }
        creditKill(killer, dead);
        if (hits == null) {
            return;
        }
        long now = dead.level().getGameTime();
        for (Hit hit : hits.values()) {
            ServerPlayer helper = hit.player().get();
            if (helper != null && !helper.getUUID().equals(killer.getUUID()) && !helper.isRemoved()
                    && helper.level() == dead.level() && now - hit.at() <= SHARE_TICKS
                    && helper.distanceToSqr(dead) <= SHARE_RANGE * SHARE_RANGE) {
                creditKill(helper, dead);
            }
        }
    }

    private static void creditKill(ServerPlayer player, LivingEntity dead) {
        ResourceLocation alien = OmnitrixService.snapshot(player).currentAlien();
        update(player, (id, objective, count) -> {
            boolean counts = switch (objective.type()) {
                case KILL -> objective.entity().matches(dead.getType());
                case CLEAR_PRISON_BLOCK -> dead instanceof PrisonWardenEntity;
                case TRANSFORM_KILL -> alien != null
                        && (objective.alien() == null || objective.alien().equals(alien))
                        && (objective.entity() == null ? dead instanceof Enemy
                                : objective.entity().matches(dead.getType()));
                default -> false;
            };
            return counts ? count + 1 : count;
        });
    }

    /** A mob went through the player's Null Void portal. */
    public static void onBanish(ServerPlayer player, Entity banished) {
        if (!isRealPlayer(player) || !(banished instanceof LivingEntity)) {
            return;
        }
        update(player,
                (id, objective,
                        count) -> objective.type() == Objective.Type.BANISH
                                && objective.entity().matches(banished.getType()) ? count + 1
                                        : count);
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % OUTPOST_CHECK_TICKS == 0) {
            PlumberOutposts.tick(player);
        }
        if (player.tickCount % CHECK_TICKS == 0 && !player.isSpectator()) {
            check(player);
        }
    }

    /** Looks at what can only be checked by looking: places visited and items carried. */
    public static void check(ServerPlayer player) {
        if (data(player).of(player).active.isEmpty()) {
            return;
        }
        update(player, (id, objective, count) -> {
            if (objective.type() != Objective.Type.VISIT || count >= objective.count()) {
                return count;
            }
            boolean there = objective.dimension() != null
                    ? player.level().dimension().location().equals(objective.dimension())
                    : !player.level()
                        .getEntities(player, player.getBoundingBox().inflate(objective.radius()),
                                entity -> entity.isAlive()
                                        && objective.entity().matches(entity.getType()))
                        .isEmpty();
            return there ? objective.count() : count;
        });
    }
}
