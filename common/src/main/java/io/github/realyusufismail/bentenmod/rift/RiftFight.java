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
package io.github.realyusufismail.bentenmod.rift;

import io.github.realyusufismail.bentenmod.advancement.OmnitrixTriggers;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.core.item.NullVoidProjectorItem;
import io.github.realyusufismail.bentenmod.entity.DiagonEntity;
import io.github.realyusufismail.bentenmod.entity.HeartShrineEntity;
import io.github.realyusufismail.bentenmod.entity.RiftPortalEntity;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSavedData.ReturnPoint;
import io.github.realyusufismail.bentenmod.platform.Services;
import io.github.realyusufismail.bentenmod.worldgen.RiftWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Travel to and from the Diagon rift and the rules of the fight. This is the only place that
 * changes {@link RiftSavedData}.
 */
public final class RiftFight {
    /** A player this far under the arena's centre has fallen out of it. */
    private static final int FALL_DEPTH = 24;
    private static final int LEASH_RADIUS = 80;
    /** A return point this close above something is taken as it is: a jump, a slab, a stair. */
    private static final double SURFACE_REACH = 3.0;
    /** Facing north, from the arrival platform towards the centre. */
    private static final float ARRIVAL_YAW = 180.0F;
    /** How long the boss has to be missing from a loaded arena before the fight starts again. */
    public static final int BOSS_MISSING_TICKS = 100;
    public static final int CENTRE_GATE_DELAY_TICKS = 60;
    private static final int CENTRE_GATE_DISTANCE = 8;
    /** Sideways and upward speed of each dropped DNA. */
    private static final double LOOT_SPREAD = 0.12;
    private static final double LOOT_TOSS = 0.25;

    private RiftFight() {}

    public static boolean isRift(Level level) {
        return level.dimension().equals(RiftWorldgen.DIMENSION);
    }

    public static boolean enter(ServerPlayer player) {
        ServerLevel rift = player.server.getLevel(RiftWorldgen.DIMENSION);
        return rift != null && enter(player, rift, RiftArena.CENTRE);
    }

    /**
     * Sends a player to the arrival platform. The first one into an empty arena starts a fresh
     * fight, whether the last one was won or abandoned; anyone after that joins it.
     */
    public static boolean enter(ServerPlayer player, ServerLevel level, BlockPos centre) {
        player.stopRiding();
        RiftSavedData data = RiftSavedData.get(level);
        ReturnPoint from = player.serverLevel() == level ? null
                : new ReturnPoint(player.serverLevel().dimension().location(), player.getX(),
                        player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        if (level.players()
            .stream()
            .noneMatch(other -> other != player && other.isAlive() && !other.isSpectator())) {
            startFight(level, centre);
        }
        BlockPos arrival = RiftArena.arrival(centre);
        prepareArrival(level, arrival);
        if (!travel(player, level, Vec3.atBottomCenterOf(arrival), ARRIVAL_YAW, 0.0F)) {
            return false;
        }
        if (from != null) {
            data.setReturnPoint(player.getUUID(), from);
        }
        data.setKeyCarrier(player.getUUID(), carriesKey(player));
        if (data.putOff() && level.getDifficulty() == Difficulty.PEACEFUL) {
            tellPutOff(player);
        }
        return true;
    }

    /**
     * Puts the arena back together under a new fight id, pays out any loot the last fight still
     * owes and sets up the new one. Nobody has to be near: nothing here needs a loaded chunk
     * beforehand. On Peaceful the fight is put off: the arena and its exit gate, but no Diagon.
     */
    public static void startFight(ServerLevel level, BlockPos centre) {
        RiftSavedData data = RiftSavedData.get(level);
        data.setFightId(data.fightId() + 1);
        data.setArena(level.dimension().location());
        RiftArena.build(level, centre);
        // nobody is near yet: the chunks the loot lands in have to be waited for
        dropUnpaidLoot(level, Vec3.atBottomCenterOf(RiftArena.arrival(centre)), data, true);
        data.setPutOff(level.getDifficulty() == Difficulty.PEACEFUL);
        if (data.putOff()) {
            openArena(level, centre, data.fightId());
            data.setState(RiftSavedData.State.IDLE);
        } else {
            // without its boss there is no fight: the next one into the empty rift tries again
            data.setState(spawnFight(level, centre, data.fightId()) ? RiftSavedData.State.ACTIVE
                    : RiftSavedData.State.IDLE);
        }
        save(level);
    }

    /**
     * Everything a new fight puts into the arena: the exit gate, Diagon and his four heart shrines.
     *
     * @return false, leaving only the gate, when Diagon could not be added
     */
    public static boolean spawnFight(ServerLevel level, BlockPos centre, int fightId) {
        openArena(level, centre, fightId);
        DiagonEntity boss = EntityTypesInit.DIAGON.get().create(level);
        if (boss == null) {
            return false;
        }
        boss.setFightId(fightId);
        boss.setArenaCentre(centre);
        if (!level.addFreshEntity(boss)) {
            return false;
        }
        for (BlockPos spot : RiftArena.shrineSpots(centre)) {
            HeartShrineEntity shrine = EntityTypesInit.HEART_SHRINE.get().create(level);
            if (shrine != null) {
                shrine.setFightId(fightId);
                shrine.moveTo(Vec3.atBottomCenterOf(spot));
                level.addFreshEntity(shrine);
            }
        }
        return true;
    }

    /** Takes away what the last fight left and puts up the new one's exit gate. */
    private static void openArena(ServerLevel level, BlockPos centre, int fightId) {
        clearFightMobs(level, centre, null);
        exitGates(level, exitGateSpot(centre)).forEach(RiftPortalEntity::discard);
        exitGates(level, centreGateSpot(centre)).forEach(RiftPortalEntity::discard);
        addExitGate(level, exitGateSpot(centre), fightId);
    }

    private static void tellPutOff(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable("message.bentenmod.rift_peaceful"));
    }

    /** Fight mobs that are loaded go now; the rest go when they load. */
    private static void clearFightMobs(ServerLevel level, BlockPos centre, Entity keep) {
        level
            .getEntitiesOfClass(Mob.class, AABB.of(RiftArena.volume(centre)),
                    mob -> mob != keep && mob instanceof RiftMob fought && fought.getFightId() != 0)
            .forEach(Mob::discard);
    }

    private static List<RiftPortalEntity> exitGates(ServerLevel level, Vec3 spot) {
        return level.getEntitiesOfClass(RiftPortalEntity.class, new AABB(spot, spot).inflate(8.0),
                RiftPortalEntity::isExitGate);
    }

    private static void addExitGate(ServerLevel level, Vec3 spot, int fightId) {
        RiftPortalEntity gate = EntityTypesInit.RIFT_PORTAL.get().create(level);
        if (gate == null) {
            return;
        }
        gate.makeExitGate(fightId);
        gate.setPos(spot);
        level.addFreshEntity(gate);
        // one opening around a player must not whisk them away from the fight's reward
        for (ServerPlayer player : level.players()) {
            if (player.getBoundingBox().intersects(gate.getBoundingBox())) {
                player.setPortalCooldown(RiftPortalEntity.TRAVEL_DELAY_TICKS);
            }
        }
    }

    /** The arrival gate, and a while after the win a second one near the centre. */
    private static void keepExitGates(ServerLevel level, BlockPos centre, RiftSavedData data) {
        keepOneExitGate(level, exitGateSpot(centre), data.fightId());
        if (data.state() == RiftSavedData.State.WON
                && level.getGameTime() - data.wonAt() >= CENTRE_GATE_DELAY_TICKS) {
            keepOneExitGate(level, centreGateSpot(centre), data.fightId());
        }
    }

    /**
     * The gate and the fight id are saved separately, so a crash can leave the current fight with
     * no gate or with two.
     */
    private static void keepOneExitGate(ServerLevel level, Vec3 spot, int fightId) {
        BlockPos pos = BlockPos.containing(spot);
        // until its entities have loaded, a gate that is there can't be seen
        if (fightId == 0 || !level.areEntitiesLoaded(ChunkPos.asLong(pos))
                || !level.isPositionEntityTicking(pos)) {
            return;
        }
        List<RiftPortalEntity> gates =
                exitGates(level, spot).stream().filter(gate -> gate.fightId() == fightId).toList();
        if (gates.isEmpty()) {
            addExitGate(level, spot, fightId);
        } else {
            gates.subList(1, gates.size()).forEach(RiftPortalEntity::discard);
        }
    }

    /** The back of the arrival platform, clear of the spot players land on. */
    public static Vec3 exitGateSpot(BlockPos centre) {
        return Vec3.atBottomCenterOf(RiftArena.arrival(centre).south(3));
    }

    /** Where the gate opens after the win: clear of the DNA dropped at the centre. */
    public static Vec3 centreGateSpot(BlockPos centre) {
        return Vec3.atBottomCenterOf(centre.south(CENTRE_GATE_DISTANCE));
    }

    /**
     * Sends a player back where they came from, or to their respawn point or the world spawn when
     * that place is gone. A player whose trip is stopped stays put and keeps their return point.
     */
    public static boolean leave(ServerPlayer player) {
        player.stopRiding();
        RiftSavedData data = RiftSavedData.get(player.serverLevel());
        Destination destination = returnPointOf(player, data.returnPoint(player.getUUID()));
        if (destination == null) {
            destination = respawnPointOf(player);
        }
        if (destination == null) {
            destination = worldSpawn(player);
        }
        if (!travel(player, destination.level(), destination.spot(), destination.yaw(),
                destination.pitch())) {
            return false;
        }
        data.removeReturnPoint(player.getUUID());
        data.setKeyCarrier(player.getUUID(), false);
        return true;
    }

    private record Destination(ServerLevel level, Vec3 spot, float yaw, float pitch) {
    }

    private static Destination returnPointOf(ServerPlayer player, ReturnPoint point) {
        if (point == null) {
            return null;
        }
        ServerLevel target =
                player.server.getLevel(ResourceKey.create(Registries.DIMENSION, point.dimension()));
        if (target == null || isRift(target)) {
            return null;
        }
        Vec3 spot = landingSpot(target, player, new Vec3(point.x(), point.y(), point.z()));
        return spot == null ? null : new Destination(target, spot, point.yaw(), point.pitch());
    }

    private static Destination respawnPointOf(ServerPlayer player) {
        BlockPos respawn = player.getRespawnPosition();
        ServerLevel target = player.server.getLevel(player.getRespawnDimension());
        if (respawn == null || target == null || isRift(target)) {
            return null;
        }
        // true: leaving the rift must not use up a respawn anchor charge
        Optional<Vec3> found = Player.findRespawnPositionAndUseSpawnBlock(target, respawn,
                player.getRespawnAngle(), player.isRespawnForced(), true);
        Vec3 spot = found.map(wanted -> landingSpot(target, player, wanted)).orElse(null);
        return spot == null ? null : new Destination(target, spot, player.getRespawnAngle(), 0.0F);
    }

    private static Destination worldSpawn(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        Vec3 spawn = Vec3.atBottomCenterOf(overworld.getSharedSpawnPos());
        Vec3 spot =
                NullVoidProjectorItem.safeReturnSpot(overworld, player, spawn.x, spawn.y, spawn.z);
        return new Destination(overworld, spot, overworld.getSharedSpawnAngle(), 0.0F);
    }

    /**
     * The wanted spot if the player fits there with something close below, else a safe spot above
     * it and under any ceiling, else one below it. Null when the column has nothing to stand on.
     */
    private static Vec3 landingSpot(ServerLevel level, ServerPlayer player, Vec3 wanted) {
        AABB box = player.getType().getDimensions().makeBoundingBox(wanted);
        AABB under = new AABB(box.minX, box.minY - SURFACE_REACH, box.minZ, box.maxX, box.minY,
                box.maxZ);
        // collisions are only seen in chunks that are loaded
        BlockPos.betweenClosedStream(under).forEach(level::getChunk);
        if (level.noCollision(player, box)
                && level.getBlockCollisions(player, under).iterator().hasNext()) {
            return wanted;
        }
        Vec3 above =
                NullVoidProjectorItem.safeReturnSpot(level, player, wanted.x, wanted.y, wanted.z);
        boolean overCeiling = level.dimensionType().hasCeiling()
                && above.y >= level.getMinBuildHeight() + level.dimensionType().logicalHeight();
        if (above.y > level.getMinBuildHeight() && !overCeiling) {
            return above;
        }
        for (int y = (int) Math.floor(wanted.y) - 1; y > level.getMinBuildHeight(); y--) {
            Vec3 spot = new Vec3(wanted.x, y, wanted.z);
            BlockPos ground = BlockPos.containing(spot).below();
            AABB room = player.getType().getDimensions().makeBoundingBox(spot);
            if (level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                    && level.noCollision(player, room) && !level.containsAnyLiquid(room)) {
                return spot;
            }
        }
        return null;
    }

    public static void tick(ServerPlayer player) {
        if (isRift(player.serverLevel())) {
            tick(player, player.serverLevel(), RiftArena.CENTRE);
        }
    }

    /**
     * Puts a player who has left the arena, or is stuck inside a block, back on the arrival
     * platform, unhurt. It also looks after the fight: a missing boss, loot still owed and the exit
     * gates.
     */
    public static void tick(ServerPlayer player, ServerLevel level, BlockPos centre) {
        if (player.serverLevel() != level || player.isSpectator() || !player.isAlive()) {
            return;
        }
        RiftSavedData data = RiftSavedData.get(level);
        data.setKeyCarrier(player.getUUID(), carriesKey(player));
        watchForBoss(level, centre, data);
        // owed after a win: the server stopped between the death and the drop
        if (data.state() == RiftSavedData.State.WON
                && level.areEntitiesLoaded(ChunkPos.asLong(centre))) {
            dropUnpaidLoot(level, Vec3.atBottomCenterOf(centre), data, false);
        }
        keepExitGates(level, centre, data);
        double dx = player.getX() - (centre.getX() + 0.5);
        double dz = player.getZ() - (centre.getZ() + 0.5);
        if (player.getY() >= centre.getY() - FALL_DEPTH
                && dx * dx + dz * dz <= LEASH_RADIUS * LEASH_RADIUS && !player.isInWall()) {
            return;
        }
        BlockPos arrival = RiftArena.arrival(centre);
        prepareArrival(level, arrival);
        player.stopFallFlying();
        travel(player, level, Vec3.atBottomCenterOf(arrival), ARRIVAL_YAW, 0.0F);
        player.setPortalCooldown(RiftPortalEntity.TRAVEL_DELAY_TICKS);
        player.displayClientMessage(Component.translatable("message.bentenmod.rift_rescued"), true);
    }

    /**
     * A death in the rift leaves the key somewhere only that key can reach, so a player who was
     * carrying one and respawns without it gets another.
     */
    public static void onRespawn(ServerPlayer player) {
        boolean diedInRift = player.getLastDeathLocation()
            .map(GlobalPos::dimension)
            .filter(RiftWorldgen.DIMENSION::equals)
            .isPresent();
        if (!diedInRift) {
            return;
        }
        RiftSavedData data = RiftSavedData.get(player.serverLevel());
        data.removeReturnPoint(player.getUUID());
        if (!data.isKeyCarrier(player.getUUID())) {
            return;
        }
        data.setKeyCarrier(player.getUUID(), false);
        if (carriesKey(player)) {
            return;
        }
        ItemStack key = new ItemStack(ItemInit.RIFT_KEY.get());
        if (!player.getInventory().add(key)) {
            player.drop(key, false);
        }
        player.sendSystemMessage(Component.translatable("message.bentenmod.rift_key_returned"));
    }

    /** Fight id 0 means an entity that is not part of a fight, which is never stale. */
    public static boolean isStale(ServerLevel level, int fightId) {
        return fightId != 0 && fightId != RiftSavedData.get(level).fightId();
    }

    /** Whether a mob of that fight has no business being here: the fight is old, or won. */
    static boolean isOver(ServerLevel level, int fightId) {
        return isStale(level, fightId)
                || fightId != 0 && RiftSavedData.get(level).state() == RiftSavedData.State.WON;
    }

    /**
     * A fight whose boss has gone without dying, to a crash or a command, starts again. A dying or
     * changing boss is still there, and nothing is counted until the arena has loaded. A fight put
     * off for Peaceful starts the same way once the difficulty is up.
     */
    private static void watchForBoss(ServerLevel level, BlockPos centre, RiftSavedData data) {
        boolean waiting = data.putOff() && level.getDifficulty() != Difficulty.PEACEFUL;
        if (data.state() != RiftSavedData.State.ACTIVE && !waiting || !isArenaLoaded(level, centre)
                || !level
                    .getEntities(EntityTypesInit.DIAGON.get(),
                            boss -> boss.getFightId() == data.fightId())
                    .isEmpty()) {
            return;
        }
        if (data.bossMissingFor(level.getGameTime()) >= BOSS_MISSING_TICKS) {
            startFight(level, centre);
            if (data.putOff()) {
                level.players().forEach(RiftFight::tellPutOff);
            }
        }
    }

    private static boolean isArenaLoaded(ServerLevel level, BlockPos centre) {
        return level.isPositionEntityTicking(centre)
                && ChunkPos.rangeClosed(new ChunkPos(centre), RiftArena.RADIUS / 16)
                    .allMatch(chunk -> level.areEntitiesLoaded(chunk.toLong()));
    }

    /**
     * The killing blow has landed. What is owed is written down now, so that leaving during the
     * long death can't lose it, and everyone here has beaten him.
     */
    public static void onBossFalling(ServerLevel level, DiagonEntity boss) {
        if (!isCurrentBoss(level, boss)) {
            return;
        }
        oweReward(level);
        save(level);
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator()) {
                OmnitrixTriggers.EVENT.trigger(player, OmnitrixTriggers.EVENT_DIAGON_DEFEATED);
            }
        }
    }

    /** The death has played out: the fight is won, and one DNA per player drops at the centre. */
    public static void onBossDeath(ServerLevel level, DiagonEntity boss) {
        if (!isCurrentBoss(level, boss)) {
            return;
        }
        RiftSavedData data = RiftSavedData.get(level);
        oweReward(level);
        data.setState(RiftSavedData.State.WON);
        data.setWonAt(level.getGameTime());
        save(level);
        clearFightMobs(level, boss.getArenaCentre(), boss);
        dropUnpaidLoot(level, Vec3.atBottomCenterOf(boss.getArenaCentre()), data, false);
    }

    private static boolean isCurrentBoss(ServerLevel level, DiagonEntity boss) {
        RiftSavedData data = RiftSavedData.get(level);
        return data.state() == RiftSavedData.State.ACTIVE && boss.getFightId() != 0
                && boss.getFightId() == data.fightId()
                && level.dimension().location().equals(data.arena());
    }

    /**
     * One for each player here, the dead ones too, and never none. The debt only grows: those who
     * were counted at the last blow keep their share if they are gone when the death ends.
     */
    private static void oweReward(ServerLevel level) {
        RiftSavedData data = RiftSavedData.get(level);
        int here = (int) level.players().stream().filter(player -> !player.isSpectator()).count();
        data.setUnpaidLoot(Math.max(data.unpaidLoot(), Math.max(1, here)));
    }

    /**
     * @param wait whether to hold on until everything is written: needed where the entities of the
     *        chunks may not have loaded, since an ordinary save passes those chunks over
     */
    private static void dropUnpaidLoot(ServerLevel level, Vec3 spot, RiftSavedData data,
            boolean wait) {
        int owed = data.unpaidLoot();
        if (owed <= 0) {
            return;
        }
        floorUnder(level, BlockPos.containing(spot));
        for (int i = 0; i < owed; i++) {
            float angle = Mth.TWO_PI * i / owed;
            ItemEntity loot = new ItemEntity(level, spot.x, spot.y, spot.z,
                    new ItemStack(ItemInit.CELESTIALSAPIEN_DNA.get()), Mth.cos(angle) * LOOT_SPREAD,
                    LOOT_TOSS, Mth.sin(angle) * LOOT_SPREAD);
            loot.setUnlimitedLifetime();
            loot.setInvulnerable(true);
            loot.setDefaultPickUpDelay();
            level.addFreshEntity(loot);
        }
        // the items have to be on their way to disk before the fight says they were paid
        level.save(null, wait, level.noSave);
        data.setUnpaidLoot(0);
        save(level);
    }

    /**
     * The middle can be mined out. The loot scatters more than a block, so the blocks round the one
     * under it are filled too.
     */
    private static void floorUnder(ServerLevel level, BlockPos feet) {
        for (BlockPos floor : BlockPos.betweenClosed(feet.offset(-1, -1, -1),
                feet.offset(1, -1, 1))) {
            if (level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()) {
                level.setBlockAndUpdate(floor, Blocks.PRISMARINE_BRICKS.defaultBlockState());
            }
        }
    }

    /**
     * Writes the fight to disk at once: chunks and players are saved on their own schedule, and
     * after a crash the fight must not be older than they are.
     */
    private static void save(ServerLevel level) {
        level.getServer().overworld().getDataStorage().save();
    }

    /** By item, so that a renamed key counts. */
    private static boolean carriesKey(ServerPlayer player) {
        Set<Item> key = Set.of(ItemInit.RIFT_KEY.get());
        return player.containerMenu.getCarried().is(ItemInit.RIFT_KEY.get())
                || player.getInventory().hasAnyOf(key)
                || player.inventoryMenu.getCraftSlots().hasAnyOf(key);
    }

    /**
     * The platform can be mined and built on: a rescued player must neither fall for ever nor
     * arrive inside a block.
     */
    private static void prepareArrival(ServerLevel level, BlockPos feet) {
        BlockPos floor = feet.below();
        if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) {
            level.setBlockAndUpdate(floor, Blocks.PRISMARINE_BRICKS.defaultBlockState());
        }
        for (BlockPos pos : List.of(feet, feet.above())) {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static boolean travel(ServerPlayer player, ServerLevel level, Vec3 spot, float yaw,
            float pitch) {
        Services.PLATFORM.sendPortalTravelEffect(player);
        // Forge reports success even when another mod cancelled the trip
        if (!player.teleportTo(level, spot.x, spot.y, spot.z, Set.of(), yaw, pitch)
                || player.serverLevel() != level) {
            return false;
        }
        // A player without a live connection (tests) is not moved by teleportTo alone.
        player.moveTo(spot.x, spot.y, spot.z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        return true;
    }
}
