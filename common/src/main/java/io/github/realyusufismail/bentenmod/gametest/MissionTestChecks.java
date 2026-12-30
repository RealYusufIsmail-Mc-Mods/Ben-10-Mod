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
package io.github.realyusufismail.bentenmod.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.alien.Aliens;
import io.github.realyusufismail.bentenmod.core.init.BlockInit;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.core.item.NullVoidProjectorItem;
import io.github.realyusufismail.bentenmod.data.CodecJsonReloadListener;
import io.github.realyusufismail.bentenmod.entity.PlumberEntity;
import io.github.realyusufismail.bentenmod.mission.Mission;
import io.github.realyusufismail.bentenmod.mission.MissionMenu;
import io.github.realyusufismail.bentenmod.mission.MissionSavedData;
import io.github.realyusufismail.bentenmod.mission.MissionService;
import io.github.realyusufismail.bentenmod.mission.MissionService.Result;
import io.github.realyusufismail.bentenmod.mission.MissionService.Status;
import io.github.realyusufismail.bentenmod.mission.Missions;
import io.github.realyusufismail.bentenmod.mission.Objective;
import io.github.realyusufismail.bentenmod.rift.RiftFight;
import io.github.realyusufismail.bentenmod.worldgen.PlumberOutpostFeature;
import io.github.realyusufismail.bentenmod.worldgen.PlumberOutposts;
import io.github.realyusufismail.bentenmod.worldgen.RiftWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Plumber and his missions, run on each loader. The missions used are the shipped ones, and the
 * players are real server players that are not added to the level, so their kills count and no
 * far-off mob is despawned for them.
 */
public final class MissionTestChecks {
    private static final ResourceLocation LANDING = mission("clear_the_landing");
    private static final ResourceLocation PRISONERS = mission("escaped_prisoners");
    private static final ResourceLocation RECORDS = mission("lost_records");
    private static final ResourceLocation PRISON_BLOCK = mission("prison_block");
    private static final ResourceLocation HEAVY_HITTER = mission("heavy_hitter");
    private static final ResourceLocation WAR_MACHINES = mission("war_machines");
    private static final ResourceLocation GHOST = mission("ghost_in_the_fortress");
    private static final ResourceLocation DIAGON = mission("diagon");

    private MissionTestChecks() {}

    private static ResourceLocation mission(String name) {
        return BenTenMod.getModIdAndName(name);
    }

    // ------------------------------------------------------------------ data

    public static void missionsShipped(GameTestHelper helper) {
        List<ResourceLocation> expected = List.of(LANDING, PRISONERS, RECORDS, PRISON_BLOCK,
                HEAVY_HITTER, WAR_MACHINES, GHOST, DIAGON);
        List<ResourceLocation> loaded = Missions.ordered().stream().map(Map.Entry::getKey).toList();
        helper.assertTrue(loaded.equals(expected), "shipped missions loaded as " + loaded);
        helper.assertTrue(Missions.DATA.skipped().isEmpty(),
                "missions were skipped: " + Missions.DATA.skipped());
        long repeatable = Missions.DATA.all().values().stream().filter(Mission::repeatable).count();
        helper.assertTrue(repeatable >= 3, "only " + repeatable + " missions can be repeated");

        Set<Item> bossDrops = Set.of(ItemInit.CELESTIALSAPIEN_DNA.get(),
                ItemInit.ECTONURITE_SHARD.get(), ItemInit.VILGAX_CORE.get(),
                ItemInit.MASTER_CONTROL.get(), ItemInit.RIFT_KEY.get(), ItemInit.KRAAB_CLAW.get(),
                ItemInit.TECHADON_CORE.get(), ItemInit.CELL_KEY.get());
        Missions.DATA.all().forEach((id, mission) -> {
            mission.requires()
                .forEach(required -> helper.assertTrue(Missions.get(required).isPresent(),
                        id + " requires the unknown " + required));
            mission.rewards().forEach(reward -> {
                helper.assertTrue(reward.item() != Items.AIR, id + " rewards nothing");
                helper.assertTrue(!bossDrops.contains(reward.item()),
                        id + " hands out a boss drop");
            });
            for (Objective objective : mission.objectives()) {
                if (objective.entity() != null && objective.entity().tag()) {
                    var tag = TagKey.create(Registries.ENTITY_TYPE, objective.entity().id());
                    helper.assertTrue(
                            BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(tag).iterator().hasNext(),
                            id + " names the empty tag " + objective.entity().id());
                }
                if (objective.alien() != null) {
                    helper.assertTrue(Aliens.DATA.get(objective.alien()).isPresent(),
                            id + " names the unknown alien " + objective.alien());
                }
                if (objective.dimension() != null) {
                    helper.assertTrue(
                            helper.getLevel()
                                .registryAccess()
                                .registryOrThrow(Registries.DIMENSION_TYPE)
                                .containsKey(objective.dimension()),
                            id + " names the unknown dimension " + objective.dimension());
                }
            }
        });
        helper.succeed();
    }

    public static void missionsBrokenFileIsSkipped(GameTestHelper helper) {
        String good = """
                {"title": "Good", "objectives": [{"type": "clear_prison_block"}]}""";
        Map<String, String> broken = Map.of("unknown_type", """
                {"title": "t", "objectives": [{"type": "kill", "entity": "minecraft:pig"},
                 {"type": "dance"}]}""", "unknown_item", """
                {"title": "t", "objectives": [{"type": "clear_prison_block"}],
                 "rewards": {"items": [{"item": "minecraft:no_such_item"}]}}""", "unknown_entity",
                """
                        {"title": "t", "objectives": [{"type": "kill", "entity": "a:b"}]}""",
                "misspelt_field", """
                        {"title": "t", "repeatble": true,
                         "objectives": [{"type": "clear_prison_block"}]}""", "bad_count", """
                        {"title": "t", "objectives": [{"type": "clear_prison_block",
                         "count": "many"}]}""", "no_objectives", """
                        {"title": "t", "objectives": []}""", "not_an_object", "[1, 2]",
                "air_reward", """
                        {"title": "t", "objectives": [{"type": "clear_prison_block"}],
                         "rewards": {"items": [{"item": "minecraft:air"}]}}""", "air_icon", """
                        {"title": "t", "icon": "minecraft:air",
                         "objectives": [{"type": "clear_prison_block"}]}""", "air_collect", """
                        {"title": "t",
                         "objectives": [{"type": "collect", "item": "minecraft:air"}]}""");
        Map<ResourceLocation, JsonElement> files = new LinkedHashMap<>();
        broken.forEach((name, json) -> files.put(mission(name), JsonParser.parseString(json)));
        files.put(mission("good"), JsonParser.parseString(good));
        var listener = new CodecJsonReloadListener<>("missions", Mission.CODEC);
        listener.load(files);
        helper.assertTrue(listener.all().keySet().equals(Set.of(mission("good"))),
                "loaded " + listener.all().keySet());
        helper.assertTrue(listener.skipped().size() == broken.size(),
                "skipped " + listener.skipped());
        helper.succeed();
    }

    // ------------------------------------------------------------------ each objective type

    public static void missionKill(GameTestHelper helper) {
        PlumberEntity plumber = postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        helper.assertTrue(MissionService.accept(player, LANDING) == Result.OK, "not accepted");
        helper.assertTrue(MissionService.accept(player, LANDING) == Result.ALREADY_ACTIVE,
                "accepted twice");
        for (int i = 1; i <= 4; i++) {
            helper.assertTrue(MissionService.turnIn(player, LANDING) == Result.NOT_READY,
                    "turned in too early");
            kill(helper, player, mob(helper, EntityType.PIG));
            kill(helper, player, mob(helper, EntityTypesInit.LEPIDOPTERAN.get()));
            expectProgress(helper, player, LANDING, i);
        }
        helper.assertTrue(MissionService.status(player, LANDING) == Status.READY, "not ready");
        int experience = player.totalExperience;
        helper.assertTrue(MissionService.turnIn(player, LANDING) == Result.OK, "not turned in");
        helper.assertTrue(count(player, ItemInit.PLUMBER_HELMET.get()) == 1
                && count(player, ItemInit.TAYDENITE.get()) == 2, "wrong rewards");
        // The advancement for a first mission pays experience of its own.
        helper.assertTrue(player.totalExperience >= experience + 40, "no experience");
        helper.assertTrue(MissionService.status(player, LANDING) == Status.DONE, "not done");
        GameTestChecks.assertAdvancement(helper, player, "story/first_mission");
        plumber.discard();
        finish(helper);
    }

    public static void missionBanish(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        done(player, LANDING);
        helper.assertTrue(MissionService.accept(player, PRISONERS) == Result.OK, "not accepted");
        MissionService.onBanish(player, mob(helper, EntityType.PIG));
        expectProgress(helper, player, PRISONERS, 0);
        for (int i = 1; i <= 5; i++) {
            MissionService.onBanish(player, mob(helper, EntityTypesInit.NULL_VOID_PRISONER.get()));
            expectProgress(helper, player, PRISONERS, i);
        }
        turnInFor(helper, player, PRISONERS, ItemInit.TAYDENITE.get(), 6);
        finish(helper);
    }

    public static void missionCollect(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        done(player, LANDING);
        helper.assertTrue(MissionService.accept(player, RECORDS) == Result.OK, "not accepted");
        expectProgress(helper, player, RECORDS, 0);
        helper.assertTrue(MissionService.turnIn(player, RECORDS) == Result.NOT_READY,
                "turned in with nothing to hand over");
        player.getInventory().add(new ItemStack(ItemInit.PLUMBER_DATA_CORE.get(), 3));
        MissionService.check(player);
        expectProgress(helper, player, RECORDS, 1);
        turnInFor(helper, player, RECORDS, ItemInit.PLUMBER_CHESTPLATE.get(), 1);
        helper.assertTrue(count(player, ItemInit.PLUMBER_DATA_CORE.get()) == 2,
                "one data core should have been handed over");
        finish(helper);
    }

    public static void missionPrisonBlock(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        done(player, PRISONERS);
        helper.assertTrue(MissionService.accept(player, PRISON_BLOCK) == Result.OK, "not accepted");
        kill(helper, player, mob(helper, EntityTypesInit.PRISON_WARDEN.get()));
        expectProgress(helper, player, PRISON_BLOCK, 1);
        turnInFor(helper, player, PRISON_BLOCK, ItemInit.TAYDENITE.get(), 10);
        finishAndSweep(helper);
    }

    public static void missionTransformKill(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        done(player, RECORDS);
        helper.assertTrue(MissionService.accept(player, HEAVY_HITTER) == Result.OK, "not accepted");
        kill(helper, player, mob(helper, EntityTypesInit.FOREVER_KNIGHT.get()));
        expectProgress(helper, player, HEAVY_HITTER, 0);
        GameTestChecks.becomeFourArms(helper, player);
        kill(helper, player, mob(helper, EntityType.PIG));
        expectProgress(helper, player, HEAVY_HITTER, 0);
        for (int i = 1; i <= 5; i++) {
            kill(helper, player, mob(helper, EntityTypesInit.FOREVER_KNIGHT.get()));
            expectProgress(helper, player, HEAVY_HITTER, i);
        }
        turnInFor(helper, player, HEAVY_HITTER, ItemInit.PLUMBER_BOOTS.get(), 1);
        finishAndSweep(helper);
    }

    /** Both ways of visiting: a mob to be near, and a dimension to be in. */
    public static void missionVisit(GameTestHelper helper) {
        postedPlumber(helper);
        UUID uuid = UUID.randomUUID();
        ServerPlayer player = player(helper, helper.getLevel(), uuid, new BlockPos(1, 2, 1));
        done(player, PRISON_BLOCK);
        helper.assertTrue(MissionService.accept(player, GHOST) == Result.OK, "not accepted");
        MissionService.check(player);
        helper.assertTrue(MissionService.progress(player, GHOST)[0] == 0, "found too early");
        Mob ghost = mob(helper, EntityTypesInit.ZS_SKAYR_ENTITY.get());
        MissionService.check(player);
        helper.assertTrue(MissionService.progress(player, GHOST)[0] == 1, "not seen nearby");
        kill(helper, player, ghost);
        turnInFor(helper, player, GHOST, ItemInit.PLUMBER_BLASTER.get(), 1);
        finishAndSweep(helper);
    }

    /** Forge only: Fabric's test server loads no custom dimensions. */
    public static void missionVisitDimension(GameTestHelper helper) {
        postedPlumber(helper);
        UUID uuid = UUID.randomUUID();
        ServerPlayer player = player(helper, helper.getLevel(), uuid, new BlockPos(1, 2, 1));
        done(player, GHOST);
        done(player, WAR_MACHINES);
        helper.assertTrue(MissionService.accept(player, DIAGON) == Result.OK, "not accepted");
        MissionService.check(player);
        helper.assertTrue(MissionService.progress(player, DIAGON)[0] == 0, "visited from here");
        ServerLevel rift = helper.getLevel().getServer().getLevel(RiftWorldgen.DIMENSION);
        helper.assertTrue(rift != null && RiftFight.isRift(rift), "no rift");
        MissionService.check(player(helper, rift, uuid, new BlockPos(1, 2, 1)));
        helper.assertTrue(MissionService.progress(player, DIAGON)[0] == 1, "rift not counted");
        var diagon = EntityTypesInit.DIAGON.get().create(helper.getLevel());
        MissionService.onDeath(diagon, player.damageSources().playerAttack(player));
        turnInFor(helper, player, DIAGON, ItemInit.TAYDENITE.get(), 32);
        finishAndSweep(helper);
    }

    // ------------------------------------------------------------------ rules

    /** Repeated clicks and a second Plumber hand out nothing more; the badge hands out nothing. */
    public static void missionRewardsOnlyOnce(GameTestHelper helper) {
        PlumberEntity plumber = postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        done(player, LANDING);
        MissionMenu menu = new MissionMenu(1, player.getInventory(), plumber);
        var row = menu.entries()
            .stream()
            .filter(entry -> entry.id().equals(RECORDS))
            .findFirst()
            .orElseThrow();
        helper.assertTrue(row.status() == Status.OPEN && menu.atPlumber(), "row " + row.status());
        helper.assertTrue(menu.clickMenuButton(player, row.row()), "row not selected");
        helper.assertTrue(menu.clickMenuButton(player, MissionMenu.ACCEPT), "not accepted");
        player.getInventory().add(new ItemStack(ItemInit.PLUMBER_DATA_CORE.get(), 2));

        MissionMenu badge = new MissionMenu(2, player.getInventory());
        badge.clickMenuButton(player, row.row());
        helper.assertTrue(!badge.atPlumber() && !badge.clickMenuButton(player, MissionMenu.TURN_IN),
                "the badge turned it in");

        // no click on a stand-in may take it
        menu.clicked(row.row(), 0, ClickType.PICKUP, player);
        menu.quickMoveStack(player, row.row());
        helper.assertTrue(menu.getCarried().isEmpty() && menu.getSlot(row.row()).hasItem(),
                "a stand-in was taken");

        helper.assertTrue(menu.clickMenuButton(player, MissionMenu.TURN_IN), "not turned in");
        helper.assertTrue(!menu.clickMenuButton(player, MissionMenu.TURN_IN), "turned in twice");
        PlumberEntity second = plumberAt(helper, new BlockPos(1, 2, 2));
        helper.assertTrue(!new MissionMenu(3, player.getInventory(), second).clickMenuButton(player,
                MissionMenu.TURN_IN), "turned in to a second Plumber");
        helper.assertTrue(MissionService.turnIn(player, RECORDS) == Result.NOT_ACTIVE,
                "turned in a third time");
        helper.assertTrue(count(player, ItemInit.PLUMBER_CHESTPLATE.get()) == 1
                && count(player, ItemInit.TAYDENITE.get()) == 4
                && count(player, ItemInit.PLUMBER_DATA_CORE.get()) == 1, "rewarded twice");
        finish(helper);
    }

    public static void missionFullInventoryDrops(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        helper.assertTrue(MissionService.accept(player, LANDING) == Result.OK, "not accepted");
        for (int i = 0; i < 4; i++) {
            kill(helper, player, mob(helper, EntityTypesInit.NULL_GUARDIAN.get()));
        }
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            player.getInventory().items.set(i, new ItemStack(Blocks.DIRT, 64));
        }
        helper.assertTrue(MissionService.turnIn(player, LANDING) == Result.OK, "not turned in");
        List<ItemEntity> dropped = helper.getLevel()
            .getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4.0));
        int helmets = dropped.stream()
            .filter(item -> item.getItem().is(ItemInit.PLUMBER_HELMET.get()))
            .mapToInt(item -> item.getItem().getCount())
            .sum();
        int taydenite = dropped.stream()
            .filter(item -> item.getItem().is(ItemInit.TAYDENITE.get()))
            .mapToInt(item -> item.getItem().getCount())
            .sum();
        dropped.forEach(ItemEntity::discard);
        helper.assertTrue(helmets == 1 && taydenite == 2,
                "dropped " + helmets + " helmets and " + taydenite + " taydenite");
        finishAndSweep(helper);
    }

    public static void missionLimitOfThree(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        done(player, LANDING);
        done(player, RECORDS);
        state(player).finish(PRISONERS, MissionService.now(player) - 24000);
        state(player).finish(PRISON_BLOCK, MissionService.now(player) - 48000);
        helper.assertTrue(MissionService.accept(player, RECORDS) == Result.LOCKED,
                "a finished mission was taken again");
        state(player).begin(mission("from_a_removed_pack"), 1);
        helper.assertTrue(MissionService.activeCount(player) == 0, "an unknown mission counted");
        helper.assertTrue(MissionService.accept(player, PRISON_BLOCK) == Result.OK, "first");
        helper.assertTrue(MissionService.accept(player, HEAVY_HITTER) == Result.OK, "second");
        helper.assertTrue(MissionService.accept(player, PRISONERS) == Result.OK, "third");
        helper.assertTrue(MissionService.accept(player, GHOST) == Result.TOO_MANY,
                "a fourth mission was taken");
        helper.assertTrue(MissionService.drop(player, PRISONERS) == Result.OK, "not dropped");
        helper.assertTrue(MissionService.accept(player, GHOST) == Result.OK,
                "dropping made no room");
        finish(helper);
    }

    public static void missionRequirementsAndCooldown(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        helper.assertTrue(MissionService.status(player, PRISONERS) == Status.LOCKED, "open");
        helper.assertTrue(MissionService.accept(player, PRISONERS) == Result.LOCKED, "taken");
        done(player, LANDING);
        helper.assertTrue(MissionService.status(player, PRISONERS) == Status.OPEN, "still shut");

        helper.assertTrue(MissionService.accept(player, PRISONERS) == Result.OK, "not accepted");
        for (int i = 0; i < 5; i++) {
            MissionService.onBanish(player, mob(helper, EntityTypesInit.NULL_VOID_PRISONER.get()));
        }
        helper.assertTrue(MissionService.turnIn(player, PRISONERS) == Result.OK, "not turned in");
        helper.assertTrue(MissionService.status(player, PRISONERS) == Status.COOLDOWN
                && MissionService.cooldownLeft(player, PRISONERS) == 24000, "no cooldown");
        helper.assertTrue(MissionService.accept(player, PRISONERS) == Result.LOCKED,
                "taken during the cooldown");
        state(player).finish(PRISONERS, MissionService.now(player) - 24000);
        helper.assertTrue(MissionService.status(player, PRISONERS) == Status.OPEN,
                "the cooldown did not end");
        helper.assertTrue(MissionService.accept(player, PRISONERS) == Result.OK, "not again");
        expectProgress(helper, player, PRISONERS, 0);
        finish(helper);
    }

    public static void missionSaveAndLoad(GameTestHelper helper) {
        helper.assertTrue(MissionSavedData.load(new CompoundTag())
            .save(new CompoundTag())
            .getList("players", 10)
            .isEmpty(), "an old save did not load empty");

        CompoundTag player = new CompoundTag();
        player.putUUID("player", UUID.randomUUID());
        ListTag active = new ListTag();
        for (String id : List.of("bentenmod:escaped_prisoners", "gone:mission")) {
            CompoundTag entry = new CompoundTag();
            entry.putString("id", id);
            entry.putIntArray("progress", new int[] {3});
            entry.putBoolean("announced", false);
            if (id.startsWith("bentenmod:")) {
                ListTag keys = new ListTag();
                keys.add(StringTag.valueOf("banish bentenmod:null_void_prisoner"));
                entry.put("keys", keys);
            }
            active.add(entry);
        }
        player.put("active", active);
        ListTag finished = new ListTag();
        CompoundTag record = new CompoundTag();
        record.putString("id", "gone:other");
        record.putInt("count", 2);
        record.putLong("at", 99L);
        finished.add(record);
        player.put("done", finished);
        CompoundTag saved = new CompoundTag();
        ListTag players = new ListTag();
        players.add(player);
        saved.put("players", players);
        saved.putLongArray("outposts", new long[] {new BlockPos(4, 70, -9).asLong()});

        MissionSavedData loaded = MissionSavedData.load(saved);
        CompoundTag again = loaded.save(new CompoundTag());
        helper.assertTrue(again.equals(saved), "saved as " + again);
        helper.assertTrue(loaded.hasOutpost(new BlockPos(4, 70, -9)), "outpost forgotten");
        helper.succeed();
    }

    public static void missionAwayFromPlumber(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        helper.assertTrue(MissionService.accept(player, LANDING) == Result.OK, "not accepted");
        for (int i = 0; i < 4; i++) {
            kill(helper, player, mob(helper, EntityTypesInit.LEPIDOPTERAN.get()));
        }
        // high up, out of reach of this Plumber and any neighbouring test's
        stand(helper, player, new BlockPos(1, 40, 1));
        helper.assertTrue(MissionService.turnIn(player, LANDING) == Result.NO_PLUMBER,
                "turned in from afar");
        helper.assertTrue(MissionService.accept(player, RECORDS) == Result.NO_PLUMBER,
                "accepted from afar");
        helper.assertTrue(count(player, ItemInit.TAYDENITE.get()) == 0, "rewarded from afar");
        finishAndSweep(helper);
    }

    /** Fake players make no progress; a helper who hit the mob shares the kill. */
    public static void missionSharedAndFakeKills(GameTestHelper helper, ServerPlayer fake) {
        postedPlumber(helper);
        ServerPlayer killer = player(helper, new BlockPos(1, 2, 1));
        ServerPlayer helping = player(helper, new BlockPos(1, 2, 1));
        ServerPlayer watching = player(helper, new BlockPos(1, 2, 1));
        stand(helper, fake, new BlockPos(1, 2, 1));
        for (ServerPlayer player : List.of(killer, helping, watching, fake)) {
            helper.assertTrue(MissionService.accept(player, LANDING) == Result.OK, "not accepted");
        }
        Mob shared = mob(helper, EntityTypesInit.LEPIDOPTERAN.get());
        helper.assertTrue(shared.hurt(helping.damageSources().playerAttack(helping), 1.0F),
                "the helper's hit did not land");
        shared.invulnerableTime = 0;
        kill(helper, killer, shared);
        expectProgress(helper, killer, LANDING, 1);
        expectProgress(helper, helping, LANDING, 1);
        expectProgress(helper, watching, LANDING, 0);

        kill(helper, fake, mob(helper, EntityTypesInit.LEPIDOPTERAN.get()));
        expectProgress(helper, fake, LANDING, 0);
        finishAndSweep(helper);
    }

    /** A helper is credited for their own missions, whatever the killer has taken on. */
    public static void missionHelperSharesOwnMissions(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer killer = player(helper, new BlockPos(1, 2, 1));
        ServerPlayer helping = player(helper, new BlockPos(1, 2, 1));
        helper.assertTrue(MissionService.accept(helping, LANDING) == Result.OK, "not accepted");
        Mob shared = mob(helper, EntityTypesInit.LEPIDOPTERAN.get());
        helper.assertTrue(shared.hurt(helping.damageSources().playerAttack(helping), 1.0F),
                "the helper's hit did not land");
        shared.invulnerableTime = 0;
        kill(helper, killer, shared);
        expectProgress(helper, helping, LANDING, 1);
        finishAndSweep(helper);
    }

    /** After a reload a row can hold another mission, so the choice of row is forgotten. */
    public static void missionReloadClearsSelection(GameTestHelper helper) {
        PlumberEntity plumber = postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        done(player, LANDING);
        MissionMenu menu = new MissionMenu(1, player.getInventory(), plumber);
        helper.assertTrue(menu.clickMenuButton(player, row(menu, RECORDS)), "row not selected");
        Map<ResourceLocation, JsonElement> reordered = missionFiles(helper);
        reordered.get(RECORDS).getAsJsonObject().addProperty("order", 0);
        try {
            Missions.DATA.load(reordered);
            for (int i = 0; i < 20; i++) {
                menu.broadcastChanges();
            }
            helper.assertTrue(
                    !menu.clickMenuButton(player, MissionMenu.ACCEPT)
                            && !state(player).isActive(RECORDS),
                    "acted on a choice from before the reload");
            helper.assertTrue(
                    menu.clickMenuButton(player, row(menu, RECORDS))
                            && menu.clickMenuButton(player, MissionMenu.ACCEPT),
                    "could not choose again");
        } finally {
            Missions.DATA.load(missionFiles(helper));
        }
        finish(helper);
    }

    public static void missionBadgeCannotDrop(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        helper.assertTrue(MissionService.accept(player, LANDING) == Result.OK, "not accepted");
        MissionMenu badge = new MissionMenu(1, player.getInventory());
        helper.assertTrue(badge.clickMenuButton(player, row(badge, LANDING)), "row not selected");
        helper.assertTrue(
                !badge.clickMenuButton(player, MissionMenu.DROP) && state(player).isActive(LANDING),
                "the badge dropped it");
        finish(helper);
    }

    /** A pack that changes what an objective asks for does not hand over the old count. */
    public static void missionChangedObjectiveStartsAgain(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        done(player, LANDING);
        helper.assertTrue(MissionService.accept(player, PRISONERS) == Result.OK, "not accepted");
        for (int i = 0; i < 5; i++) {
            MissionService.onBanish(player, mob(helper, EntityTypesInit.NULL_VOID_PRISONER.get()));
        }
        expectProgress(helper, player, PRISONERS, 5);
        Map<ResourceLocation, JsonElement> changed = missionFiles(helper);
        changed.get(PRISONERS).getAsJsonObject().add("objectives", JsonParser.parseString("""
                [{"type": "kill", "entity": "minecraft:pig", "count": 5}]"""));
        try {
            Missions.DATA.load(changed);
            expectProgress(helper, player, PRISONERS, 0);
            helper.assertTrue(MissionService.turnIn(player, PRISONERS) == Result.NOT_READY,
                    "completed for free");
        } finally {
            Missions.DATA.load(missionFiles(helper));
        }

        // a save from before the keys were written keeps its counts
        CompoundTag entry = new CompoundTag();
        entry.putString("id", PRISONERS.toString());
        entry.putIntArray("progress", new int[] {3});
        ListTag active = new ListTag();
        active.add(entry);
        CompoundTag saved = new CompoundTag();
        saved.putUUID("player", player.getUUID());
        saved.put("active", active);
        ListTag players = new ListTag();
        players.add(saved);
        CompoundTag old = new CompoundTag();
        old.put("players", players);

        var storage = helper.getLevel().getServer().overworld().getDataStorage();
        MissionSavedData real = MissionSavedData.get(helper.getLevel());
        try {
            storage.set("bentenmod_missions", MissionSavedData.load(old));
            expectProgress(helper, player, PRISONERS, 3);
        } finally {
            storage.set("bentenmod_missions", real);
        }
        finish(helper);
    }

    /** The tag comes first in the file and would take the only oak planks. */
    public static void missionExactItemsBeforeTags(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        ResourceLocation id = mission("planks");
        Map<ResourceLocation, JsonElement> files = missionFiles(helper);
        files.put(id, JsonParser.parseString("""
                {"title": "t", "objectives": [
                 {"type": "collect", "item": "#minecraft:planks"},
                 {"type": "collect", "item": "minecraft:oak_planks"}]}"""));
        try {
            Missions.DATA.load(files);
            helper.assertTrue(MissionService.accept(player, id) == Result.OK, "not accepted");
            player.getInventory().add(new ItemStack(Items.OAK_PLANKS));
            player.getInventory().add(new ItemStack(Items.BIRCH_PLANKS));
            helper.assertTrue(MissionService.status(player, id) == Status.READY, "not ready");
            helper.assertTrue(MissionService.turnIn(player, id) == Result.OK, "not turned in");
            helper.assertTrue(
                    count(player, Items.OAK_PLANKS) == 0 && count(player, Items.BIRCH_PLANKS) == 0,
                    "the planks were not taken");
        } finally {
            Missions.DATA.load(missionFiles(helper));
        }
        finish(helper);
    }

    public static void missionDeadPlayerRefused(GameTestHelper helper) {
        postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        helper.assertTrue(MissionService.accept(player, LANDING) == Result.OK, "not accepted");
        for (int i = 0; i < 4; i++) {
            kill(helper, player, mob(helper, EntityTypesInit.LEPIDOPTERAN.get()));
        }
        player.setHealth(0.0F);
        helper.assertTrue(MissionService.turnIn(player, LANDING) == Result.DEAD
                && count(player, ItemInit.TAYDENITE.get()) == 0, "turned in while dead");
        ServerPlayer other = player(helper, new BlockPos(1, 2, 1));
        other.setHealth(0.0F);
        helper.assertTrue(MissionService.accept(other, LANDING) == Result.DEAD,
                "accepted while dead");
        finishAndSweep(helper);
    }

    // ------------------------------------------------------------------ the Plumber

    public static void plumberKeepsOutOfTrouble(GameTestHelper helper) {
        PlumberEntity plumber = postedPlumber(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 2, 1));
        helper.assertTrue(plumber.getMaxHealth() == 40 && plumber.getArmorValue() == 10,
                "wrong health or armour");
        helper.assertTrue(!plumber.canBeSeenAsEnemy(), "monsters can hunt him");
        helper.assertTrue(!plumber.canBeLeashed(player), "he can be leashed");
        helper.assertTrue(!plumber.removeWhenFarAway(1000.0), "he can despawn");
        var boat = GameTestChecks.spawn(helper, EntityType.BOAT, new BlockPos(3, 2, 1));
        helper.assertTrue(!plumber.startRiding(boat), "he got into a boat");
        helper.assertTrue(!NullVoidProjectorItem.banishEntity(helper.getLevel(), plumber)
                && plumber.level() == helper.getLevel(), "he was banished");
        plumber.hurt(player.damageSources().playerAttack(player), 1000.0F);
        helper.assertTrue(!plumber.isAlive(), "the blow did not kill him");
        helper.assertTrue(helper.getLevel()
            .getEntitiesOfClass(ItemEntity.class, plumber.getBoundingBox().inflate(3.0))
            .isEmpty(), "he dropped loot");
        helper.assertTrue(MissionSavedData.get(helper.getLevel()).hasOutpost(plumber.getPost()),
                "his post was not noted, so he would be replaced");
        finish(helper);
    }

    public static void plumberStaysNearPost(GameTestHelper helper) {
        GameTestChecks.prepareArena(helper, -2, -2, 12, 4, 4);
        PlumberEntity plumber =
                GameTestChecks.spawn(helper, EntityTypesInit.PLUMBER.get(), new BlockPos(1, 2, 1));
        BlockPos post = helper.absolutePos(new BlockPos(1, 2, 1));
        plumber.setPost(post);
        Vec3 away = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(11, 2, 1)));
        plumber.teleportTo(away.x, away.y, away.z);
        plumber.setHealth(20.0F);
        helper.runAfterDelay(150, () -> {
            double distance = Math.sqrt(plumber.distanceToSqr(Vec3.atBottomCenterOf(post)));
            helper.assertTrue(distance <= PlumberEntity.LEASH_RANGE,
                    "he is " + distance + " blocks from his post");
            helper.assertTrue(plumber.getHealth() > 20.0F, "he did not heal");
            finish(helper);
        });
    }

    /** A new outpost has one Plumber; one from before him gets one, once. */
    public static void plumberOutpostHasOnePlumber(GameTestHelper helper) {
        GameTestChecks.prepareArena(helper, 0, 0, 14, 14, 14);
        ServerLevel level = helper.getLevel();
        // high up, away from the posts other tests leave noted
        BlockPos floor = helper.absolutePos(new BlockPos(7, 10, 7));
        // as ground rising through the outpost would be where the Plumber stands
        BlockPos feet = floor.offset(1, 1, 1);
        level.setBlock(feet, Blocks.STONE.defaultBlockState(), 2);
        level.setBlock(feet.above(), Blocks.STONE.defaultBlockState(), 2);
        PlumberOutpostFeature.build(level, floor, RandomSource.create(123L));
        BlockPos chest = floor.above();
        helper.assertTrue(
                level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir(),
                "the Plumber is inside rock");
        helper.runAfterDelay(5, () -> {
            List<PlumberEntity> plumbers = plumbersAround(level, chest);
            helper.assertTrue(plumbers.size() == 1, plumbers.size() + " Plumbers were placed");
            helper.assertTrue(chest.equals(plumbers.get(0).getPost()), "wrong post");
            helper.assertTrue(level.getBlockEntity(chest) instanceof ChestBlockEntity, "no chest");

            // as an outpost from before the Plumber would be
            plumbers.forEach(PlumberEntity::discard);
            PlumberOutposts.adopt(level, chest);
            PlumberOutposts.adopt(level, chest);
            helper.runAfterDelay(5, () -> {
                List<PlumberEntity> adopted = plumbersAround(level, chest);
                helper.assertTrue(adopted.size() == 1, adopted.size() + " Plumbers moved in");
                adopted.forEach(PlumberEntity::discard);
                PlumberOutposts.adopt(level, chest);
                helper.assertTrue(plumbersAround(level, chest).isEmpty(), "he was replaced");
                clearOutpost(level, floor);
                finish(helper);
            });
        });
    }

    /** Another chest put down inside an outpost does not bring another Plumber. */
    public static void plumberSecondChestBringsNoPlumber(GameTestHelper helper) {
        GameTestChecks.prepareArena(helper, 0, 0, 14, 14, 24);
        ServerLevel level = helper.getLevel();
        // clear of the other outpost tests' heights
        BlockPos floor = helper.absolutePos(new BlockPos(7, 20, 7));
        PlumberOutpostFeature.build(level, floor, RandomSource.create(123L));
        BlockPos chest = floor.above();
        BlockState hull = BlockInit.PLUMBER_HULL.get().defaultBlockState();
        // whole, so a chest anywhere near the middle has an outpost's floor under it
        BlockPos.betweenClosed(floor.offset(-7, 0, -7), floor.offset(7, 0, 7))
            .forEach(pos -> level.setBlock(pos, hull, 2));
        BlockPos second = chest.west(4);
        BlockPos third = chest.east(4);
        level.setBlock(second, Blocks.CHEST.defaultBlockState(), 3);
        level.setBlock(third, Blocks.CHEST.defaultBlockState(), 3);
        helper.runAfterDelay(5, () -> {
            // the first Plumber's post is near
            PlumberOutposts.adopt(level, second);
            helper.runAfterDelay(5, () -> {
                List<PlumberEntity> plumbers = plumbersAround(level, chest);
                helper.assertTrue(plumbers.size() == 1, plumbers.size() + " Plumbers by the post");

                // and a noted outpost is near, with nobody left
                plumbers.forEach(PlumberEntity::discard);
                PlumberOutposts.adopt(level, chest);
                PlumberOutposts.adopt(level, third);
                helper.runAfterDelay(5, () -> {
                    List<PlumberEntity> after = plumbersAround(level, chest);
                    helper.assertTrue(after.isEmpty(), after.size() + " Plumbers moved back in");
                    clearOutpost(level, floor);
                    finish(helper);
                });
            });
        });
    }

    /** A chest on a few hull blocks is a player's own, not an outpost. */
    public static void plumberIgnoresOtherChests(GameTestHelper helper) {
        GameTestChecks.prepareArena(helper, 0, 0, 2, 2, 32);
        // high up, where no outpost noted by another test can stand in for the floor check
        helper.setBlock(new BlockPos(1, 30, 1), BlockInit.PLUMBER_HULL.get());
        helper.setBlock(new BlockPos(1, 31, 1), Blocks.CHEST);
        BlockPos chest = helper.absolutePos(new BlockPos(1, 31, 1));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(!MissionSavedData.get(helper.getLevel()).hasOutpost(chest),
                    "already noted");
            PlumberOutposts.adopt(helper.getLevel(), chest);
            helper.assertTrue(
                    plumbersAround(helper.getLevel(), chest).stream()
                        .noneMatch(plumber -> chest.equals(plumber.getPost())),
                    "a Plumber moved in");
            helper.setBlock(new BlockPos(1, 31, 1), Blocks.AIR);
            helper.setBlock(new BlockPos(1, 30, 1), Blocks.AIR);
            finish(helper);
        });
    }

    public static void plumberDataCoreLoot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var table = level.getServer().getLootData().getLootTable(mission("chests/prison_vault"));
        LootParams params =
                new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                    .create(LootContextParamSets.CHEST);
        helper.assertTrue(
                table.getRandomItems(params)
                    .stream()
                    .anyMatch(stack -> stack.is(ItemInit.PLUMBER_DATA_CORE.get())),
                "the prison vault holds no data core");
        var outpost =
                level.getServer().getLootData().getLootTable(mission("chests/plumber_outpost"));
        boolean found = false;
        for (int i = 0; i < 100 && !found; i++) {
            found = outpost.getRandomItems(params)
                .stream()
                .anyMatch(stack -> stack.is(ItemInit.PLUMBER_DATA_CORE.get()));
        }
        helper.assertTrue(found, "outpost chests never hold a data core");
        helper.succeed();
    }

    // ------------------------------------------------------------------ helpers

    private static ServerPlayer player(GameTestHelper helper, BlockPos pos) {
        return player(helper, helper.getLevel(), UUID.randomUUID(), pos);
    }

    private static ServerPlayer player(GameTestHelper helper, ServerLevel level, UUID uuid,
            BlockPos pos) {
        ServerPlayer player =
                new ServerPlayer(level.getServer(), level, new GameProfile(uuid, "missions"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND),
                player);
        GameTestChecks.skipSpawnProtection(player);
        stand(helper, player, pos);
        return player;
    }

    private static void stand(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(pos));
        player.setPos(at.x, at.y, at.z);
    }

    /** The mission files as shipped, read afresh so a test can change them. */
    private static Map<ResourceLocation, JsonElement> missionFiles(GameTestHelper helper) {
        FileToIdConverter converter = FileToIdConverter.json("missions");
        Map<ResourceLocation, JsonElement> files = new LinkedHashMap<>();
        converter.listMatchingResources(helper.getLevel().getServer().getResourceManager())
            .forEach((path, resource) -> {
                try (Reader reader = resource.openAsReader()) {
                    files.put(converter.fileToId(path), JsonParser.parseReader(reader));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        return files;
    }

    private static int row(MissionMenu menu, ResourceLocation id) {
        return menu.entries()
            .stream()
            .filter(entry -> entry.id().equals(id))
            .findFirst()
            .orElseThrow()
            .row();
    }

    private static void clearOutpost(ServerLevel level, BlockPos floor) {
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-7, 0, -7),
                floor.offset(7, 4, 7))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
        // the chest spills its loot as it goes
        level.getEntitiesOfClass(ItemEntity.class, new AABB(floor.above()).inflate(9.0))
            .forEach(ItemEntity::discard);
    }

    /** An arena with a Plumber in it who stands still. */
    private static PlumberEntity postedPlumber(GameTestHelper helper) {
        GameTestChecks.prepareArena(helper, 0, 0, 4, 4, 4);
        return plumberAt(helper, new BlockPos(2, 2, 1));
    }

    private static PlumberEntity plumberAt(GameTestHelper helper, BlockPos pos) {
        PlumberEntity plumber = GameTestChecks.spawn(helper, EntityTypesInit.PLUMBER.get(), pos);
        plumber.setNoAi(true);
        plumber.setPost(helper.absolutePos(pos));
        return plumber;
    }

    private static <T extends Mob> T mob(GameTestHelper helper, EntityType<T> type) {
        T mob = GameTestChecks.spawn(helper, type, new BlockPos(3, 2, 3));
        mob.setNoAi(true);
        return mob;
    }

    /** A real death through the damage and death hooks of the loader. */
    private static void kill(GameTestHelper helper, ServerPlayer player, LivingEntity target) {
        target.setHealth(0.5F);
        helper.assertTrue(
                target.hurt(player.damageSources().playerAttack(player), 100.0F)
                        && target.isDeadOrDying(),
                target.getType().getDescriptionId() + " was not killed");
        target.discard();
    }

    private static MissionSavedData.PlayerMissions state(ServerPlayer player) {
        return MissionSavedData.get(player.serverLevel()).of(player);
    }

    private static void done(ServerPlayer player, ResourceLocation id) {
        state(player).finish(id, MissionService.now(player));
    }

    private static void expectProgress(GameTestHelper helper, ServerPlayer player,
            ResourceLocation id, int expected) {
        int[] progress = MissionService.progress(player, id);
        helper.assertTrue(progress[0] == expected,
                id.getPath() + " is at " + progress[0] + ", not " + expected);
    }

    private static void turnInFor(GameTestHelper helper, ServerPlayer player, ResourceLocation id,
            Item reward, int total) {
        helper.assertTrue(MissionService.status(player, id) == Status.READY,
                id.getPath() + " is " + MissionService.status(player, id));
        helper.assertTrue(MissionService.turnIn(player, id) == Result.OK, "not turned in");
        helper.assertTrue(count(player, reward) == total,
                "got " + count(player, reward) + " of " + reward + ", not " + total);
        helper.assertTrue(state(player).timesDone(id) == 1 && !state(player).isActive(id),
                "not recorded");
    }

    private static int count(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item);
    }

    private static void finish(GameTestHelper helper) {
        GameTestChecks.finish(helper);
    }

    /** Also removes what dying mobs dropped. */
    private static void finishAndSweep(GameTestHelper helper) {
        AABB area = new AABB(helper.absolutePos(new BlockPos(0, 1, 0)),
                helper.absolutePos(new BlockPos(5, 6, 5)));
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
        finish(helper);
    }

    private static List<PlumberEntity> plumbersAround(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(PlumberEntity.class, new AABB(pos).inflate(8.0),
                PlumberEntity::isAlive);
    }
}
