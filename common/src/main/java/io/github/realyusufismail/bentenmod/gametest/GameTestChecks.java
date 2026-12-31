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

import io.netty.buffer.Unpooled;
import io.github.realyusufismail.bentenmod.client.renderer.GlowMasks;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestInfo;
import java.lang.reflect.Field;
import net.minecraft.world.phys.AABB;
import com.mojang.authlib.GameProfile;
import io.github.realyusufismail.bentenmod.entity.DiagonEntity;
import io.github.realyusufismail.bentenmod.entity.HeartShrineEntity;
import io.github.realyusufismail.bentenmod.entity.DiagonAttacks;
import io.github.realyusufismail.bentenmod.entity.DiagonTentacleEntity;
import io.github.realyusufismail.bentenmod.entity.EsotericBoltEntity;
import io.github.realyusufismail.bentenmod.entity.part.HitboxPartEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.biome.Biomes;
import io.github.realyusufismail.bentenmod.entity.MutantBatSpawns;
import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.core.init.BlockInit;
import io.github.realyusufismail.bentenmod.core.blocks.PrisonVaultBlock;
import io.github.realyusufismail.bentenmod.ability.AbilityTicker;
import io.github.realyusufismail.bentenmod.alien.Aliens;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.core.itemgroup.BenTenModItemGroup;
import io.github.realyusufismail.bentenmod.core.init.RecipeTypeInit;
import io.github.realyusufismail.bentenmod.entity.CrystalShardEntity;
import io.github.realyusufismail.bentenmod.entity.DittoCloneEntity;
import io.github.realyusufismail.bentenmod.entity.CrabBoltEntity;
import io.github.realyusufismail.bentenmod.entity.CrabEntity;
import io.github.realyusufismail.bentenmod.entity.LucubraEntity;
import io.github.realyusufismail.bentenmod.entity.EsotericaEntity;
import io.github.realyusufismail.bentenmod.entity.VilgaxDroneEntity;
import io.github.realyusufismail.bentenmod.entity.VilgaxEntity;
import io.github.realyusufismail.bentenmod.entity.ZsSkayrEntity;
import io.github.realyusufismail.bentenmod.entity.BossChatter;
import io.github.realyusufismail.bentenmod.entity.LepidopterranEntity;
import io.github.realyusufismail.bentenmod.entity.ForeverKnightEntity;
import io.github.realyusufismail.bentenmod.entity.SixSixEntity;
import io.github.realyusufismail.bentenmod.entity.SixSixMissileEntity;
import io.github.realyusufismail.bentenmod.entity.TechadonEntity;
import io.github.realyusufismail.bentenmod.entity.MutantBatEntity;
import io.github.realyusufismail.bentenmod.entity.MutantFrogEntity;
import io.github.realyusufismail.bentenmod.entity.NullGuardianEntity;
import io.github.realyusufismail.bentenmod.entity.NullVoidPortalEntity;
import io.github.realyusufismail.bentenmod.entity.NullVoidPrisonerEntity;
import io.github.realyusufismail.bentenmod.entity.NullVoidSpawns;
import io.github.realyusufismail.bentenmod.entity.PlumberBoltEntity;
import io.github.realyusufismail.bentenmod.entity.PrisonWardenEntity;
import io.github.realyusufismail.bentenmod.omnitrix.DialSections;
import io.github.realyusufismail.bentenmod.omnitrix.AlienHud;
import io.github.realyusufismail.bentenmod.omnitrix.FourArmsMoves;
import io.github.realyusufismail.bentenmod.omnitrix.GiantForm;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixService;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixInteractions;
import io.github.realyusufismail.bentenmod.omnitrix.BountyHunt;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSavedData;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSnapshot;
import io.github.realyusufismail.bentenmod.omnitrix.AlienEyeHeight;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixPowerService;
import io.github.realyusufismail.bentenmod.core.item.NullVoidProjectorItem;
import io.github.realyusufismail.bentenmod.omnitrix.PlayerAnimationStateCache;
import io.github.realyusufismail.bentenmod.omnitrix.TransformCutIn;
import io.github.realyusufismail.bentenmod.platform.registry.RegistryObject;
import io.github.realyusufismail.bentenmod.worldgen.ModOrePlacements;
import io.github.realyusufismail.bentenmod.worldgen.OmnitrixCrashSiteWorldgen;
import io.github.realyusufismail.bentenmod.worldgen.NullVoidRescue;
import io.github.realyusufismail.bentenmod.worldgen.NullVoidWorldgen;
import io.github.realyusufismail.bentenmod.core.blocks.bententable.OmnitrixCrafterContainer;
import io.github.realyusufismail.bentenmod.entity.RiftPortalEntity;
import io.github.realyusufismail.bentenmod.rift.RiftFight;
import io.github.realyusufismail.bentenmod.rift.RiftMob;
import io.github.realyusufismail.bentenmod.rift.RiftArena;
import io.github.realyusufismail.bentenmod.rift.RiftSavedData;
import io.github.realyusufismail.bentenmod.worldgen.RiftWorldgen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.LootDataId;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Random;
import java.util.Collections;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * GameTest bodies shared by both loaders. Each loader has a thin test class that registers these
 * the way its GameTest API expects ({@code ForgeGameTests}, {@code FabricGameTests}).
 */
public final class GameTestChecks {
    private GameTestChecks() {}

    /** Entity attributes are registered through a different API on each loader. */
    public static void crabHasAttributes(GameTestHelper helper) {
        var crab = helper.spawn(EntityTypesInit.CRAB_ENTITY.get(), new BlockPos(1, 2, 1));
        helper.assertTrue(crab.getMaxHealth() == 80.0F, "Kraab should have 80 health");
        helper.assertTrue(crab.getAttributeValue(Attributes.ARMOR) >= 12.0,
                "Kraab should have mini-boss armour");
        helper.assertTrue(crab.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 0.6,
                "Kraab should resist knockback");
        helper.succeed();
    }

    public static void vilgaxHasAttributes(GameTestHelper helper) {
        var vilgax = helper.spawn(EntityTypesInit.VILGAX_ENTITY.get(), new BlockPos(1, 2, 1));
        var drone = helper.spawn(EntityTypesInit.VILGAX_DRONE_ENTITY.get(), new BlockPos(4, 2, 1));
        helper.assertTrue(vilgax.getMaxHealth() == 400.0F, "Vilgax should have 400 health");
        helper.assertTrue(vilgax.getAttributeValue(Attributes.ARMOR) >= 16.0,
                "Vilgax should have boss armour");
        helper.assertTrue(vilgax.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0,
                "Vilgax should resist knockback");
        helper.assertTrue(drone.getMaxHealth() == 16.0F, "Vilgax drones should have 16 health");
        helper.succeed();
    }

    public static void livingNullVoidMobsHaveAttributes(GameTestHelper helper) {
        var guardian = helper.spawn(EntityTypesInit.NULL_GUARDIAN.get(), new BlockPos(1, 2, 1));
        var scout = helper.spawn(EntityTypesInit.LEPIDOPTERAN.get(), new BlockPos(4, 2, 1));
        var warden = helper.spawn(EntityTypesInit.PRISON_WARDEN.get(), new BlockPos(7, 2, 1));
        helper.assertTrue(guardian.getMaxHealth() == 60.0F, "Null Guardian should have 60 health");
        helper.assertTrue(scout.getMaxHealth() == 20.0F, "Lepidopterran should have 20 health");
        helper.assertTrue(scout.getAttributeValue(Attributes.MOVEMENT_SPEED) >= 0.4,
                "Lepidopterran should be fast");
        helper.assertTrue(warden.getMaxHealth() == 150.0F, "Prison Warden should have 150 health");
        helper.assertTrue(warden.getAttributeValue(Attributes.ARMOR) >= 10.0,
                "Prison Warden should have boss armour");
        helper.succeed();
    }

    public static void omnitrixCowHasAttributes(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypesInit.OMNITRIX_COW.get(), new BlockPos(1, 2, 1));
        helper.assertTrue(cow instanceof net.minecraft.world.entity.animal.Cow,
                "the Omnitrix cow should be a cow, so milking and wheat breeding work");
        helper.assertTrue(cow.getMaxHealth() == 10.0F, "Omnitrix cow should have 10 health");
        helper.assertTrue(Math.abs(cow.getAttributeValue(Attributes.MOVEMENT_SPEED) - 0.2) < 1.0E-6,
                "Omnitrix cow should walk at cow speed");
        var calf = cow.getBreedOffspring(helper.getLevel(), cow);
        helper.assertTrue(
                calf instanceof io.github.realyusufismail.bentenmod.entity.OmnitrixCowEntity,
                "breeding two Omnitrix cows should give an Omnitrix calf");
        helper.succeed();
    }

    public static void omnitrixCowLootDropsApples(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypesInit.OMNITRIX_COW.get(), new BlockPos(1, 2, 1));
        assertLootExists(helper, "entities/omnitrix_cow", cow, ItemInit.OMNITRIX_APPLE.get(), 100);
        assertLootExists(helper, "entities/omnitrix_cow", cow,
                ItemInit.ENCHANTED_OMNITRIX_APPLE.get(), 5000);
        assertLootExists(helper, "entities/omnitrix_cow", cow, Items.BEEF, 100);
        // the enchanted apple is rare: far fewer than half of 200 kills may drop one
        LootTable table = entityLootTable(helper, "entities/omnitrix_cow");
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.THIS_ENTITY, cow)
            .withParameter(LootContextParams.ORIGIN, cow.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, cow.damageSources().generic())
            .create(LootContextParamSets.ENTITY);
        int enchanted = 0;
        for (long seed = 0; seed < 2000; seed++) {
            if (table.getRandomItems(params, seed)
                .stream()
                .anyMatch(stack -> stack.is(ItemInit.ENCHANTED_OMNITRIX_APPLE.get()))) {
                enchanted++;
            }
        }
        helper.assertTrue(enchanted < 100,
                "the enchanted Omnitrix apple dropped " + enchanted + " times in 2000 kills");
        helper.succeed();
    }

    public static void omnitrixCowSpawnRulesAreRegistered(GameTestHelper helper) {
        var type = EntityTypesInit.OMNITRIX_COW.get();
        helper.assertTrue(
                net.minecraft.world.entity.SpawnPlacements.getPlacementType(
                        type) == net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                "the Omnitrix cow has no on-ground spawn placement on this loader");
        helper.assertTrue(net.minecraft.world.entity.SpawnPlacements.getHeightmapType(
                type) == net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                "the Omnitrix cow spawn placement uses the wrong heightmap");
        // an animal spawn rule needs a grass block underneath, so bare stone must be refused
        BlockPos floor = new BlockPos(1, 1, 1);
        helper.setBlock(floor, net.minecraft.world.level.block.Blocks.STONE);
        helper.assertTrue(
                !net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(type, helper.getLevel(),
                        net.minecraft.world.entity.MobSpawnType.NATURAL,
                        helper.absolutePos(new BlockPos(1, 2, 1)), helper.getLevel().getRandom()),
                "the Omnitrix cow spawned on bare stone");
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : io.github.realyusufismail.bentenmod.entity.OmnitrixCowSpawns.BIOMES) {
            var spawns = biomes.getOrThrow(key)
                .getMobSettings()
                .getMobs(net.minecraft.world.entity.MobCategory.CREATURE)
                .unwrap();
            var entry = spawns.stream().filter(data -> data.type == type).findFirst();
            helper.assertTrue(entry.isPresent(),
                    "Omnitrix cows are missing from the spawns of " + key.location());
            entry.ifPresent(data -> helper.assertTrue(data.getWeight()
                .asInt() == io.github.realyusufismail.bentenmod.entity.OmnitrixCowSpawns.WEIGHT
                    && data.minCount == 2 && data.maxCount == 3,
                    "wrong Omnitrix cow spawn weight or group size in " + key.location()));
        }
        var desert = biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.DESERT);
        helper.assertTrue(
                desert.getMobSettings()
                    .getMobs(net.minecraft.world.entity.MobCategory.CREATURE)
                    .unwrap()
                    .stream()
                    .noneMatch(data -> data.type == type),
                "Omnitrix cows should not spawn in deserts");
        helper.succeed();
    }

    public static void flyingMobsCanFly(GameTestHelper helper) {
        var flyers = java.util.List.of(EntityTypesInit.NULL_GUARDIAN.get(),
                EntityTypesInit.LEPIDOPTERAN.get(), EntityTypesInit.ZS_SKAYR_ENTITY.get(),
                EntityTypesInit.VILGAX_DRONE_ENTITY.get(), EntityTypesInit.MUTANT_BAT.get());
        int x = 1;
        for (var type : flyers) {
            var mob = helper.spawn(type, new BlockPos(x, 4, 1));
            helper.assertTrue(mob.getAttribute(Attributes.FLYING_SPEED) != null,
                    type.getDescriptionId() + " has no flying_speed attribute");
            mob.setOnGround(false);
            mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY() + 2, mob.getZ(), 1.0);
            mob.getMoveControl().tick();
            x += 3;
        }
        helper.succeed();
    }

    public static void nullVoidLootTablesContainDrops(GameTestHelper helper) {
        var prisoner =
                helper.spawn(EntityTypesInit.NULL_VOID_PRISONER.get(), new BlockPos(1, 2, 1));
        var guardian = helper.spawn(EntityTypesInit.NULL_GUARDIAN.get(), new BlockPos(4, 2, 1));
        var scout = helper.spawn(EntityTypesInit.LEPIDOPTERAN.get(), new BlockPos(7, 2, 1));
        var warden = helper.spawn(EntityTypesInit.PRISON_WARDEN.get(), new BlockPos(10, 2, 1));
        assertLootExists(helper, "entities/null_void_prisoner", prisoner,
                ItemInit.PRISONER_CUFFS.get(), 200);
        assertLootExists(helper, "entities/null_guardian", guardian,
                ItemInit.NULL_GUARDIAN_MEMBRANE.get(), 1);
        assertLootExists(helper, "entities/lepidopterran", scout, Items.SLIME_BALL, 100);
        assertLootExists(helper, "entities/lepidopterran", scout, ItemInit.TAYDENITE.get(), 300);
        assertLootExists(helper, "entities/prison_warden", warden, ItemInit.CELL_KEY.get(), 1);
        assertLootExists(helper, "entities/prison_warden", warden, ItemInit.PRISONER_CUFFS.get(),
                200);
        helper.succeed();
    }

    public static void prisonVaultUsesKeyAndOpens(GameTestHelper helper, ServerPlayer player) {
        BlockPos relative = new BlockPos(3, 2, 3);
        BlockPos pos = helper.absolutePos(relative);
        player.getAbilities().instabuild = false;
        helper.setBlock(relative, BlockInit.PRISON_VAULT.get());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        player.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 1.5);

        InteractionResult refused = BlockInit.PRISON_VAULT.get()
            .use(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, player,
                    InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(refused.consumesAction(), "vault did not handle the no-key interaction");
        helper.assertFalse(helper.getLevel().getBlockState(pos).getValue(PrisonVaultBlock.OPEN),
                "vault opened without a cell key");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.CELL_KEY.get()));
        InteractionResult opened = BlockInit.PRISON_VAULT.get()
            .use(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, player,
                    InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(opened.consumesAction(), "cell key did not open the vault");
        helper.assertTrue(helper.getLevel().getBlockState(pos).getValue(PrisonVaultBlock.OPEN),
                "vault did not enter its opened state");
        helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(),
                "cell key was not consumed");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.CELL_KEY.get()));
        BlockInit.PRISON_VAULT.get()
            .use(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, player,
                    InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(
                player.getItemInHand(InteractionHand.MAIN_HAND).is(ItemInit.CELL_KEY.get()),
                "opened vault consumed a second key");
        helper.succeed();
    }

    public static void nullVoidGliderSlowsFalling(GameTestHelper helper, ServerPlayer player) {
        ItemStack glider = new ItemStack(ItemInit.NULL_VOID_GLIDER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, glider);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 10, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        player.setDeltaMovement(0.0, -1.0, 0.0);
        ItemInit.NULL_VOID_GLIDER.get().inventoryTick(glider, helper.getLevel(), player, 0, true);
        helper.assertTrue(player.hasEffect(MobEffects.SLOW_FALLING),
                "held glider did not grant Slow Falling while descending");
        helper.assertTrue(player.fallDistance == 0.0F, "glider did not reset fall distance");
        helper.succeed();
    }

    /** A tool's tooltip numbers, and how fast it breaks the block it is made for. */
    private record ToolStats(RegistryObject<? extends Item> tool, double damage, double speed,
            Block block, float miningSpeed) {
    }

    /**
     * Every mod tool hits, swings and mines like the vanilla tool of its level. Swords have no tier
     * mining speed, so they are checked against cobweb.
     */
    public static void toolsHaveVanillaStats(GameTestHelper helper, ServerPlayer player) {
        Block stone = Blocks.STONE;
        Block log = Blocks.OAK_LOG;
        Block dirt = Blocks.DIRT;
        Block hay = Blocks.HAY_BLOCK;
        Block web = Blocks.COBWEB;
        List<ToolStats> tools = List.of(new ToolStats(ItemInit.SWORD, 7, 1.6, web, 15),
                new ToolStats(ItemInit.HEATBLAST_SWORD, 7, 1.6, web, 15),
                new ToolStats(ItemInit.BLACK_DIAMOND_SWORD, 7, 1.6, web, 15),
                new ToolStats(ItemInit.INFINITUM_SWORD, 8, 1.6, web, 15),
                new ToolStats(ItemInit.IMPERIUM_SWORD, 8, 1.6, web, 15),
                new ToolStats(ItemInit.FOREVER_KNIGHT_SWORD, 6, 1.8, web, 15),
                new ToolStats(ItemInit.SIXSIX_WRIST_BLADE, 6, 2.2, web, 15),
                new ToolStats(ItemInit.AXE, 9, 1.0, log, 8),
                new ToolStats(ItemInit.BLACK_DIAMOND_AXE, 9, 1.0, log, 8),
                new ToolStats(ItemInit.INFINITUM_AXE, 10, 1.0, log, 9),
                new ToolStats(ItemInit.IMPERIUM_AXE, 10, 1.0, log, 9),
                new ToolStats(ItemInit.BLACK_DIAMOND_PICKAXE, 5, 1.2, stone, 8),
                new ToolStats(ItemInit.INFINITUM_PICKAXE, 6, 1.2, stone, 9),
                new ToolStats(ItemInit.IMPERIUM_PICKAXE, 6, 1.2, stone, 9),
                new ToolStats(ItemInit.IMPERIUM_PICKAXE_UPGRADED, 6, 1.2, stone, 10),
                new ToolStats(ItemInit.BLACK_DIAMOND_SHOVEL, 5.5, 1.0, dirt, 8),
                new ToolStats(ItemInit.INFINITUM_SHOVEL, 6.5, 1.0, dirt, 9),
                new ToolStats(ItemInit.BLACK_DIAMOND_HOE, 1, 4.0, hay, 8),
                new ToolStats(ItemInit.INFINITUM_HOE, 1, 4.0, hay, 9));

        List<String> wrong = new ArrayList<>();
        var listed = tools.stream().map(stats -> (Item) stats.tool().get()).toList();
        ItemInit.ITEMS.getEntries()
            .stream()
            .filter(item -> item.get() instanceof TieredItem && !listed.contains(item.get()))
            .forEach(item -> wrong.add(item.getId().getPath() + " has no expected stats"));

        reset(player);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos pos = new BlockPos(1, 2, 1);
        for (ToolStats stats : tools) {
            String name = stats.tool().getId().getPath();
            ItemStack stack = new ItemStack(stats.tool().get());
            // A player's bare hand is 1 damage at 4 swings a second; the item adds to that.
            double damage = 1 + mainHandTotal(stack, Attributes.ATTACK_DAMAGE);
            double speed = 4 + mainHandTotal(stack, Attributes.ATTACK_SPEED);
            float mining = stack.getDestroySpeed(stats.block().defaultBlockState());
            if (Math.abs(damage - stats.damage()) > 0.001) {
                wrong.add(name + " damage " + damage + ", want " + stats.damage());
            }
            if (Math.abs(speed - stats.speed()) > 0.001) {
                wrong.add(name + " attack speed " + speed + ", want " + stats.speed());
            }
            if (mining != stats.miningSpeed()) {
                wrong.add(name + " mining speed " + mining + ", want " + stats.miningSpeed());
            }
            if (stack.getItem() instanceof PickaxeItem) {
                helper.setBlock(pos, stone);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                float progress = helper.getBlockState(pos)
                    .getDestroyProgress(player, helper.getLevel(), helper.absolutePos(pos));
                if (!(progress > 0)) {
                    wrong.add(name + " cannot break stone");
                }
            }
        }
        reset(player);
        helper.assertTrue(wrong.isEmpty(), "wrong tool stats: " + String.join("; ", wrong));
        helper.succeed();
    }

    private static double mainHandTotal(ItemStack stack, Attribute attribute) {
        return stack.getItem()
            .getDefaultAttributeModifiers(EquipmentSlot.MAINHAND)
            .get(attribute)
            .stream()
            .mapToDouble(AttributeModifier::getAmount)
            .sum();
    }

    public static void plumberBlasterRecipeLoads(GameTestHelper helper) {
        var recipe = helper.getLevel()
            .getRecipeManager()
            .byKey(BenTenMod.getModIdAndName("plumber_blaster"));
        helper.assertTrue(recipe.isPresent(), "Plumber Blaster Crafter recipe is missing");
        if (recipe.isEmpty()) {
            return;
        }
        helper.assertTrue(
                recipe.orElseThrow()
                    .getResultItem(helper.getLevel().registryAccess())
                    .is(ItemInit.PLUMBER_BLASTER.get()),
                "Plumber Blaster recipe has the wrong result");
        helper.succeed();
    }

    public static void prisonWardenRespectsPrisonerCap(GameTestHelper helper) {
        prepareArena(helper, 1, 1, 7, 7, 4);
        var warden = helper.spawn(EntityTypesInit.PRISON_WARDEN.get(), new BlockPos(4, 2, 4));
        helper.spawn(EntityTypesInit.NULL_VOID_PRISONER.get(), new BlockPos(2, 2, 2));
        helper.spawn(EntityTypesInit.NULL_VOID_PRISONER.get(), new BlockPos(6, 2, 2));
        helper.spawn(EntityTypesInit.NULL_VOID_PRISONER.get(), new BlockPos(2, 2, 6));
        helper.spawn(EntityTypesInit.NULL_VOID_PRISONER.get(), new BlockPos(6, 2, 6));
        helper.runAtTickTime(1, () -> {
            var known = helper.getLevel()
                .getEntitiesOfClass(
                        io.github.realyusufismail.bentenmod.entity.NullVoidPrisonerEntity.class,
                        warden.getBoundingBox().inflate(40.0))
                .stream()
                .map(net.minecraft.world.entity.Entity::getUUID)
                .collect(java.util.stream.Collectors.toSet());
            warden.summonPrisoners(helper.getLevel());
            boolean summoned = helper.getLevel()
                .getEntitiesOfClass(
                        io.github.realyusufismail.bentenmod.entity.NullVoidPrisonerEntity.class,
                        warden.getBoundingBox().inflate(40.0))
                .stream()
                .anyMatch(prisoner -> !known.contains(prisoner.getUUID()));
            helper.assertFalse(summoned, "Prison Warden summoned beyond its cap of four prisoners");
            helper.succeed();
        });
    }

    public static void vilgaxSwitchesPhaseAtHalfHealth(GameTestHelper helper) {
        VilgaxEntity vilgax =
                helper.spawn(EntityTypesInit.VILGAX_ENTITY.get(), new BlockPos(1, 2, 1));
        helper.assertTrue(vilgax.getPhase() == 1, "Vilgax should start in phase one");
        vilgax.setHealth(200.0F);
        vilgax.tick();
        helper.assertTrue(vilgax.getPhase() == 2, "Vilgax did not enter phase two at half health");
        helper.assertTrue(vilgax.hasEffect(MobEffects.MOVEMENT_SPEED),
                "phase two did not grant Speed");
        helper.assertTrue(vilgax.hasEffect(MobEffects.DAMAGE_RESISTANCE),
                "phase two did not grant Resistance");
        helper.succeed();
    }

    /** A noAI Vilgax and a noAI golem two blocks apart: the golem is only hurt by the swing. */
    private static VilgaxEntity[] vilgaxAndDummy(GameTestHelper helper,
            net.minecraft.world.entity.animal.IronGolem[] dummyOut) {
        prepareArena(helper, -1, -1, 3, 4, 4);
        VilgaxEntity vilgax =
                spawn(helper, EntityTypesInit.VILGAX_ENTITY.get(), new BlockPos(1, 2, 1));
        var dummy = spawn(helper, EntityType.IRON_GOLEM, new BlockPos(1, 2, 3));
        vilgax.setNoAi(true);
        dummy.setNoAi(true);
        dummyOut[0] = dummy;
        DUMMY_ATTACKER.put(dummy, vilgax);
        return new VilgaxEntity[] {vilgax};
    }

    public static void vilgaxMeleeDamagesOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        VilgaxEntity vilgax = vilgaxAndDummy(helper, dummyBox)[0];
        var dummy = dummyBox[0];
        float full = dummy.getHealth();
        helper.assertTrue(vilgax.startMelee(dummy),
                "Vilgax did not start a swing at a close target");
        helper.assertTrue(vilgax.getAttackKind() == VilgaxEntity.AttackKind.MELEE,
                "the melee swing is not the current attack");
        helper.assertFalse(vilgax.startMelee(dummy), "Vilgax started a second swing mid-attack");
        helper.runAfterDelay(1, () -> helper.assertTrue(untouchedByAttacker(dummy, full),
                "the swing hurt the target on the first tick, with no wind-up"));
        int windUp = VilgaxEntity.AttackKind.MELEE.windUpTicks;
        helper.runAfterDelay(windUp - 3, () -> helper.assertTrue(untouchedByAttacker(dummy, full),
                "the swing hurt the target before the wind-up finished"));
        helper.runAfterDelay(windUp + 4, () -> {
            helper.assertTrue(dummy.getHealth() < full, "the swing never landed after the wind-up");
            finish(helper);
        });
    }

    /** Killed in the middle of a swing, Vilgax must not land it from the floor. */
    public static void deadVilgaxDropsItsSwing(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        VilgaxEntity vilgax = vilgaxAndDummy(helper, dummyBox)[0];
        var dummy = dummyBox[0];
        float full = dummy.getHealth();
        helper.assertTrue(vilgax.startMelee(dummy),
                "Vilgax did not start a swing at a close target");
        helper.runAfterDelay(2, vilgax::kill);
        helper.runAfterDelay(VilgaxEntity.AttackKind.MELEE.windUpTicks + 6, () -> {
            helper.assertTrue(vilgax.isDeadOrDying(), "Vilgax survived being killed");
            helper.assertTrue(untouchedByAttacker(dummy, full),
                    "a dead Vilgax still landed his swing");
            finish(helper);
        });
    }

    /** Mobs without a collapse clip die the same way: no claw swing from the grave. */
    public static void deadKraabDropsItsClaw(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        CrabEntity crab = mobAndDummy(helper, EntityTypesInit.CRAB_ENTITY.get(), 3, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(crab.startClaw(dummy), "the Kraab did not start a claw swing");
        helper.runAfterDelay(2, crab::kill);
        helper.runAfterDelay(CrabEntity.AttackKind.CLAW.windUpTicks + 6, () -> {
            helper.assertTrue(crab.isDeadOrDying(), "the Kraab survived being killed");
            // not getLastHurtByMob: the golem forgets an attacker that has died
            var blow = dummy.getLastDamageSource();
            helper.assertFalse(blow != null && blow.getEntity() == crab,
                    "a dead Kraab still landed its claw");
            finish(helper);
        });
    }

    /** The body has to stay for the whole collapse clip, longer than vanilla's 20 ticks. */
    public static void vilgaxBodyLastsForItsCollapse(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 3, 4, 4);
        VilgaxEntity vilgax =
                spawn(helper, EntityTypesInit.VILGAX_ENTITY.get(), new BlockPos(1, 2, 1));
        vilgax.setNoAi(true);
        vilgax.kill();
        helper.runAfterDelay(30, () -> helper.assertFalse(vilgax.isRemoved(),
                "Vilgax's body vanished before his collapse finished"));
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(vilgax.isRemoved(), "Vilgax's body was never removed");
            finish(helper);
        });
    }

    /**
     * A noAI mob, and a noAI golem `dummyZ` blocks along +Z: the golem is only hurt by the attack.
     */
    private static <T extends net.minecraft.world.entity.Mob> T mobAndDummy(GameTestHelper helper,
            EntityType<T> type, int dummyZ,
            net.minecraft.world.entity.animal.IronGolem[] dummyOut) {
        prepareArena(helper, -1, -1, 3, dummyZ + 1, 4);
        T mob = spawn(helper, type, new BlockPos(1, 2, 1));
        var dummy = spawn(helper, EntityType.IRON_GOLEM, new BlockPos(1, 2, dummyZ));
        mob.setNoAi(true);
        dummy.setNoAi(true);
        dummyOut[0] = dummy;
        DUMMY_ATTACKER.put(dummy, mob);
        return mob;
    }

    /** Which mob each wind-up dummy belongs to, so damage from neighbouring tests is ignored. */
    private static final java.util.Map<net.minecraft.world.entity.Entity, net.minecraft.world.entity.Entity> DUMMY_ATTACKER =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * True while the dummy hasn't been hurt by its own attacker (other tests' stray bolts don't
     * count).
     */
    private static boolean untouchedByAttacker(net.minecraft.world.entity.animal.IronGolem dummy,
            float full) {
        if (dummy.getHealth() == full) {
            return true;
        }
        var attacker = DUMMY_ATTACKER.get(dummy);
        return attacker != null && dummy.getLastHurtByMob() != attacker;
    }

    /**
     * The golem is untouched until the wind-up is over, then it is hurt (`flight` ticks later at
     * most).
     */
    private static void assertHurtOnlyAfterWindUp(GameTestHelper helper,
            net.minecraft.world.entity.animal.IronGolem dummy, int windUp, int flight,
            String what) {
        float full = dummy.getHealth();
        helper.runAfterDelay(1, () -> helper.assertTrue(untouchedByAttacker(dummy, full),
                what + " hurt the target on the first tick, with no wind-up"));
        helper.runAfterDelay(windUp - 3, () -> helper.assertTrue(untouchedByAttacker(dummy, full),
                what + " hurt the target before the wind-up finished"));
        helper.runAfterDelay(windUp + flight, () -> {
            helper.assertTrue(dummy.getHealth() < full, what + " never landed after the wind-up");
            finish(helper);
        });
    }

    public static void kraabAttacksOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        CrabEntity crab = mobAndDummy(helper, EntityTypesInit.CRAB_ENTITY.get(), 3, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(crab.startClaw(dummy), "the Kraab did not start a claw swing");
        helper.assertTrue(crab.getAttackKind() == CrabEntity.AttackKind.CLAW,
                "the claw swing is not the current attack");
        helper.assertFalse(crab.startClaw(dummy), "the Kraab started a second swing mid-attack");
        assertHurtOnlyAfterWindUp(helper, dummy, CrabEntity.AttackKind.CLAW.windUpTicks, 4,
                "the claw swing");
    }

    public static void kraabBoltLeavesOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        CrabEntity crab = mobAndDummy(helper, EntityTypesInit.CRAB_ENTITY.get(), 4, dummyBox);
        var dummy = dummyBox[0];
        crab.performRangedAttack(dummy, 1.0F);
        helper.assertTrue(crab.getAttackKind() == CrabEntity.AttackKind.SHOOT,
                "the ranged attack did not start a shot");
        // the bolt leaves after the wind-up and then needs a few ticks to cross the arena
        assertHurtOnlyAfterWindUp(helper, dummy, CrabEntity.AttackKind.SHOOT.windUpTicks, 6,
                "the bolt");
    }

    public static void droneStrikesOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        VilgaxDroneEntity drone =
                mobAndDummy(helper, EntityTypesInit.VILGAX_DRONE_ENTITY.get(), 2, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(drone.startStrike(dummy), "the drone did not start a strike");
        helper.assertTrue(drone.getAttackKind() == VilgaxDroneEntity.AttackKind.STRIKE,
                "the strike is not the current attack");
        helper.assertFalse(drone.startStrike(dummy),
                "the drone started a second strike mid-attack");
        assertHurtOnlyAfterWindUp(helper, dummy, VilgaxDroneEntity.AttackKind.STRIKE.windUpTicks, 4,
                "the strike");
    }

    public static void zsSkayrBoltLeavesOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        ZsSkayrEntity skayr =
                mobAndDummy(helper, EntityTypesInit.ZS_SKAYR_ENTITY.get(), 3, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(skayr.startShadowBolt(dummy), "Zs'Skayr did not start a shadow bolt");
        helper.assertTrue(skayr.getAttackKind() == ZsSkayrEntity.AttackKind.BOLT,
                "the shadow bolt is not the current attack");
        helper.assertFalse(skayr.startShadowBolt(dummy),
                "Zs'Skayr started a second bolt mid-attack");
        assertHurtOnlyAfterWindUp(helper, dummy, ZsSkayrEntity.AttackKind.BOLT.windUpTicks, 6,
                "the shadow bolt");
    }

    // ------------------------------------------------------------------ Techadon (#135)

    public static void techadonHasAttributes(GameTestHelper helper) {
        var robot = helper.spawn(EntityTypesInit.TECHADON.get(), new BlockPos(1, 2, 1));
        helper.assertTrue(robot.getMaxHealth() == 120.0F, "Techadon should have 120 health");
        helper.assertTrue(robot.getAttributeValue(Attributes.ARMOR) == 10.0,
                "Techadon should have 10 armour");
        helper.assertTrue(robot.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 0.8,
                "Techadon should barely be knocked back");
        helper.assertTrue(
                Math.abs(robot.getAttributeValue(Attributes.MOVEMENT_SPEED) - 0.2) < 1.0E-6,
                "Techadon should walk slowly, at 0.2");
        helper.assertTrue(
                Math.abs(robot.getBbWidth() - 1.4F) < 1.0E-4
                        && Math.abs(robot.getBbHeight() - 3.2F) < 1.0E-4,
                "Techadon should be 1.4 wide and 3.2 tall");
        helper.succeed();
    }

    public static void techadonCannonFiresOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        var robot = mobAndDummy(helper, EntityTypesInit.TECHADON.get(), 5, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(robot.startCannon(dummy), "Techadon did not start its cannon");
        helper.assertTrue(robot.getAttackKind() == TechadonEntity.AttackKind.CANNON,
                "the cannon is not the current attack");
        helper.assertFalse(robot.startCannon(dummy), "Techadon started a second shot mid-attack");
        helper.assertFalse(robot.startStomp(dummy), "Techadon stomped mid-cannon");
        int windUp = TechadonEntity.AttackKind.CANNON.windUpTicks;
        helper.runAfterDelay(windUp - 2,
                () -> helper.assertTrue(helper.getLevel()
                    .getEntitiesOfClass(CrabBoltEntity.class, robot.getBoundingBox().inflate(16.0),
                            bolt -> bolt.getOwner() == robot)
                    .isEmpty(), "a bolt left the cannon before the wind-up finished"));
        assertHurtOnlyAfterWindUp(helper, dummy, windUp, 8, "the cannon bolt");
    }

    public static void techadonStompHurtsOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        var robot = mobAndDummy(helper, EntityTypesInit.TECHADON.get(), 3, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(robot.startStomp(dummy), "Techadon did not start a stomp");
        helper.assertTrue(robot.getAttackKind() == TechadonEntity.AttackKind.STOMP,
                "the stomp is not the current attack");
        helper.assertFalse(robot.startStomp(dummy), "Techadon started a second stomp mid-attack");
        helper.assertFalse(robot.startCannon(dummy), "Techadon fired mid-stomp");
        assertHurtOnlyAfterWindUp(helper, dummy, TechadonEntity.AttackKind.STOMP.windUpTicks, 2,
                "the stomp");
    }

    public static void techadonLootAlwaysDropsCore(GameTestHelper helper) {
        var robot = helper.spawn(EntityTypesInit.TECHADON.get(), new BlockPos(1, 2, 1));
        LootTable table = entityLootTable(helper, "entities/techadon");
        helper.assertTrue(table != null, "Missing entity loot table: entities/techadon");
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.THIS_ENTITY, robot)
            .withParameter(LootContextParams.ORIGIN, robot.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, robot.damageSources().generic())
            .create(LootContextParamSets.ENTITY);
        boolean taydenite = false;
        for (long seed = 0; seed < 200; seed++) {
            var drops = table.getRandomItems(params, seed);
            helper.assertTrue(drops.stream().anyMatch(s -> s.is(ItemInit.TECHADON_CORE.get())),
                    "Techadon did not drop a Techadon Core (seed " + seed + ")");
            int iron = drops.stream()
                .filter(s -> s.is(Items.IRON_INGOT))
                .mapToInt(ItemStack::getCount)
                .sum();
            helper.assertTrue(iron >= 1 && iron <= 3,
                    "Techadon dropped " + iron + " iron ingots, expected 1 to 3");
            taydenite |= drops.stream().anyMatch(s -> s.is(ItemInit.TAYDENITE.get()));
        }
        helper.assertTrue(taydenite, "Techadon never dropped Taydenite in 200 kills");
        helper.succeed();
    }

    public static void techadonSpawnRulesAreRegistered(GameTestHelper helper) {
        var type = EntityTypesInit.TECHADON.get();
        helper.assertTrue(
                net.minecraft.world.entity.SpawnPlacements.getPlacementType(
                        type) == net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                "Techadon has no on-ground spawn placement on this loader");
        helper.assertTrue(net.minecraft.world.entity.SpawnPlacements.getHeightmapType(
                type) == net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                "the Techadon spawn placement uses the wrong heightmap");
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var keys = new java.util.ArrayList<>(
                io.github.realyusufismail.bentenmod.entity.TechadonSpawns.BIOMES);
        keys.add(net.minecraft.resources.ResourceKey.create(Registries.BIOME,
                BenTenMod.getModIdAndName("null_void")));
        for (var key : keys) {
            var entry = biomes.getOrThrow(key)
                .getMobSettings()
                .getMobs(net.minecraft.world.entity.MobCategory.MONSTER)
                .unwrap()
                .stream()
                .filter(data -> data.type == type)
                .findFirst();
            helper.assertTrue(entry.isPresent(),
                    "Techadon is missing from the spawns of " + key.location());
            entry.ifPresent(data -> helper.assertTrue(
                    data.getWeight().asInt() == 1 && data.minCount == 1 && data.maxCount == 1,
                    "Techadon should be a weight 1 single spawn in " + key.location()));
        }
        helper.assertFalse(biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS)
            .getMobSettings()
            .getMobs(net.minecraft.world.entity.MobCategory.MONSTER)
            .unwrap()
            .stream()
            .anyMatch(data -> data.type == type), "Techadon should not spawn in plains");
        helper.succeed();
    }

    // ------------------------------------------------------------------ Animo's mutants (#135)

    public static void mutantFrogHasAttributes(GameTestHelper helper) {
        var frog = helper.spawn(EntityTypesInit.MUTANT_FROG.get(), new BlockPos(1, 2, 1));
        helper.assertTrue(frog instanceof net.minecraft.world.entity.monster.Monster,
                "the mutant frog should be a hostile monster");
        helper.assertTrue(frog.getMaxHealth() == 24.0F, "the mutant frog should have 24 health");
        helper.assertTrue(frog.getAttributeValue(Attributes.ATTACK_DAMAGE) == 6.0,
                "the mutant frog's leap should hit for 6");
        helper.assertTrue(
                Math.abs(frog.getAttributeValue(Attributes.MOVEMENT_SPEED) - 0.24) < 1.0E-6,
                "the mutant frog should move at 0.24");
        helper.assertTrue(
                Math.abs(frog.getBbWidth() - 1.2F) < 1.0E-4
                        && Math.abs(frog.getBbHeight() - 1.0F) < 1.0E-4,
                "the mutant frog should be 1.2 wide and 1.0 tall");
        helper.succeed();
    }

    public static void mutantFrogLeapHurtsOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        // the dummy is 4 blocks away: inside the 3 to 8 block leap range
        var frog = mobAndDummy(helper, EntityTypesInit.MUTANT_FROG.get(), 5, dummyBox);
        var dummy = dummyBox[0];
        // a noAI mob never moves, so the pounce would go nowhere: the frog keeps its AI here
        frog.setNoAi(false);
        helper.assertTrue(frog.startLeap(dummy), "the frog did not start a leap");
        helper.assertTrue(frog.getAttackKind() == MutantFrogEntity.AttackKind.LEAP,
                "the leap is not the current attack");
        helper.assertFalse(frog.startLeap(dummy), "the frog started a second leap mid-attack");
        helper.assertFalse(frog.startTongue(dummy), "the frog used its tongue mid-leap");
        // the pounce leaves after the wind-up, then it needs its flight to land next to the dummy
        assertHurtOnlyAfterWindUp(helper, dummy, MutantFrogEntity.AttackKind.LEAP.windUpTicks, 20,
                "the leap");
    }

    public static void mutantFrogTongueHurtsOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        // the dummy is 3 blocks away: inside the tongue's 5 block reach
        var frog = mobAndDummy(helper, EntityTypesInit.MUTANT_FROG.get(), 4, dummyBox);
        var dummy = dummyBox[0];
        double startZ = dummy.getZ();
        helper.assertTrue(frog.startTongue(dummy), "the frog did not start its tongue");
        helper.assertTrue(frog.getAttackKind() == MutantFrogEntity.AttackKind.TONGUE,
                "the tongue is not the current attack");
        helper.assertFalse(frog.startTongue(dummy), "the frog started a second tongue mid-attack");
        helper.assertFalse(frog.startLeap(dummy), "the frog leapt mid-tongue");
        int windUp = MutantFrogEntity.AttackKind.TONGUE.windUpTicks;
        helper.runAfterDelay(windUp + 2,
                () -> helper.assertTrue(
                        dummy.getZ() < startZ - 0.01 || dummy.getDeltaMovement().z < -0.01,
                        "the tongue did not pull the target toward the frog"));
        assertHurtOnlyAfterWindUp(helper, dummy, windUp, 2, "the tongue");
    }

    public static void mutantFrogLootDrops(GameTestHelper helper) {
        var frog = helper.spawn(EntityTypesInit.MUTANT_FROG.get(), new BlockPos(1, 2, 1));
        assertLootExists(helper, "entities/mutant_frog", frog, Items.SLIME_BALL, 100);
        assertLootExists(helper, "entities/mutant_frog", frog, ItemInit.ANIMO_MUTAGEN.get(), 3000);
        helper.assertTrue(mutagenDrops(helper, "entities/mutant_frog", frog, 2000) < 400,
                "the mutant frog drops the mutagen too often (it should be rare)");
        helper.succeed();
    }

    public static void mutantFrogSpawnRulesAreRegistered(GameTestHelper helper) {
        assertMutantSpawns(helper, EntityTypesInit.MUTANT_FROG.get(),
                io.github.realyusufismail.bentenmod.entity.MutantFrogSpawns.BIOMES, 5, 1, 2,
                java.util.List.of(net.minecraft.world.level.biome.Biomes.PLAINS,
                        net.minecraft.world.level.biome.Biomes.DESERT));
        helper.succeed();
    }

    /**
     * Every registered item has its own place in the creative tab, and the Omnitrix comes first.
     */
    public static void creativeTabListsEveryItemOnce(GameTestHelper helper) {
        var sorted = BenTenModItemGroup.sortedItems();
        helper.assertTrue(sorted.get(0) == ItemInit.OMNITRIX_WATCH.get(),
                "the Omnitrix is not the first item in the creative tab");
        helper.assertTrue(new java.util.HashSet<>(sorted).size() == sorted.size(),
                "an item is listed twice in the creative tab order");
        var unsorted = ItemInit.ITEMS.getEntries()
            .stream()
            .filter(item -> !sorted.contains(item.get().asItem()))
            .map(item -> item.getId().getPath())
            .toList();
        helper.assertTrue(unsorted.isEmpty(),
                "items with no place in the creative tab order: " + unsorted);
        helper.succeed();
    }

    public static void sixsixHasAttributes(GameTestHelper helper) {
        var hunter = helper.spawn(EntityTypesInit.SIXSIX.get(), new BlockPos(1, 3, 1));
        helper.assertTrue(hunter.getMaxHealth() == 90.0F, "SixSix should have 90 health");
        helper.assertTrue(hunter.getAttributeValue(Attributes.ARMOR) == 8.0,
                "SixSix should have 8 armour");
        helper.assertTrue(hunter.isNoGravity(), "SixSix should hover");
        helper.succeed();
    }

    public static void sixsixBladesHurtOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        var hunter = mobAndDummy(helper, EntityTypesInit.SIXSIX.get(), 3, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(hunter.startBlades(dummy), "SixSix did not start a dive");
        helper.assertTrue(hunter.getAttackKind() == SixSixEntity.AttackKind.BLADES,
                "the dive is not the current attack");
        helper.assertFalse(hunter.startMissiles(dummy), "SixSix fired mid-dive");
        assertHurtOnlyAfterWindUp(helper, dummy, SixSixEntity.AttackKind.BLADES.windUpTicks, 2,
                "the blade dive");
    }

    public static void sixsixMissilesFlyOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        var hunter = mobAndDummy(helper, EntityTypesInit.SIXSIX.get(), 6, dummyBox);
        var dummy = dummyBox[0];
        var fired = new java.util.HashSet<Integer>();
        helper.assertTrue(hunter.startMissiles(dummy), "SixSix did not start a volley");
        helper.assertFalse(hunter.startBlades(dummy), "SixSix dived mid-volley");
        helper.onEachTick(() -> helper.getLevel()
            .getEntitiesOfClass(SixSixMissileEntity.class, hunter.getBoundingBox().inflate(16.0),
                    missile -> missile.getOwner() == hunter)
            .forEach(missile -> fired.add(missile.getId())));
        int windUp = SixSixEntity.AttackKind.MISSILES.windUpTicks;
        helper.runAfterDelay(windUp - 2, () -> helper.assertTrue(fired.isEmpty(),
                "a missile left the rack before the wind-up finished"));
        helper.runAfterDelay(windUp + 10, () -> helper.assertTrue(fired.size() == 6,
                "SixSix fired " + fired.size() + " missiles, expected 6"));
        assertHurtOnlyAfterWindUp(helper, dummy, windUp, 16, "the missile volley");
    }

    /** Blocks per tick of a sprinting player, whom SixSix has to be able to catch. */
    private static final double SPRINT_SPEED = 0.28;

    /** With his own brain on: he takes off, keeps above the target and picks an attack himself. */
    public static void sixsixCirclesThenAttacks(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        var hunter = mobAndDummy(helper, EntityTypesInit.SIXSIX.get(), 5, dummyBox);
        var dummy = dummyBox[0];
        var start = hunter.position();
        double[] travelled = {0.0, 0.0};
        hunter.setNoAi(false);
        hunter.setTarget(dummy);
        helper.onEachTick(() -> {
            travelled[0] = Math.max(travelled[0], hunter.position().distanceTo(start));
            travelled[1] = Math.max(travelled[1], hunter.getY() - dummy.getY());
            if (hunter.isAttacking() && travelled[0] > 2.0 && travelled[1] > 1.5) {
                finish(helper); // before a missile can reach a neighbouring test
            }
        });
        helper.runAfterDelay(235, () -> helper.fail("SixSix never flew and attacked: moved "
                + travelled[0] + " blocks, " + travelled[1] + " above the target"));
    }

    /**
     * Chasing a far target in the open sky, he outruns a sprinting player. Circling a near target
     * is no measure of speed: how fast he gets there depends on his random turns.
     */
    public static void sixsixOutrunsASprintingPlayer(GameTestHelper helper) {
        // the test area can lie deep underground, where a chase would start inside stone
        int sky = 250 - helper.absolutePos(BlockPos.ZERO).getY();
        var hunter = spawn(helper, EntityTypesInit.SIXSIX.get(), new BlockPos(1, sky, 1));
        var mark = spawn(helper, EntityType.IRON_GOLEM, new BlockPos(1, sky, 21));
        mark.setNoAi(true);
        mark.setNoGravity(true);
        hunter.setTarget(mark);
        double[] fastest = {0.0};
        helper.onEachTick(() -> {
            if (!hunter.isAttacking()) {
                fastest[0] = Math.max(fastest[0], hunter.getDeltaMovement().horizontalDistance());
            }
            if (fastest[0] > SPRINT_SPEED) {
                finish(helper);
            }
        });
        helper.runAfterDelay(75, () -> helper
            .fail("SixSix can't catch a sprinting player, top speed " + fastest[0]));
    }

    public static void sixsixLootAlwaysDropsBlade(GameTestHelper helper) {
        var hunter = helper.spawn(EntityTypesInit.SIXSIX.get(), new BlockPos(1, 3, 1));
        LootTable table = entityLootTable(helper, "entities/sixsix");
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.THIS_ENTITY, hunter)
            .withParameter(LootContextParams.ORIGIN, hunter.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, hunter.damageSources().generic())
            .create(LootContextParamSets.ENTITY);
        for (long seed = 0; seed < 100; seed++) {
            helper.assertTrue(
                    table.getRandomItems(params, seed)
                        .stream()
                        .anyMatch(s -> s.is(ItemInit.SIXSIX_WRIST_BLADE.get())),
                    "SixSix did not drop a wrist blade (seed " + seed + ")");
        }
        helper.succeed();
    }

    /** Only a player who wears the watch is hunted, and the date survives a save. */
    public static void sixsixHuntsOnlyOmnitrixWearers(GameTestHelper helper, ServerPlayer player) {
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        BountyHunt.tick(player);
        helper.assertTrue(data.bountyHuntAt(player.getUUID()) < 0,
                "a player without the Omnitrix was put on SixSix's list");
        helper.assertTrue(data.getOrCreate(player).equip(), "could not equip the Omnitrix");
        BountyHunt.tick(player);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        long huntAt = data.bountyHuntAt(player.getUUID());
        helper.assertTrue(
                huntAt >= now + BountyHunt.FIRST_HUNT_MIN
                        && huntAt <= now + BountyHunt.FIRST_HUNT_MAX,
                "the first hunt is not one or two days away");
        BountyHunt.tick(player);
        helper.assertTrue(data.bountyHuntAt(player.getUUID()) == huntAt,
                "the hunt was rescheduled before it was due");
        helper.assertTrue(OmnitrixSavedData.load(data.save(new CompoundTag()))
            .bountyHuntAt(player.getUUID()) == huntAt, "the hunt was lost in a save");
        helper.succeed();
    }

    public static void sixsixFliesInAboveHisMark(GameTestHelper helper, ServerPlayer player) {
        var level = helper.getLevel();
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2.0, 1.5)));
        SixSixEntity hunter = BountyHunt.spawnNear(player, level);
        helper.assertTrue(hunter != null, "SixSix found no way in");
        boolean hunting = hunter.getTarget() == player;
        double away = hunter.position().subtract(player.position()).horizontalDistance();
        double up = hunter.getY() - player.getY();
        hunter.discard();
        helper.assertTrue(hunting, "SixSix arrived without the player as his target");
        helper.assertTrue(away >= 23.0 && away <= 37.0, "SixSix arrived " + away + " blocks away");
        helper.assertTrue(up >= 9.0, "SixSix arrived only " + up + " blocks up");
        helper.succeed();
    }

    public static void mutantBatHasAttributes(GameTestHelper helper) {
        var bat = helper.spawn(EntityTypesInit.MUTANT_BAT.get(), new BlockPos(1, 4, 1));
        helper.assertTrue(bat instanceof net.minecraft.world.entity.monster.Monster,
                "the mutant bat should be a hostile monster");
        helper.assertTrue(bat.getMaxHealth() == 16.0F, "the mutant bat should have 16 health");
        helper.assertTrue(bat.getAttributeValue(Attributes.ATTACK_DAMAGE) == 5.0,
                "the mutant bat's swoop should hit for 5");
        helper.assertTrue(bat.getAttribute(Attributes.FLYING_SPEED) != null,
                "the mutant bat has no flying_speed attribute");
        helper.assertTrue(bat.isNoGravity(), "the mutant bat should fly, not fall");
        helper.assertTrue(
                Math.abs(bat.getBbWidth() - 1.0F) < 1.0E-4
                        && Math.abs(bat.getBbHeight() - 0.9F) < 1.0E-4,
                "the mutant bat should be 1.0 wide and 0.9 tall");
        helper.succeed();
    }

    public static void mutantBatSwoopHurtsOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        var bat = mobAndDummy(helper, EntityTypesInit.MUTANT_BAT.get(), 3, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(bat.startSwoop(dummy), "the bat did not start a swoop");
        helper.assertTrue(bat.getAttackKind() == MutantBatEntity.AttackKind.SWOOP,
                "the swoop is not the current attack");
        helper.assertFalse(bat.startSwoop(dummy), "the bat started a second swoop mid-attack");
        helper.assertFalse(bat.startScreech(), "the bat screeched mid-swoop");
        assertHurtOnlyAfterWindUp(helper, dummy, MutantBatEntity.AttackKind.SWOOP.windUpTicks, 6,
                "the swoop");
    }

    public static void mutantBatScreechSlowsOnlyAfterWindUp(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 3, 10, 4);
        var bat = spawn(helper, EntityTypesInit.MUTANT_BAT.get(), new BlockPos(1, 2, 1));
        bat.setNoAi(true);
        var near = mockPlayerAt(helper, new Vec3(1.5, 2.0, 3.5));
        var far = mockPlayerAt(helper, new Vec3(1.5, 2.0, 9.5));
        helper.assertTrue(bat.startScreech(), "the bat did not start a screech");
        helper.assertTrue(bat.getAttackKind() == MutantBatEntity.AttackKind.SCREECH,
                "the screech is not the current attack");
        helper.assertFalse(bat.startScreech(), "the bat started a second screech mid-attack");
        int windUp = MutantBatEntity.AttackKind.SCREECH.windUpTicks;
        helper.runAfterDelay(1,
                () -> helper.assertFalse(near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                        "the screech slowed a player on the first tick, with no wind-up"));
        helper.runAfterDelay(windUp - 3,
                () -> helper.assertFalse(near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                        "the screech slowed a player before the wind-up finished"));
        helper.runAfterDelay(windUp + 2, () -> {
            helper.assertTrue(near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "the screech did not slow a player within 6 blocks");
            helper.assertTrue(near.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 0,
                    "the screech should apply Slowness I");
            helper.assertTrue(near.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration() > 40,
                    "the screech should slow for about 3 seconds");
            helper.assertFalse(far.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "the screech slowed a player 8 blocks away");
            finish(helper);
        });
    }

    public static void mutantBatLootDrops(GameTestHelper helper) {
        var bat = helper.spawn(EntityTypesInit.MUTANT_BAT.get(), new BlockPos(1, 4, 1));
        assertLootExists(helper, "entities/mutant_bat", bat, Items.LEATHER, 100);
        assertLootExists(helper, "entities/mutant_bat", bat, ItemInit.ANIMO_MUTAGEN.get(), 3000);
        helper.assertTrue(mutagenDrops(helper, "entities/mutant_bat", bat, 2000) < 400,
                "the mutant bat drops the mutagen too often (it should be rare)");
        helper.succeed();
    }

    public static void mutantBatSpawnRulesAreRegistered(GameTestHelper helper) {
        assertMutantSpawns(helper, EntityTypesInit.MUTANT_BAT.get(),
                java.util.List.of(Biomes.DARK_FOREST, Biomes.PLAINS, Biomes.DESERT,
                        Biomes.STONY_PEAKS, Biomes.LUSH_CAVES, Biomes.DRIPSTONE_CAVES),
                4, 1, 3, java.util.List.of(Biomes.NETHER_WASTES, Biomes.THE_END));
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var plains = biomes.getHolderOrThrow(Biomes.PLAINS);
        int cave = MutantBatSpawns.CAVE_DEPTH;
        helper.assertTrue(MutantBatSpawns.livesAt(plains, cave), "no bats in caves under plains");
        helper.assertFalse(MutantBatSpawns.livesAt(plains, 0), "bats on the surface of plains");
        helper.assertTrue(MutantBatSpawns.livesAt(biomes.getHolderOrThrow(Biomes.DARK_FOREST), 0),
                "no bats on the surface of dark forests");
        for (var avoided : java.util.List.of(Biomes.DEEP_DARK, Biomes.MUSHROOM_FIELDS)) {
            helper.assertFalse(MutantBatSpawns.livesAt(biomes.getHolderOrThrow(avoided), 5 * cave),
                    "bats in " + avoided.location());
        }
        helper.succeed();
    }

    /** How many of `kills` loot rolls include the Animo Mutagen. */
    private static int mutagenDrops(GameTestHelper helper, String path,
            net.minecraft.world.entity.Mob mob, int kills) {
        LootTable table = entityLootTable(helper, path);
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.THIS_ENTITY, mob)
            .withParameter(LootContextParams.ORIGIN, mob.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, mob.damageSources().generic())
            .create(LootContextParamSets.ENTITY);
        int count = 0;
        for (long seed = 0; seed < kills; seed++) {
            if (table.getRandomItems(params, seed)
                .stream()
                .anyMatch(stack -> stack.is(ItemInit.ANIMO_MUTAGEN.get()))) {
                count++;
            }
        }
        return count;
    }

    /**
     * The mob has an on-ground placement, is in the spawn list of each given biome with the given
     * weight and group size, and is missing from the `absent` biomes.
     */
    private static <T extends net.minecraft.world.entity.Mob> void assertMutantSpawns(
            GameTestHelper helper, EntityType<T> type,
            java.util.List<net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>> present,
            int weight, int min, int max,
            java.util.List<net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>> absent) {
        helper.assertTrue(
                net.minecraft.world.entity.SpawnPlacements.getPlacementType(
                        type) == net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                type.getDescriptionId() + " has no on-ground spawn placement on this loader");
        helper.assertTrue(net.minecraft.world.entity.SpawnPlacements.getHeightmapType(
                type) == net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                type.getDescriptionId() + " spawn placement uses the wrong heightmap");
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : present) {
            var entry = biomes.getOrThrow(key)
                .getMobSettings()
                .getMobs(net.minecraft.world.entity.MobCategory.MONSTER)
                .unwrap()
                .stream()
                .filter(data -> data.type == type)
                .findFirst();
            helper.assertTrue(entry.isPresent(),
                    type.getDescriptionId() + " is missing from the spawns of " + key.location());
            entry.ifPresent(data -> helper.assertTrue(
                    data.getWeight().asInt() == weight && data.minCount == min
                            && data.maxCount == max,
                    "wrong spawn weight or group size for " + type.getDescriptionId() + " in "
                            + key.location()));
        }
        for (var key : absent) {
            helper.assertTrue(
                    biomes.getOrThrow(key)
                        .getMobSettings()
                        .getMobs(net.minecraft.world.entity.MobCategory.MONSTER)
                        .unwrap()
                        .stream()
                        .noneMatch(data -> data.type == type),
                    type.getDescriptionId() + " should not spawn in " + key.location());
        }
    }

    /**
     * A mock player standing at the given spot of the test, added to the level and cleaned up by
     * finish.
     */
    private static net.minecraft.world.entity.player.Player mockPlayerAt(GameTestHelper helper,
            Vec3 relative) {
        var player = helper.makeMockPlayer();
        Vec3 spot = helper.absoluteVec(relative);
        player.moveTo(spot.x, spot.y, spot.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(player);
        SPAWNED.computeIfAbsent(helper, h -> new java.util.ArrayList<>()).add(player);
        return player;
    }

    /**
     * A fresh ServerPlayer ignores damage for its first 3 seconds; that timer is found by value.
     */
    static void skipSpawnProtection(ServerPlayer player) {
        try {
            for (var field : ServerPlayer.class.getDeclaredFields()) {
                if (field.getType() == int.class
                        && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    if (field.getInt(player) == 60) {
                        field.setInt(player, 0);
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------------ Diagon's mobs (#122)

    public static void diagonMobsHaveAttributes(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 6, 3, 5);
        var shrine = spawn(helper, EntityTypesInit.HEART_SHRINE.get(), new BlockPos(1, 2, 1));
        var lucubra = spawn(helper, EntityTypesInit.LUCUBRA.get(), new BlockPos(3, 2, 1));
        var cultist = spawn(helper, EntityTypesInit.ESOTERICA.get(), new BlockPos(5, 2, 1));
        helper.assertTrue(shrine.getMaxHealth() == 40.0F, "the shrine should have 40 health");
        helper.assertTrue(shrine.getAttributeValue(Attributes.ARMOR) > 0.0,
                "the shrine should have armour");
        helper.assertTrue(shrine.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 1.0,
                "the shrine should resist all knockback");
        helper.assertTrue(shrine.fireImmune() && shrine.canBreatheUnderwater(),
                "the shrine should not burn or drown");
        helper.assertTrue(shrine.isBeating(), "a living heart beats");
        helper.assertTrue(lucubra.getMaxHealth() == 24.0F, "the Lucubra should have 24 health");
        helper.assertTrue(cultist.getMaxHealth() == 30.0F, "the Esoterica should have 30 health");
        helper.assertTrue(
                Math.abs(lucubra.getBbWidth() - 1.2F) < 0.01F
                        && Math.abs(cultist.getBbHeight() - 1.95F) < 0.01F,
                "the hitboxes are wrong");
        finish(helper);
    }

    public static void diagonMobLootDrops(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 6, 3, 5);
        var lucubra = spawn(helper, EntityTypesInit.LUCUBRA.get(), new BlockPos(1, 2, 1));
        var cultist = spawn(helper, EntityTypesInit.ESOTERICA.get(), new BlockPos(3, 2, 1));
        var shrine = spawn(helper, EntityTypesInit.HEART_SHRINE.get(), new BlockPos(5, 2, 1));
        assertLootExists(helper, "entities/lucubra", lucubra, Items.SLIME_BALL, 100);
        assertLootExists(helper, "entities/lucubra", lucubra, Items.ROTTEN_FLESH, 100);
        assertLootExists(helper, "entities/esoterica", cultist, Items.GOLD_NUGGET, 100);
        assertLootExists(helper, "entities/esoterica", cultist, Items.GOLD_INGOT, 3000);
        helper.assertTrue(helper.getLevel()
            .getServer()
            .getLootData()
            .getLootTable(shrine.getType()
                .getDefaultLootTable()) == net.minecraft.world.level.storage.loot.LootTable.EMPTY,
                "the shrine has a loot table");
        finish(helper);
    }

    public static void esotericaBoltHurtsOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        var cultist = mobAndDummy(helper, EntityTypesInit.ESOTERICA.get(), 5, dummyBox);
        helper.assertTrue(cultist.startBolt(dummyBox[0]), "no bolt was started");
        helper.assertFalse(cultist.startDagger(dummyBox[0]), "it stabbed mid-throw");
        assertHurtOnlyAfterWindUp(helper, dummyBox[0], EsotericaEntity.AttackKind.BOLT.windUpTicks,
                16, "the dark bolt");
    }

    public static void esotericaDaggerHurtsOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        var cultist = mobAndDummy(helper, EntityTypesInit.ESOTERICA.get(), 2, dummyBox);
        helper.assertTrue(cultist.startDagger(dummyBox[0]), "no stab was started");
        assertHurtOnlyAfterWindUp(helper, dummyBox[0],
                EsotericaEntity.AttackKind.DAGGER.windUpTicks, 3, "the dagger");
    }

    public static void lucubraLeapBitesOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        var lucubra = mobAndDummy(helper, EntityTypesInit.LUCUBRA.get(), 3, dummyBox);
        helper.assertTrue(lucubra.startLeap(dummyBox[0]), "no leap was started");
        assertHurtOnlyAfterWindUp(helper, dummyBox[0], LucubraEntity.LEAP_WIND_UP_TICKS, 4,
                "the bite");
    }

    /**
     * A survival player that damage and effects really apply to. It is not added to the level, so
     * nothing but the test and the Lucubra changes it.
     */
    private static ServerPlayer latchTarget(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "lucubraHost"));
        new net.minecraft.server.network.ServerGamePacketListenerImpl(level.getServer(),
                new net.minecraft.network.Connection(
                        net.minecraft.network.protocol.PacketFlow.SERVERBOUND),
                player);
        player.setGameMode(GameType.SURVIVAL);
        skipSpawnProtection(player);
        BlockPos feet = helper.absolutePos(pos);
        player.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
        return player;
    }

    private static LucubraEntity stillLucubra(GameTestHelper helper, BlockPos pos) {
        LucubraEntity lucubra = spawn(helper, EntityTypesInit.LUCUBRA.get(), pos);
        lucubra.setNoAi(true);
        // a neighbouring test's area attack would knock it off
        lucubra.setInvulnerable(true);
        return lucubra;
    }

    private static boolean isClean(ServerPlayer player) {
        return !player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                && !player.hasEffect(MobEffects.DARKNESS);
    }

    /** Ticks after a leap starts by which it has landed. */
    private static final int LEAP_LANDED = LucubraEntity.LEAP_WIND_UP_TICKS + 3;

    public static void lucubraLatchHurtsAndTimesOut(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 3, 4, 5);
        var lucubra = stillLucubra(helper, new BlockPos(1, 2, 1));
        var player = latchTarget(helper, new BlockPos(1, 2, 3));
        float full = player.getHealth();
        helper.assertTrue(lucubra.startLeap(player), "no leap was started");
        helper.runAfterDelay(LucubraEntity.LEAP_WIND_UP_TICKS - 3,
                () -> helper.assertTrue(!lucubra.isLatched() && isClean(player),
                        "it latched before the wind-up ended"));
        helper.runAfterDelay(LEAP_LANDED, () -> {
            helper.assertTrue(lucubra.getHost() == player, "it did not latch");
            helper.assertTrue(
                    player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                            && player.hasEffect(MobEffects.DARKNESS),
                    "the latch gives Slowness and Darkness");
            helper.assertTrue(lucubra.getY() > player.getY() + 1.0, "it is not on the head");
        });
        helper.runAfterDelay(LEAP_LANDED + 24,
                () -> helper.assertTrue(Math.abs(full - player.getHealth() - 1.0F) < 0.01F,
                        "about a second of latch should cost 1 health, cost "
                                + (full - player.getHealth())));
        helper.runAfterDelay(LEAP_LANDED + LucubraEntity.LATCH_TICKS, () -> {
            helper.assertFalse(lucubra.isLatched(), "the latch never timed out");
            helper.assertTrue(isClean(player), "the player was not left clean");
            finish(helper);
        });
    }

    public static void lucubraLatchBreaksWhenHit(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 3, 4, 5);
        var lucubra = stillLucubra(helper, new BlockPos(1, 2, 1));
        var player = latchTarget(helper, new BlockPos(1, 2, 3));
        lucubra.startLeap(player);
        helper.runAfterDelay(LEAP_LANDED, () -> {
            helper.assertTrue(lucubra.isLatched(), "it did not latch");
            // the host can knock it off too
            lucubra.setInvulnerable(false);
            lucubra.hurt(player.damageSources().playerAttack(player), 1.0F);
            helper.assertFalse(lucubra.isLatched(), "a hit did not knock it off");
            helper.assertTrue(isClean(player), "the player was not left clean");
        });
        helper.runAfterDelay(LEAP_LANDED + 20, () -> {
            lucubra.setPos(player.getX(), player.getY(), player.getZ() - 1.5);
            helper.assertTrue(lucubra.startLeap(player), "no second leap was started");
        });
        helper.runAfterDelay(LEAP_LANDED * 2 + 20, () -> {
            helper.assertFalse(lucubra.isLatched(), "it latched again within 100 ticks");
            finish(helper);
        });
    }

    public static void lucubraSwarmGivesAPause(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 3, 4, 5);
        var first = stillLucubra(helper, new BlockPos(1, 2, 1));
        var second = stillLucubra(helper, new BlockPos(0, 2, 1));
        var player = latchTarget(helper, new BlockPos(1, 2, 3));
        first.startLeap(player);
        helper.runAfterDelay(LEAP_LANDED, () -> {
            helper.assertTrue(first.isLatched(), "it did not latch");
            first.setInvulnerable(false);
            first.hurt(player.damageSources().playerAttack(player), 1.0F);
            helper.assertFalse(first.isLatched(), "a hit did not knock it off");
            helper.assertTrue(second.startLeap(player), "the second one did not leap");
        });
        helper.runAfterDelay(LEAP_LANDED * 2, () -> {
            helper.assertFalse(second.isLatched(), "the second one latched straight after");
            finish(helper);
        });
    }

    public static void lucubraLatchBlockedByHelmetAndCreative(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 6, 4, 5);
        var first = stillLucubra(helper, new BlockPos(1, 2, 1));
        var helmeted = latchTarget(helper, new BlockPos(1, 2, 3));
        helmeted.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        float full = helmeted.getHealth();
        var second = stillLucubra(helper, new BlockPos(5, 2, 1));
        var creative = latchTarget(helper, new BlockPos(5, 2, 3));
        creative.setGameMode(GameType.CREATIVE);
        helper.assertTrue(first.startLeap(helmeted), "no leap was started");
        second.startLeap(creative);
        helper.runAfterDelay(LEAP_LANDED, () -> {
            helper.assertFalse(first.isLatched(), "it latched through a helmet");
            helper.assertTrue(isClean(helmeted) && helmeted.getHealth() == full,
                    "bouncing off a helmet should do nothing to the player");
            helper.assertTrue(first.getDeltaMovement().z < 0, "it did not bounce off");
            helper.assertFalse(second.isLatched(), "it latched onto a creative player");
            finish(helper);
        });
    }

    public static void lucubraLatchNeverSticks(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 6, 4, 5);
        var first = stillLucubra(helper, new BlockPos(1, 2, 1));
        var second = stillLucubra(helper, new BlockPos(2, 2, 1));
        var player = latchTarget(helper, new BlockPos(1, 2, 3));
        var third = stillLucubra(helper, new BlockPos(5, 2, 1));
        var leaver = latchTarget(helper, new BlockPos(5, 2, 3));
        first.startLeap(player);
        third.startLeap(leaver);
        helper.runAfterDelay(LEAP_LANDED, () -> {
            helper.assertTrue(first.isLatched() && third.isLatched(), "they did not latch");
            float before = player.getHealth();
            player.invulnerableTime = 0;
            second.startLeap(player);
            leaver.discard();
            helper.runAfterDelay(LEAP_LANDED, () -> {
                helper.assertFalse(second.isLatched(), "a second one latched onto the same head");
                helper.assertTrue(player.getHealth() < before, "the second one did not bite");
                helper.assertFalse(third.isLatched(), "it stayed on a player who left");
                first.discard();
                helper.assertFalse(first.isLatched(), "removing it did not end the latch");
                helper.assertTrue(isClean(player), "the player was not left clean");
                finish(helper);
            });
        });
    }

    /** A husk (it does not burn) facing +Z, for an Esoterica to get behind. */
    private static net.minecraft.world.entity.monster.Husk dodgedHusk(GameTestHelper helper) {
        var husk = spawn(helper, EntityType.HUSK, new BlockPos(3, 2, 5));
        husk.setNoAi(true);
        husk.setYRot(0.0F);
        husk.setYHeadRot(0.0F);
        return husk;
    }

    private static EsotericaEntity stillEsoterica(GameTestHelper helper) {
        EsotericaEntity cultist =
                spawn(helper, EntityTypesInit.ESOTERICA.get(), new BlockPos(3, 2, 8));
        cultist.setNoAi(true);
        return cultist;
    }

    public static void esotericaDodgesBehindAttacker(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 7, 10, 4);
        var cultist = stillEsoterica(helper);
        var husk = dodgedHusk(helper);
        cultist.hurt(cultist.damageSources().mobAttack(husk), 1.0F);
        helper.assertTrue(cultist.isFaded() && cultist.isInvisible(), "it did not fade out");
        helper.assertFalse(cultist.hurt(cultist.damageSources().mobAttack(husk), 5.0F),
                "it was hurt while faded");
        helper.assertFalse(cultist.startDagger(husk), "it attacked while faded");
        helper.runAfterDelay(EsotericaEntity.FADE_TICKS + 3, () -> {
            helper.assertFalse(cultist.isFaded() || cultist.isInvisible(), "it never came back");
            double behind = husk.getZ() - cultist.getZ();
            double away = Math.hypot(cultist.getX() - husk.getX(), behind);
            helper.assertTrue(behind > 1.5, "it is not behind the attacker: " + behind);
            helper.assertTrue(away > 1.9 && away < 3.1, "it is " + away + " blocks away");
            BlockPos ground = cultist.blockPosition().below();
            helper.assertTrue(
                    helper.getLevel()
                        .getBlockState(ground)
                        .isFaceSturdy(helper.getLevel(), ground, net.minecraft.core.Direction.UP),
                    "it is not on solid ground");
            cultist.invulnerableTime = 0;
            cultist.hurt(cultist.damageSources().mobAttack(husk), 1.0F);
            helper.assertFalse(cultist.isFaded(), "it dodged again within its cooldown");
            finish(helper);
        });
    }

    public static void esotericaDodgesProjectiles(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 7, 10, 4);
        var cultist = stillEsoterica(helper);
        var husk = dodgedHusk(helper);
        var arrow = new net.minecraft.world.entity.projectile.Arrow(helper.getLevel(), husk);
        Vec3 from = helper.absoluteVec(new Vec3(3.5, 3.0, 6.0));
        arrow.setPos(from.x, from.y, from.z);
        arrow.shoot(0.0, 0.05, 1.0, 0.5F, 0.0F);
        helper.getLevel().addFreshEntity(arrow);
        SPAWNED.get(helper).add(arrow);
        float full = cultist.getHealth();
        helper.runAfterDelay(3,
                () -> helper.assertTrue(cultist.isFaded(), "it did not dodge the arrow"));
        helper.runAfterDelay(EsotericaEntity.FADE_TICKS + 4, () -> {
            helper.assertTrue(cultist.getHealth() == full, "the arrow hit it");
            helper.assertTrue(cultist.getZ() < husk.getZ(), "it is not behind the shooter");
            finish(helper);
        });
    }

    public static void esotericaDoesNotDodgeWithoutRoom(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 7, 10, 5);
        for (int x = 0; x <= 6; x++) {
            for (int z = 0; z <= 3; z++) {
                for (int y = 2; y <= 6; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        var cultist = stillEsoterica(helper);
        var husk = dodgedHusk(helper);
        Vec3 before = cultist.position();
        helper.assertTrue(cultist.hurt(cultist.damageSources().mobAttack(husk), 1.0F),
                "the hit did not land");
        helper.assertFalse(cultist.isFaded() || cultist.isInvisible(),
                "it faded with nowhere to go");
        helper.runAfterDelay(EsotericaEntity.FADE_TICKS + 3, () -> {
            helper.assertTrue(cultist.position().distanceTo(before) < 0.5, "it moved anyway");
            finish(helper);
        });
    }

    public static void staleRiftMobsRemoveThemselves(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 9, 5, 5);
        int stale = RiftSavedData.get(helper.getLevel()).fightId() + 1000;
        var types = List.of(EntityTypesInit.HEART_SHRINE.get(), EntityTypesInit.LUCUBRA.get(),
                EntityTypesInit.ESOTERICA.get());
        var old = new java.util.ArrayList<net.minecraft.world.entity.Mob>();
        var free = new java.util.ArrayList<net.minecraft.world.entity.Mob>();
        for (int i = 0; i < types.size(); i++) {
            var leftover = spawn(helper, types.get(i), new BlockPos(1 + 3 * i, 2, 1));
            ((RiftMob) leftover).setFightId(stale);
            old.add(leftover);
            free.add(spawn(helper, types.get(i), new BlockPos(1 + 3 * i, 2, 4)));

            var tag = leftover.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            var loaded = types.get(i).create(helper.getLevel());
            loaded.load(tag);
            helper.assertTrue(((RiftMob) loaded).getFightId() == stale,
                    "the fight id was not saved");
        }
        helper.runAfterDelay(3, () -> {
            old.forEach(mob -> helper.assertTrue(mob.isRemoved(),
                    "a stale " + mob.getType().toShortString() + " stayed"));
            free.forEach(mob -> helper.assertTrue(mob.isAlive(),
                    "a " + mob.getType().toShortString() + " with no fight left"));
            helper.assertTrue(helper.getLevel()
                .getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                        old.get(0).getBoundingBox().inflate(2.0))
                .isEmpty(), "removal dropped something");
            // one that becomes stale later, as a mob lured past a new fight's reach would
            ((RiftMob) free.get(1)).setFightId(stale);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(free.get(1).isRemoved(), "a mob that became stale stayed");
            helper.assertTrue(free.get(0).isAlive(), "a shrine with no fight left");
            finish(helper);
        });
    }

    public static void riftMobsSpareEachOther(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        var cultist = mobAndDummy(helper, EntityTypesInit.ESOTERICA.get(), 6, dummyBox);
        var lucubra = stillLucubra(helper, new BlockPos(1, 2, 3));
        prepareArena(helper, 3, 2, 6, 4, 4);
        var shrine = spawn(helper, EntityTypesInit.HEART_SHRINE.get(), new BlockPos(4, 2, 3));
        helper.assertFalse(
                cultist.canAttack(lucubra) || cultist.canAttack(shrine)
                        || lucubra.canAttack(cultist) || lucubra.canAttack(shrine),
                "a minion would target a rift mob");
        helper.assertFalse(lucubra.startLeap(cultist), "the Lucubra leapt at an Esoterica");
        helper.assertFalse(cultist.startDagger(shrine), "the Esoterica stabbed the shrine");
        helper.assertFalse(
                shrine.hurt(cultist.damageSources().mobAttack(lucubra), 5.0F)
                        || lucubra.hurt(cultist.damageSources().mobAttack(cultist), 5.0F)
                        || cultist.hurt(cultist.damageSources().mobAttack(lucubra), 5.0F),
                "a rift mob hurt another");
        // the Lucubra stands right between the thrower and its target
        helper.assertTrue(cultist.startBolt(dummyBox[0]), "no bolt was started");
        float full = dummyBox[0].getHealth();
        helper.runAfterDelay(EsotericaEntity.AttackKind.BOLT.windUpTicks + 16, () -> {
            helper.assertTrue(dummyBox[0].getHealth() < full, "the bolt did not pass over it");
            helper.assertTrue(lucubra.getHealth() == lucubra.getMaxHealth(),
                    "the bolt hurt a rift mob");
            finish(helper);
        });
    }

    public static void heartShrineStaysPutAndDies(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 5, 5, 5);
        var shrine = spawn(helper, EntityTypesInit.HEART_SHRINE.get(), new BlockPos(2, 3, 2));
        Vec3 spot = shrine.position();
        var golem = spawn(helper, EntityType.IRON_GOLEM, new BlockPos(2, 2, 3));
        var boat = spawn(helper, EntityType.BOAT, new BlockPos(4, 2, 2));
        var player = helper.makeMockPlayer();
        shrine.push(1.0, 0.5, 1.0);
        shrine.push(golem);
        shrine.knockback(2.0, 1.0, 1.0);
        shrine.setDeltaMovement(0.5, 0.5, 0.5);
        helper.assertFalse(shrine.isPushable() || shrine.canBeLeashed(player),
                "the shrine can be pushed or leashed");
        helper.assertFalse(shrine.startRiding(boat), "the shrine got into a boat");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(shrine.position().distanceTo(spot) < 1.0E-6, "the shrine moved");
            shrine.hurt(shrine.damageSources().playerAttack(player), 1000.0F);
            helper.assertTrue(shrine.isDeadOrDying(), "a player could not kill the shrine");
            helper.assertFalse(shrine.isBeating(), "a dead heart still beats");
            finish(helper);
        });
    }

    // ------------------------------------------------------------------ hit box parts (#122)

    public static void tentaclePartsPassDamageOnOnce(GameTestHelper helper) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        helper.startSequence().thenIdle(25).thenExecute(() -> {
            var parts = partsOf(helper, tentacle);
            helper.assertTrue(parts.size() == 4, "expected 4 parts, found " + parts.size());
            var source = tentacle.damageSources().explosion(null, null);
            float health = tentacle.getHealth();
            helper.assertTrue(parts.get(1).hurt(source, 10.0F), "a part passed nothing on");
            float once = health - tentacle.getHealth();
            helper.assertTrue(once > 0.0F, "a hit on a part did not hurt the tentacle");
            // without the guard, lost invulnerable frames would let one blast count per box
            tentacle.invulnerableTime = 0;
            for (var part : parts) {
                part.hurt(source, 10.0F);
            }
            tentacle.hurt(source, 10.0F);
            helper.assertTrue(health - tentacle.getHealth() == once,
                    "one source that reached several boxes counted more than once");
            tentacle.invulnerableTime = 0;
            parts.get(2).push(1.0, 1.0, 1.0);
            parts.get(2).setSecondsOnFire(5);
            helper.assertFalse(tentacle.isOnFire(), "the tentacle caught fire");
            helper.assertFalse(parts.get(2).isPushable() || parts.get(2).canBeCollidedWith(),
                    "a part collides");
            finish(helper);
        });
    }

    public static void swordHitOnPartWorksLikeAHitOnTheMob(GameTestHelper helper,
            ServerPlayer player) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        BlockPos feet = helper.absolutePos(new BlockPos(2, 2, -2));
        player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0.0F, 0.0F);
        player.getAbilities().instabuild = false;
        // a test player is never ticked, so no attack would charge up or pick up the sword's damage
        player.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(1024.0);
        ItemStack sword = new ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
        sword.enchant(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, 5);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        player.getAttributes()
            .addTransientAttributeModifiers(
                    sword.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND));
        helper.startSequence().thenIdle(25).thenExecute(() -> {
            var part = partsOf(helper, tentacle).get(0);
            float onPart = swing(tentacle, player, part);
            helper.assertTrue(sword.getDamageValue() == 1,
                    "a hit on a part cost no durability: " + sword.getDamageValue());
            float onMob = swing(tentacle, player, tentacle);
            helper.assertTrue(Math.abs(onPart - onMob) < 0.01F,
                    "a part took " + onPart + ", the mob itself " + onMob);
            helper.assertTrue(onPart > 8.0F, "sharpness was lost on a part: " + onPart);
            player.fallDistance = 1.0F;
            float falling = swing(tentacle, player, part);
            helper.assertTrue(falling > onPart * 1.2F, "no critical hit on a part: " + falling);
            player.fallDistance = 0.0F;
            finish(helper);
        });
    }

    private static float swing(DiagonTentacleEntity tentacle, ServerPlayer player,
            net.minecraft.world.entity.Entity target) {
        tentacle.invulnerableTime = 0;
        tentacle.setHealth(tentacle.getMaxHealth());
        player.attack(target);
        return tentacle.getMaxHealth() - tentacle.getHealth();
    }

    public static void shotsOnPartsHurtTheOwner(GameTestHelper helper, ServerPlayer player) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        BlockPos feet = helper.absolutePos(new BlockPos(2, 2, -3));
        player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0.0F, 0.0F);
        helper.startSequence().thenIdle(25).thenExecute(() -> {
            var parts = partsOf(helper, tentacle);
            // high above the mob's own box, so only a part can be in the way
            Vec3 at = parts.get(2).getBoundingBox().getCenter();
            Vec3 from = at.add(0.0, 0.0, -2.0);
            var level = helper.getLevel();

            var arrow =
                    new net.minecraft.world.entity.projectile.Arrow(level, from.x, from.y, from.z);
            arrow.shoot(0.0, 0.0, 1.0, 2.0F, 0.0F);
            assertShotHurts(helper, tentacle, arrow, "an arrow");

            var shard = new CrystalShardEntity(player, from);
            shard.shoot(0.0, 0.0, 1.0, 1.8F, 0.0F);
            assertShotHurts(helper, tentacle, shard, "a crystal shard");

            tentacle.invulnerableTime = 0;
            float health = tentacle.getHealth();
            var fireball = new net.minecraft.world.entity.projectile.SmallFireball(level, player,
                    0.0, 0.0, 1.0);
            OmnitrixPowerService.applyFireballHit(player, fireball, parts.get(2));
            helper.assertTrue(tentacle.getHealth() < health, "a fireball did nothing to a part");

            var dark = new EsotericBoltEntity(level,
                    spawn(helper, EntityTypesInit.ESOTERICA.get(), new BlockPos(6, 2, -3)));
            dark.setPos(from);
            dark.shoot(0.0, 0.0, 1.0, 1.8F, 0.0F);
            tentacle.invulnerableTime = 0;
            health = tentacle.getHealth();
            flyFor(dark, 4);
            helper.assertTrue(tentacle.getHealth() == health && !dark.isRemoved(),
                    "a rift mob's bolt stopped at a tentacle");
            dark.discard();
            finish(helper);
        });
    }

    private static void flyFor(net.minecraft.world.entity.projectile.Projectile shot, int ticks) {
        for (int tick = 0; tick < ticks && !shot.isRemoved(); tick++) {
            shot.tick();
        }
    }

    private static void assertShotHurts(GameTestHelper helper, DiagonTentacleEntity tentacle,
            net.minecraft.world.entity.projectile.Projectile shot, String what) {
        tentacle.invulnerableTime = 0;
        float health = tentacle.getHealth();
        flyFor(shot, 6);
        helper.assertTrue(tentacle.getHealth() < health, what + " did nothing to a part");
        shot.discard();
    }

    public static void partsGoWithTheirOwner(GameTestHelper helper) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        DiagonTentacleEntity other =
                spawn(helper, EntityTypesInit.DIAGON_TENTACLE.get(), new BlockPos(6, 2, 8));
        other.setControlled(true);
        List<HitboxPartEntity> first = new ArrayList<>();
        List<HitboxPartEntity> second = new ArrayList<>();
        helper.startSequence().thenIdle(25).thenExecute(() -> {
            first.addAll(partsOf(helper, tentacle));
            second.addAll(partsOf(helper, other));
            helper.assertTrue(first.size() == 4 && second.size() == 4, "parts are missing");
            var part = first.get(0);
            helper.assertFalse(part.saveAsPassenger(new net.minecraft.nbt.CompoundTag()),
                    "a part would be saved");
            helper.assertFalse(part.getType().canSummon(), "a part can be summoned");
            helper.assertTrue(part.getPickResult() == null, "a part can be picked");
            tentacle.discard();
            other.kill();
        }).thenExecuteAfter(3, () -> {
            helper.assertTrue(first.stream().allMatch(HitboxPartEntity::isRemoved),
                    "parts outlived a removed owner");
            helper.assertTrue(second.stream().allMatch(HitboxPartEntity::isRemoved),
                    "parts outlived a dead owner");
            finish(helper);
        });
    }

    // ------------------------------------------------------------------ Diagon (#122)

    public static void diagonHasAttributes(GameTestHelper helper) {
        DiagonEntity diagon = testDiagon(helper);
        var sources = diagon.damageSources();
        helper.assertTrue(
                diagon.getMaxHealth() == 800.0F
                        && diagon.getAttributeValue(Attributes.ARMOR) == 14.0
                        && diagon.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 1.0
                        && diagon.getAttributeValue(Attributes.FOLLOW_RANGE) == 64.0,
                "wrong attributes");
        helper.assertTrue(diagon.getBbWidth() == 3.0F && diagon.getBbHeight() == 4.0F,
                "the colossus's own box is " + diagon.getBbWidth() + " by " + diagon.getBbHeight());
        helper.assertTrue(
                diagon.fireImmune() && !diagon.removeWhenFarAway(1000.0)
                        && !diagon.canChangeDimensions() && !diagon.isPushable(),
                "he can burn, despawn, change dimension or be pushed");
        for (var source : List.of(sources.fall(), sources.drown(), sources.inWall(),
                sources.cramming())) {
            helper.assertTrue(diagon.isInvulnerableTo(source),
                    "he can be hurt by " + source.getMsgId());
        }
        helper.assertTrue(diagon.getPhase() == 1 && !diagon.isTransitioning(),
                "he does not start as the colossus");
        Vec3 spot = diagon.position();
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            helper.assertTrue(diagon.getArenaCentre().equals(diagon.blockPosition()),
                    "a spawned Diagon should be rooted where he stands");
            diagon.push(1.0, 1.0, 1.0);
            diagon.setDeltaMovement(1.0, 1.0, 1.0);
            diagon.move(net.minecraft.world.entity.MoverType.PISTON, new Vec3(1.0, 0.0, 0.0));
        }).thenExecuteAfter(3, () -> {
            helper.assertTrue(diagon.position().equals(spot), "something moved him");
            finishDiagon(helper);
        });
    }

    public static void diagonChangesOnceAtHalfHealth(GameTestHelper helper) {
        DiagonEntity diagon = testDiagon(helper);
        var generic = diagon.damageSources().generic();
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            diagon.hurt(generic, 1000.0F);
            helper.assertTrue(diagon.getHealth() == 760.0F && !diagon.isTransitioning(),
                    "one huge hit should take 40 and no more: " + diagon.getHealth());
            diagon.setHealth(410.0F);
            diagon.invulnerableTime = 0;
            diagon.hurt(diagon.damageSources().magic(), 1000.0F);
            helper.assertTrue(diagon.getHealth() == 400.0F,
                    "he should stop at exactly half: " + diagon.getHealth());
            helper.assertTrue(diagon.isTransitioning() && diagon.getPhase() == 1,
                    "the change did not begin");
        }).thenExecuteAfter(DiagonEntity.TRANSITION_TICKS - 5, () -> {
            helper.assertTrue(diagon.isTransitioning() && diagon.getPhase() == 1,
                    "the change ended early");
        }).thenExecuteAfter(7, () -> {
            helper.assertTrue(!diagon.isTransitioning() && diagon.getPhase() == 2,
                    "he did not become the serpent");
            helper.assertTrue(diagon.getBbWidth() == 2.4F && diagon.getBbHeight() == 5.0F,
                    "the serpent's box is " + diagon.getBbWidth() + " by " + diagon.getBbHeight());
            diagon.invulnerableTime = 0;
            diagon.hurt(generic, 30.0F);
        }).thenExecuteAfter(5, () -> {
            helper.assertTrue(diagon.getHealth() == 370.0F && !diagon.isTransitioning()
                    && diagon.getPhase() == 2, "the change happened twice");
            finishDiagon(helper);
        });
    }

    public static void diagonHasPartsOnlyAsTheColossus(GameTestHelper helper) {
        DiagonEntity diagon = testDiagon(helper);
        List<HitboxPartEntity> colossus = new ArrayList<>();
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            colossus.addAll(diagonParts(helper, diagon));
            helper.assertTrue(colossus.size() == 5, "expected 5 parts, found " + colossus.size());
            var low = colossus.get(DiagonEntity.TORSO_LOW).getBoundingBox();
            helper.assertTrue(Math.abs(low.minY - diagon.getY()) < 1.0E-6,
                    "the lowest part is out of reach of the floor");
            helper.assertTrue(
                    colossus.get(DiagonEntity.HEAD).getBoundingBox().maxY > diagon.getY() + 15.0,
                    "the head is too low");
            diagon.setHealth(400.0F);
        }).thenExecuteAfter(DiagonEntity.TRANSITION_TICKS + 5, () -> {
            helper.assertTrue(diagon.getPhase() == 2, "he did not change");
            helper.assertTrue(colossus.stream().allMatch(HitboxPartEntity::isRemoved)
                    && diagonParts(helper, diagon).isEmpty(), "the serpent kept parts");
            finishDiagon(helper);
        });
    }

    public static void diagonHeadTakesMore(GameTestHelper helper) {
        DiagonEntity diagon = testDiagon(helper);
        var generic = diagon.damageSources().generic();
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            var parts = diagonParts(helper, diagon);
            float health = diagon.getHealth();
            parts.get(DiagonEntity.TORSO_LOW).hurt(generic, 10.0F);
            helper.assertTrue(health - diagon.getHealth() == 10.0F,
                    "the torso took " + (health - diagon.getHealth()));
            diagon.invulnerableTime = 0;
            health = diagon.getHealth();
            parts.get(DiagonEntity.HEAD).hurt(diagon.damageSources().generic(), 10.0F);
            helper.assertTrue(health - diagon.getHealth() == 15.0F,
                    "the head took " + (health - diagon.getHealth()));
            finishDiagon(helper);
        });
    }

    public static void diagonCapsOneHit(GameTestHelper helper) {
        DiagonEntity diagon = testDiagon(helper);
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            var parts = diagonParts(helper, diagon);
            float health = diagon.getHealth();
            var blast = diagon.damageSources().explosion(null, null);
            for (var part : parts) {
                part.hurt(blast, 500.0F);
            }
            helper.assertTrue(health - diagon.getHealth() <= DiagonEntity.MAX_HIT,
                    "one blast took " + (health - diagon.getHealth()));
            diagon.invulnerableTime = 0;
            health = diagon.getHealth();
            parts.get(DiagonEntity.HEAD).hurt(diagon.damageSources().generic(), 500.0F);
            helper.assertTrue(health - diagon.getHealth() == DiagonEntity.MAX_HIT,
                    "a hit on the head took " + (health - diagon.getHealth()));
            diagon.invulnerableTime = 0;
            health = diagon.getHealth();
            diagon.hurt(diagon.damageSources().fellOutOfWorld(), 100.0F);
            helper.assertTrue(health - diagon.getHealth() == 100.0F,
                    "a source that bypasses invulnerability was capped");
            finishDiagon(helper);
        });
    }

    public static void diagonFeelsAscalon(GameTestHelper helper) {
        DiagonEntity diagon = testDiagon(helper);
        var player = helper.makeMockPlayer();
        player.setPos(diagon.position().add(2.0, 0.0, 0.0));
        float expected = net.minecraft.world.damagesource.CombatRules
            .getDamageAfterAbsorb(DiagonEntity.ASCALON_MIN_HIT, 14.0F, 0.0F);
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            float health = diagon.getHealth();
            diagon.hurt(diagon.damageSources().playerAttack(player), 1.0F);
            helper.assertTrue(health - diagon.getHealth() < 1.0F && !diagon.isWounded(),
                    "a bare hand did too much");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.SWORD.get()));
            diagon.invulnerableTime = 0;
            health = diagon.getHealth();
            diagon.hurt(diagon.damageSources().playerAttack(player), 1.0F);
            helper.assertTrue(Math.abs(health - diagon.getHealth() - expected) < 0.01F,
                    "Ascalon took " + (health - diagon.getHealth()) + ", not " + expected);
            helper.assertTrue(diagon.isWounded(), "Ascalon left no wound");
            health = diagon.getHealth();
            diagon.heal(1.0F);
            helper.assertTrue(diagon.getHealth() == health, "he healed while wounded");
        }).thenExecuteAfter(DiagonEntity.WOUND_TICKS - 3, () -> {
            helper.assertTrue(diagon.isWounded(), "the wound closed early");
        }).thenExecuteAfter(6, () -> {
            helper.assertFalse(diagon.isWounded(), "the wound never closed");
            float health = diagon.getHealth();
            diagon.heal(1.0F);
            helper.assertTrue(diagon.getHealth() > health, "he could not heal afterwards");
            finishDiagon(helper);
        });
    }

    public static void riftMobsCannotHurtDiagon(GameTestHelper helper) {
        DiagonEntity diagon = testDiagon(helper);
        var lucubra =
                still(helper, EntityTypesInit.LUCUBRA.get(), diagonSpot(helper).offset(6, 0, 6));
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            var bite = diagon.damageSources().mobAttack(lucubra);
            helper.assertFalse(diagon.hurt(bite, 20.0F), "a rift mob hurt him");
            helper.assertFalse(diagonParts(helper, diagon).get(DiagonEntity.HEAD).hurt(bite, 20.0F),
                    "a rift mob hurt his head");
            helper.assertTrue(diagon.getHealth() == diagon.getMaxHealth(), "he lost health");
            helper.assertFalse(diagon.canAttack(lucubra), "he would attack a rift mob");
            finishDiagon(helper);
        });
    }

    public static void diagonCannotBeHurtWhileChanging(GameTestHelper helper) {
        DiagonEntity diagon = testDiagon(helper);
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> diagon.setHealth(400.0F))
            .thenExecuteAfter(10, () -> {
                helper.assertTrue(diagon.isTransitioning(), "the change did not begin");
                var generic = diagon.damageSources().generic();
                helper.assertFalse(diagon.hurt(generic, 20.0F), "he was hurt while changing");
                helper.assertFalse(
                        diagonParts(helper, diagon).get(DiagonEntity.HEAD).hurt(generic, 20.0F),
                        "a part was hurt while he changed");
                helper.assertTrue(diagon.getHealth() == 400.0F, "he lost health");
                helper.assertTrue(diagon.hurt(diagon.damageSources().fellOutOfWorld(), 20.0F),
                        "a source that bypasses invulnerability was refused");
                finishDiagon(helper);
            });
    }

    public static void diagonFinishesTheChangeAfterAReload(GameTestHelper helper) {
        DiagonEntity[] diagon = {testDiagon(helper)};
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> diagon[0].setHealth(400.0F))
            .thenExecuteAfter(20, () -> {
                helper.assertTrue(diagon[0].isTransitioning(), "the change did not begin");
                diagon[0] = reload(helper, diagon[0],
                        EntityTypesInit.DIAGON.get().create(helper.getLevel()));
                helper.assertTrue(diagon[0].isTransitioning() && diagon[0].getPhase() == 1,
                        "the change was lost in the reload");
            })
            // less than a whole change is left: it must not start over
            .thenExecuteAfter(DiagonEntity.TRANSITION_TICKS - 15, () -> {
                helper.assertTrue(diagon[0].getPhase() == 2 && !diagon[0].isTransitioning(),
                        "the change did not finish");
                diagon[0] = reload(helper, diagon[0],
                        EntityTypesInit.DIAGON.get().create(helper.getLevel()));
            })
            .thenExecuteAfter(5, () -> {
                helper.assertTrue(diagon[0].getPhase() == 2 && !diagon[0].isTransitioning()
                        && diagon[0].getHealth() == 400.0F, "the change happened again");
                helper.assertTrue(diagon[0].getBbWidth() == 2.4F,
                        "a loaded serpent has a box " + diagon[0].getBbWidth() + " wide");
                finishDiagon(helper);
            });
    }

    public static void diagonFinishesDyingAfterAReload(GameTestHelper helper) {
        int[] ends = {0};
        testDiagon(helper).discard();
        DiagonEntity[] diagon = {countingDiagon(helper, ends)};
        diagon[0].moveTo(Vec3.atBottomCenterOf(helper.absolutePos(diagonSpot(helper))));
        helper.getLevel().addFreshEntity(diagon[0]);
        var player = helper.makeMockPlayer();
        player.setPos(diagon[0].position().add(2.0, 0.0, 0.0));
        AABB around = diagon[0].getBoundingBox().inflate(8.0);
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> diagon[0].setHealth(400.0F))
            .thenExecuteAfter(DiagonEntity.TRANSITION_TICKS + 2, () -> {
                // one an earlier test left may be lying about, or still on its way here
                helper.getLevel()
                    .getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class,
                            around.inflate(8.0))
                    .forEach(net.minecraft.world.entity.Entity::discard);
                diagon[0].setHealth(1.0F);
                diagon[0].hurt(diagon[0].damageSources().playerAttack(player), 40.0F);
                helper.assertTrue(diagon[0].isDeadOrDying(), "he did not die");
            })
            .thenExecuteAfter(50, () -> {
                diagon[0] = reload(helper, diagon[0], countingDiagon(helper, ends));
                helper.assertTrue(diagon[0].isDeadOrDying() && diagon[0].deathTime >= 45,
                        "the death was lost in the reload: " + diagon[0].deathTime);
            })
            .thenExecuteAfter(DiagonEntity.DEATH_TICKS - 60, () -> {
                helper.assertTrue(!diagon[0].isRemoved() && ends[0] == 0, "he was gone too soon");
                var early = helper.getLevel()
                    .getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, around);
                helper.assertTrue(early.isEmpty(),
                        "experience came before the end: " + early.stream()
                            .map(orb -> "value " + orb.getValue() + " aged " + orb.tickCount
                                    + " at " + orb.position())
                            .toList());
            })
            .thenExecuteAfter(15, () -> {
                helper.assertTrue(diagon[0].isRemoved(), "the death never finished");
                helper.assertTrue(ends[0] == 1, "the end ran " + ends[0] + " times");
                var orbs = helper.getLevel()
                    .getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, around);
                helper.assertFalse(orbs.isEmpty(), "no experience at the end");
                orbs.forEach(net.minecraft.world.entity.Entity::discard);
                finishDiagon(helper);
            });
    }

    private static DiagonEntity countingDiagon(GameTestHelper helper, int[] ends) {
        return new DiagonEntity(EntityTypesInit.DIAGON.get(), helper.getLevel()) {
            @Override
            protected void onDeathFinished() {
                ends[0]++;
            }
        };
    }

    public static void arrowAtTheEdgeOfDiagonHits(GameTestHelper helper) {
        DiagonEntity diagon = testDiagon(helper);
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            // well outside his own box, level with the upper torso
            Vec3 from = diagon.position().add(3.3, 5.3, -6.0);
            var arrow = new net.minecraft.world.entity.projectile.Arrow(helper.getLevel(), from.x,
                    from.y, from.z);
            arrow.shoot(0.0, 0.0, 1.0, 2.0F, 0.0F);
            float health = diagon.getHealth();
            flyFor(arrow, 6);
            arrow.discard();
            helper.assertTrue(diagon.getHealth() < health, "an arrow passed through his side");
            finishDiagon(helper);
        });
    }

    public static void diagonRefusesTheOtherShapesAttacks(GameTestHelper helper) {
        testDiagon(helper).discard();
        List<String> impacts = new ArrayList<>();
        DiagonEntity diagon = new DiagonEntity(EntityTypesInit.DIAGON.get(), helper.getLevel()) {
            @Override
            protected void onAttackImpact(AttackKind kind) {
                impacts.add(kind + " " + getAttackTicks());
            }
        };
        diagon.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(diagonSpot(helper))));
        helper.getLevel().addFreshEntity(diagon);
        SPAWNED.computeIfAbsent(helper, h -> new ArrayList<>()).add(diagon);
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            for (var kind : List.of(DiagonEntity.AttackKind.NONE, DiagonEntity.AttackKind.BITE,
                    DiagonEntity.AttackKind.RAIN, DiagonEntity.AttackKind.BLINK)) {
                helper.assertFalse(diagon.startAttack(kind), "the colossus began " + kind);
            }
            helper.assertTrue(diagon.startAttack(DiagonEntity.AttackKind.SLAM), "no slam");
            helper.assertFalse(diagon.startAttack(DiagonEntity.AttackKind.WAVE),
                    "a second attack began over the first");
            helper.assertTrue(
                    diagon.isAttacking() && diagon.getAttackKind() == DiagonEntity.AttackKind.SLAM,
                    "the slam is not under way");
        }).thenExecuteAfter(DiagonEntity.AttackKind.SLAM.windUpTicks - 3, () -> {
            helper.assertTrue(impacts.isEmpty(), "the slam landed early");
        }).thenExecuteAfter(30, () -> {
            helper.assertTrue(impacts.equals(List.of("SLAM 24")), "impacts: " + impacts);
            helper.assertFalse(diagon.isAttacking(), "the slam never ended");
            helper.assertTrue(diagon.startAttack(DiagonEntity.AttackKind.LIGHTNING),
                    "no lightning");
            diagon.setHealth(400.0F);
        }).thenExecuteAfter(2, () -> {
            helper.assertTrue(diagon.isTransitioning() && !diagon.isAttacking(),
                    "the change did not stop the attack");
            for (var kind : DiagonEntity.AttackKind.values()) {
                helper.assertFalse(diagon.startAttack(kind), "he began " + kind + " mid-change");
            }
        }).thenExecuteAfter(DiagonEntity.TRANSITION_TICKS, () -> {
            for (var kind : List.of(DiagonEntity.AttackKind.SLAM, DiagonEntity.AttackKind.WAVE)) {
                helper.assertFalse(diagon.startAttack(kind), "the serpent began " + kind);
            }
            helper.assertTrue(diagon.startAttack(DiagonEntity.AttackKind.BITE), "no bite");
        }).thenExecuteAfter(DiagonEntity.AttackKind.BITE.windUpTicks + 2, () -> {
            helper.assertTrue(impacts.equals(List.of("SLAM 24", "BITE 10")), "impacts: " + impacts);
            finishDiagon(helper);
        });
    }

    public static void diagonGlidesWithoutLeavingThePlatform(GameTestHelper helper) {
        DiagonEntity diagon = testDiagon(helper);
        BlockPos spot = diagonSpot(helper);
        // a husk on a block of its own, across a gap from the platform
        BlockPos island = spot.offset(14, 0, 0);
        helper.setBlock(island.below(), Blocks.STONE);
        var husk = still(helper, EntityType.HUSK, island);
        double floor = diagon.getY();
        helper.startSequence()
            .thenIdle(3)
            .thenExecute(() -> diagon.setHealth(400.0F))
            .thenExecuteAfter(DiagonEntity.TRANSITION_TICKS + DiagonEntity.EMERGE_TICKS, () -> {
                diagon.setTarget(husk);
            })
            .thenExecuteAfter(80, () -> {
                double edge = helper.absolutePos(spot).getX() + DIAGON_ARENA + 1;
                double gone = diagon.getX() - helper.absolutePos(spot).getX();
                helper.assertTrue(gone > 5.0, "he did not glide to his target: " + gone);
                helper.assertTrue(diagon.getX() + 1.1 <= edge,
                        "he went over the edge: " + diagon.getX() + " past " + edge);
                helper.assertTrue(diagon.getY() == floor, "he left the floor's height");
                helper.setBlock(island.below(), Blocks.AIR);
                finishDiagon(helper);
            });
    }

    private static final int DIAGON_ARENA = 8;

    /** The middle of his arena, far above any terrain: the test area may be inside solid stone. */
    // ------------------------------------------------------------------ Diagon's attacks (#122)

    private static final int FIGHT_ARENA = 27;

    public static void diagonSlamHitsInFrontOnly(GameTestHelper helper) {
        DiagonEntity diagon = stillDiagon(helper);
        var front = fightDummy(helper, 0, 6);
        var behind = fightDummy(helper, 0, -6);
        helper.startSequence()
            .thenIdle(3)
            .thenExecute(() -> drive(helper, diagon, DiagonEntity.AttackKind.SLAM))
            .thenExecuteAfter(DiagonEntity.AttackKind.SLAM.windUpTicks - 3,
                    () -> assertHealth(helper, front, 20.0F, "the slam landed early"))
            .thenExecuteAfter(6, () -> {
                assertHealth(helper, front, 20.0F - DiagonAttacks.SLAM_DAMAGE, "in front");
                assertHealth(helper, behind, 20.0F, "behind him");
                helper.assertTrue(front.getDeltaMovement().z > 0.0, "not knocked away from him");
                finishDiagon(helper);
            });
    }

    public static void diagonRingMissesAJumpAndAWall(GameTestHelper helper) {
        DiagonEntity diagon = stillDiagon(helper);
        var standing = fightDummy(helper, 6, 0);
        var airborne = fightDummy(helper, -6, 0);
        airborne.setPos(airborne.getX(), airborne.getY() + 1.2, airborne.getZ());
        var covered = fightDummy(helper, 0, 6);
        BlockPos wall = diagonSpot(helper).offset(0, 0, 4);
        helper.setBlock(wall, Blocks.STONE);
        helper.startSequence()
            .thenIdle(3)
            .thenExecute(() -> drive(helper, diagon, DiagonEntity.AttackKind.WAVE))
            .thenExecuteAfter(DiagonEntity.AttackKind.WAVE.windUpTicks + 10, () -> {
                assertHealth(helper, standing, 20.0F - DiagonAttacks.WAVE_DAMAGE, "standing");
                helper.assertTrue(standing.getDeltaMovement().y > 0.3, "not knocked up");
                assertHealth(helper, airborne, 20.0F, "in the air");
                assertHealth(helper, covered, 20.0F, "behind a wall");
                helper.setBlock(wall, Blocks.AIR);
                finishDiagon(helper);
            });
    }

    public static void diagonLightningStaysOnItsMark(GameTestHelper helper) {
        DiagonEntity diagon = stillDiagon(helper);
        ServerPlayer stays = fighter(helper, 5, 0);
        ServerPlayer moves = fighter(helper, -5, 0);
        var atOldMark = fightDummy(helper, -5, 1);
        helper.startSequence()
            .thenIdle(3)
            .thenExecute(() -> drive(helper, diagon, DiagonEntity.AttackKind.LIGHTNING))
            .thenExecuteAfter(5, () -> moves.moveTo(moves.getX(), moves.getY(), moves.getZ() + 6))
            .thenExecuteAfter(DiagonEntity.AttackKind.LIGHTNING.windUpTicks, () -> {
                // a player's share depends on the difficulty, so only the villager is exact
                helper.assertTrue(stays.getHealth() < 20.0F, "a player on a mark was missed");
                assertHealth(helper, moves, 20.0F, "moved off the mark");
                assertHealth(helper, atOldMark, 20.0F - DiagonAttacks.LIGHTNING_DAMAGE,
                        "left on the mark");
                finishFight(helper, stays, moves);
            });
    }

    public static void diagonIgnoresDistantAttackers(GameTestHelper helper) {
        DiagonEntity diagon = stillDiagon(helper);
        var player = helper.makeMockPlayer();
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            Vec3 centre = diagon.position();
            var shot = diagon.damageSources().playerAttack(player);
            for (Vec3 far : List.of(new Vec3(45, 0, 0), new Vec3(30, 30, 0))) {
                player.setPos(centre.add(far));
                helper.assertFalse(diagon.hurt(shot, 10.0F), "hurt from " + far);
            }
            helper.assertTrue(diagon.getHealth() == diagon.getMaxHealth(), "he lost health");
            player.setPos(centre.add(30, 0, 0));
            helper.assertTrue(diagon.hurt(shot, 10.0F), "refused at 30 blocks");
            // the arrival platform's far corner, on its lamp post, in Way Big's size
            Vec3 corner = Vec3.atBottomCenterOf(RiftArena.arrival(BlockPos.ZERO))
                .add(4.7, 2.0, 5.7)
                .subtract(Vec3.atBottomCenterOf(BlockPos.ZERO));
            helper.assertTrue(corner.length() < DiagonAttacks.LIGHTNING_RANGE,
                    "the arrival platform reaches " + corner.length() + " out");
            finishDiagon(helper);
        });
    }

    public static void diagonLightningReachesHighTargets(GameTestHelper helper) {
        DiagonEntity diagon = stillDiagon(helper);
        ServerPlayer high = fighter(helper, 5, 0);
        ServerPlayer hovering = fighter(helper, -5, 0);
        BlockPos slab = diagonSpot(helper).offset(-5, 0, 0);
        helper.setBlock(slab, Blocks.STONE_SLAB);
        for (ServerPlayer player : List.of(high, hovering)) {
            player.setNoGravity(true);
        }
        high.moveTo(high.getX(), high.getY() + 30.0, high.getZ());
        // more than 4 above the slab that is found under them
        hovering.moveTo(hovering.getX(), hovering.getY() + 4.9, hovering.getZ());
        helper.startSequence()
            .thenIdle(3)
            .thenExecute(() -> drive(helper, diagon, DiagonEntity.AttackKind.LIGHTNING))
            .thenExecuteAfter(DiagonEntity.AttackKind.LIGHTNING.windUpTicks + 2, () -> {
                helper.assertTrue(high.getHealth() < 20.0F, "30 blocks up was missed");
                helper.assertTrue(hovering.getHealth() < 20.0F, "hovering over a slab was missed");
                helper.setBlock(slab, Blocks.AIR);
                finishFight(helper, high, hovering);
            });
    }

    public static void diagonWoundedLightningIsWeaker(GameTestHelper helper) {
        DiagonEntity diagon = stillDiagon(helper);
        ServerPlayer player = fighter(helper, 5, 0);
        var dummy = fightDummy(helper, 5, 1);
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            wound(helper, diagon);
            drive(helper, diagon, DiagonEntity.AttackKind.LIGHTNING);
        }).thenExecuteAfter(DiagonEntity.AttackKind.LIGHTNING.windUpTicks + 2, () -> {
            assertHealth(helper, dummy, 20.0F - DiagonAttacks.LIGHTNING_DAMAGE / 2.0F, "wounded");
            finishFight(helper, player);
        });
    }

    public static void diagonAscalonSendsLightningBack(GameTestHelper helper) {
        DiagonEntity diagon = stillDiagon(helper);
        ServerPlayer player = fighter(helper, 5, 0);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ItemInit.SWORD.get()));
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            Vec3 spot = player.position();
            player.startUsingItem(InteractionHand.OFF_HAND);
            for (int tick = 0; tick < 6; tick++) {
                tickInPlace(player, spot);
            }
            helper.assertTrue(player.isBlocking(), "the shield is not up");
            drive(helper, diagon, DiagonEntity.AttackKind.LIGHTNING);
        }).thenExecuteAfter(DiagonEntity.AttackKind.LIGHTNING.windUpTicks + 2, () -> {
            assertHealth(helper, player, 20.0F, "the one who sent it back");
            assertHealth(helper, diagon, 800.0F - DiagonAttacks.REFLECTED_DAMAGE, "Diagon");
            finishFight(helper, player);
        });
    }

    public static void diagonShrinesHealHim(GameTestHelper helper) {
        DiagonEntity diagon = stillDiagon(helper);
        HeartShrineEntity shrine = spawn(helper, EntityTypesInit.HEART_SHRINE.get(),
                diagonSpot(helper).offset(6, 0, 0));
        shrine.setNoAi(true);
        float[] health = new float[1];
        // the shrine's fight must be the current one, or it removes itself
        RiftSavedData data = RiftSavedData.get(helper.getLevel());
        int fight = data.fightId();
        RiftSavedData.State state = data.state();
        data.setFightId(5);
        data.setState(RiftSavedData.State.IDLE);
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            shrine.setFightId(5);
            diagon.setHealth(600.0F);
        }).thenExecuteAfter(25, () -> {
            assertHealth(helper, diagon, 600.0F, "another fight's shrine");
            shrine.setFightId(0);
        }).thenExecuteAfter(30, () -> {
            helper.assertTrue(diagon.getHealth() >= 602.0F && diagon.getHealth() <= 604.0F,
                    "three draws of 1 expected: " + diagon.getHealth());
            wound(helper, diagon);
            health[0] = diagon.getHealth();
        }).thenExecuteAfter(30, () -> {
            assertHealth(helper, diagon, health[0], "wounded");
            asSerpent(diagon);
            diagon.setHealth(300.0F);
        }).thenExecuteAfter(30, () -> {
            helper.assertTrue(!diagon.isWounded() && diagon.getPhase() == 2, "not the serpent");
            assertHealth(helper, diagon, 300.0F, "the serpent");
            shrine.discard();
            data.setFightId(fight);
            data.setState(state);
            finishDiagon(helper);
        });
    }

    public static void diagonSeveredTentacleStaggersAndReturns(GameTestHelper helper) {
        DiagonEntity diagon = fightArena(helper);
        ServerPlayer player = bystander(helper);
        List<DiagonTentacleEntity> first = new ArrayList<>();
        helper.startSequence()
            .thenWaitUntil(() -> assertTentacles(helper, diagon, 2))
            .thenExecute(() -> {
                first.addAll(diagon.attacks().getTentacles());
                for (var tentacle : first) {
                    double out = Math.sqrt(tentacle.distanceToSqr(diagon.position()));
                    helper.assertTrue(
                            out >= DiagonAttacks.TENTACLE_MIN_DISTANCE - 0.1
                                    && out <= DiagonAttacks.TENTACLE_MAX_DISTANCE + 0.1,
                            "a tentacle " + out + " out");
                }
                helper.assertTrue(first.get(0).distanceTo(first.get(1)) >= 6.0F,
                        "tentacles on top of each other");
                // both in one tick: each must count
                first.forEach(DiagonTentacleEntity::kill);
                assertHealth(helper, diagon, 800.0F - 2 * DiagonAttacks.SEVER_DAMAGE, "severed");
                helper.assertTrue(diagon.attacks().isStaggered() && !diagon.isAttacking(),
                        "not staggered");
                helper.assertFalse(diagon.startAttack(DiagonEntity.AttackKind.WAVE),
                        "attacked while staggered");
            })
            .thenExecuteAfter(DiagonAttacks.REPLACE_TICKS - 20,
                    () -> assertTentacles(helper, diagon, 0))
            .thenWaitUntil(() -> assertTentacles(helper, diagon, 2))
            .thenExecute(() -> {
                helper.assertTrue(
                        first.stream().noneMatch(diagon.attacks().getTentacles()::contains),
                        "a severed one came back");
                finishFight(helper, player);
            });
    }

    public static void diagonTentaclesSubmergeAtTheChangeAndDeath(GameTestHelper helper) {
        DiagonEntity[] diagon = {fightArena(helper)};
        ServerPlayer player = bystander(helper);
        List<DiagonTentacleEntity> raised = new ArrayList<>();
        helper.startSequence()
            .thenWaitUntil(() -> assertTentacles(helper, diagon[0], 2))
            .thenExecute(() -> {
                raised.addAll(diagon[0].attacks().getTentacles());
                diagon[0].setHealth(400.0F);
            })
            .thenExecuteAfter(2, () -> assertSubmerging(helper, raised, "the change"))
            .thenExecuteAfter(DiagonEntity.TRANSITION_TICKS + 15, () -> {
                helper.assertTrue(diagon[0].getPhase() == 2 && liveTentacles(helper).isEmpty(),
                        "the serpent has tentacles");
                diagon[0].discard();
                raised.clear();
                diagon[0] = spawn(helper, EntityTypesInit.DIAGON.get(), diagonSpot(helper));
            })
            .thenWaitUntil(() -> assertTentacles(helper, diagon[0], 2))
            .thenExecute(() -> {
                raised.addAll(diagon[0].attacks().getTentacles());
                diagon[0].kill();
            })
            .thenExecuteAfter(2, () -> assertSubmerging(helper, raised, "his death"))
            .thenExecuteAfter(DiagonTentacleEntity.SUBMERGE_TICKS + 3, () -> {
                helper.assertTrue(liveTentacles(helper).isEmpty(), "one stayed up");
                finishFight(helper, player);
            });
    }

    public static void diagonAcidRainStopsAtARoof(GameTestHelper helper) {
        DiagonEntity diagon = stillDiagon(helper);
        ServerPlayer open = fighter(helper, 5, 0);
        ServerPlayer covered = fighter(helper, -5, 0);
        BlockPos roof = diagonSpot(helper).offset(-5, 3, 0);
        helper.setBlock(roof, Blocks.STONE);
        float[] health = new float[1];
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            asSerpent(diagon);
            drive(helper, diagon, DiagonEntity.AttackKind.RAIN);
        }).thenExecuteAfter(DiagonEntity.AttackKind.RAIN.windUpTicks - 3, () -> {
            assertHealth(helper, open, 20.0F, "rain before the warning was over");
        }).thenExecuteAfter(30, () -> {
            helper.assertTrue(open.getHealth() < 20.0F, "the rain did not hurt in the open");
            assertHealth(helper, covered, 20.0F, "under a roof");
            diagon.kill();
            health[0] = open.getHealth();
        }).thenExecuteAfter(25, () -> {
            helper.assertFalse(diagon.attacks().isRaining(), "still raining after his death");
            assertHealth(helper, open, health[0], "after his death");
            helper.setBlock(roof, Blocks.AIR);
            finishFight(helper, open, covered);
        });
    }

    public static void diagonBlinkShowsWhereItLands(GameTestHelper helper) {
        DiagonEntity diagon = stillDiagon(helper);
        var dummy = fightDummy(helper, 0, 3);
        Vec3[] spots = new Vec3[2];
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            asSerpent(diagon);
            diagon.setTarget(dummy);
            spots[0] = diagon.position();
            drive(helper, diagon, DiagonEntity.AttackKind.BLINK);
            spots[1] = diagon.attacks().getBlinkDestination();
            helper.assertTrue(spots[1] != null, "no destination at the start of the wind-up");
            double out = spots[1].subtract(dummy.position()).horizontalDistance();
            helper.assertTrue(
                    out >= DiagonAttacks.BLINK_MIN - 0.01 && out <= DiagonAttacks.BLINK_MAX + 0.01,
                    "destination " + out + " away");
        }).thenExecuteAfter(DiagonEntity.AttackKind.BLINK.windUpTicks - 3, () -> {
            helper.assertTrue(diagon.position().equals(spots[0]), "he went early");
        }).thenExecuteAfter(5, () -> {
            helper.assertTrue(diagon.position().equals(spots[1]),
                    "he is at " + diagon.position() + " and not " + spots[1]);
            helper.assertFalse(helper.getLevel()
                .getBlockState(BlockPos.containing(spots[1].subtract(0, 0.5, 0)))
                .isAir(), "no floor under him");
            finishDiagon(helper);
        });
    }

    public static void diagonWavesRespectTheCaps(GameTestHelper helper) {
        DiagonEntity diagon = fightArena(helper);
        diagon.setNoAi(true);
        ServerPlayer player = bystander(helper);
        var level = helper.getLevel();
        Runnable wave = () -> diagon.attacks().summonWave(level);
        helper.startSequence().thenWaitUntil(() -> {
            // somewhere for them to come up: the player's arrival is still loading those chunks
            BlockPos middle = helper.absolutePos(diagonSpot(helper));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                helper.assertTrue(level.isPositionEntityTicking(middle.relative(side, 16)),
                        "chunks still loading");
            }
        })
            .thenIdle(5)
            .thenExecute(wave)
            .thenExecuteAfter(DiagonAttacks.MINION_WARNING_TICKS - 5,
                    () -> assertMinions(helper, LucubraEntity.class, 0))
            .thenExecuteAfter(7, () -> {
                assertMinions(helper, LucubraEntity.class, 3);
                for (var minion : minions(helper, LucubraEntity.class)) {
                    double out = minion.position().subtract(diagon.position()).horizontalDistance();
                    helper.assertTrue(out > 12.0 && out < 28.0, "a minion " + out + " out");
                }
                wave.run();
            })
            .thenExecuteAfter(22, () -> {
                assertMinions(helper, LucubraEntity.class, 6);
                wave.run();
            })
            .thenExecuteAfter(22, () -> {
                assertMinions(helper, LucubraEntity.class, DiagonAttacks.MAX_LUCUBRA);
                asSerpent(diagon);
                wave.run();
            })
            .thenExecuteAfter(22, () -> {
                assertMinions(helper, EsotericaEntity.class, 2);
                wave.run();
            })
            .thenExecuteAfter(22, wave)
            .thenExecuteAfter(22, () -> {
                assertMinions(helper, EsotericaEntity.class, DiagonAttacks.MAX_ESOTERICA);
                finishFight(helper, player);
            });
    }

    public static void diagonAttacksSpareRiftMobsAndCreative(GameTestHelper helper) {
        DiagonEntity diagon = stillDiagon(helper);
        ServerPlayer witness = fighter(helper, 0, 5);
        ServerPlayer creative = fighter(helper, -1, 5);
        creative.setGameMode(GameType.CREATIVE);
        LucubraEntity lucubra =
                spawn(helper, EntityTypesInit.LUCUBRA.get(), diagonSpot(helper).offset(1, 0, 5));
        lucubra.setNoAi(true);
        Runnable check = () -> {
            helper.assertTrue(witness.getHealth() < 20.0F, "the attack missed altogether");
            assertHealth(helper, lucubra, lucubra.getMaxHealth(), "a rift mob");
            assertHealth(helper, creative, 20.0F, "a creative player");
            witness.setHealth(20.0F);
            witness.invulnerableTime = 0;
        };
        helper.startSequence()
            .thenIdle(3)
            .thenExecute(() -> drive(helper, diagon, DiagonEntity.AttackKind.SLAM))
            .thenExecuteAfter(50, () -> {
                check.run();
                drive(helper, diagon, DiagonEntity.AttackKind.WAVE);
            })
            .thenExecuteAfter(50, () -> {
                check.run();
                drive(helper, diagon, DiagonEntity.AttackKind.LIGHTNING);
            })
            .thenExecuteAfter(55, () -> {
                check.run();
                asSerpent(diagon);
                drive(helper, diagon, DiagonEntity.AttackKind.BITE);
            })
            .thenExecuteAfter(DiagonEntity.AttackKind.BITE.windUpTicks + 2, () -> {
                check.run();
                finishFight(helper, witness, creative);
            });
    }

    public static void diagonTakesHisTentaclesBackAfterAReload(GameTestHelper helper) {
        DiagonEntity[] diagon = {fightArena(helper)};
        ServerPlayer player = bystander(helper);
        List<DiagonTentacleEntity> raised = new ArrayList<>();
        helper.startSequence()
            .thenWaitUntil(() -> assertTentacles(helper, diagon[0], 2))
            .thenExecute(() -> {
                raised.addAll(diagon[0].attacks().getTentacles());
                var tag = new net.minecraft.nbt.CompoundTag();
                diagon[0].saveWithoutId(tag);
                diagon[0].remove(net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);
                diagon[0] = EntityTypesInit.DIAGON.get().create(helper.getLevel());
                diagon[0].load(tag);
                helper.assertTrue(helper.getLevel().addFreshEntity(diagon[0]),
                        "he could not be loaded back");
                SPAWNED.computeIfAbsent(helper, h -> new ArrayList<>()).add(diagon[0]);
            })
            .thenExecuteAfter(130, () -> {
                var held = diagon[0].attacks().getTentacles();
                helper.assertTrue(held.size() == 2 && held.containsAll(raised),
                        "not the same tentacles: " + held.size());
                helper.assertTrue(liveTentacles(helper).size() == 2,
                        "doubles: " + liveTentacles(helper).size());
                float health = diagon[0].getHealth();
                raised.get(0).kill();
                assertHealth(helper, diagon[0], health - DiagonAttacks.SEVER_DAMAGE,
                        "the hook was not set again");
                finishFight(helper, player);
            });
    }

    public static void diagonGivesUpWithNobodyNear(GameTestHelper helper) {
        DiagonEntity diagon = fightArena(helper);
        ServerPlayer player = bystander(helper);
        helper.startSequence()
            .thenWaitUntil(() -> assertTentacles(helper, diagon, 2))
            .thenExecute(() -> {
                // without him the chunks round the boss stop ticking, and a tentacle out in one
                // never sinks
                BlockPos spot = diagonSpot(helper);
                awaitTicking(helper, helper.getLevel(),
                        helper.absolutePos(spot.offset(-FIGHT_ARENA, 0, -FIGHT_ARENA)),
                        helper.absolutePos(spot.offset(FIGHT_ARENA, 0, FIGHT_ARENA)));
                helper.getLevel()
                    .removePlayerImmediately(player,
                            net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            })
            .thenExecuteAfter(DiagonAttacks.GIVE_UP_TICKS - 20,
                    () -> helper.assertFalse(diagon.attacks().isIdle(), "he gave up early"))
            .thenExecuteAfter(30 + DiagonTentacleEntity.SUBMERGE_TICKS, () -> {
                helper.assertTrue(diagon.attacks().isIdle() && !diagon.isAttacking(),
                        "he did not stop");
                helper.assertTrue(diagon.attacks().getTentacles().isEmpty()
                        && liveTentacles(helper).isEmpty(), "his tentacles stayed up");
                finishFight(helper);
            });
    }

    private static DiagonEntity stillDiagon(GameTestHelper helper) {
        DiagonEntity diagon = testDiagon(helper);
        diagon.setNoAi(true);
        return diagon;
    }

    /** His platform, widened to where tentacles and minions come up. */
    private static DiagonEntity fightArena(GameTestHelper helper) {
        fightFloor(helper, Blocks.STONE);
        return testDiagon(helper);
    }

    private static void fightFloor(GameTestHelper helper,
            net.minecraft.world.level.block.Block block) {
        BlockPos under = diagonSpot(helper).below();
        for (int x = -FIGHT_ARENA; x <= FIGHT_ARENA; x++) {
            for (int z = -FIGHT_ARENA; z <= FIGHT_ARENA; z++) {
                helper.setBlock(under.offset(x, 0, z), block);
            }
        }
    }

    private static net.minecraft.world.entity.npc.Villager fightDummy(GameTestHelper helper, int x,
            int z) {
        var dummy = spawn(helper, EntityType.VILLAGER, diagonSpot(helper).offset(x, 0, z));
        dummy.setNoAi(true);
        dummy.setNoGravity(true);
        return dummy;
    }

    /** A survival player in the level, at an offset from where the boss stands. */
    private static ServerPlayer fighter(GameTestHelper helper, int x, int z) {
        ServerPlayer player = tickablePlayer(helper, "diagonFighter", new ArrayList<>());
        player.setGameMode(GameType.SURVIVAL);
        skipSpawnProtection(player);
        Vec3 spot = Vec3.atBottomCenterOf(helper.absolutePos(diagonSpot(helper).offset(x, 0, z)));
        player.moveTo(spot.x, spot.y, spot.z, 0.0F, 0.0F);
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    /** Someone for him to fight who cannot die of it, too close to him for a tentacle to move. */
    private static ServerPlayer bystander(GameTestHelper helper) {
        ServerPlayer player = fighter(helper, 2, 0);
        player.setInvulnerable(true);
        return player;
    }

    private static void drive(GameTestHelper helper, DiagonEntity diagon,
            DiagonEntity.AttackKind kind) {
        helper.assertTrue(diagon.startAttack(kind), "he would not begin " + kind);
    }

    private static void asSerpent(DiagonEntity diagon) {
        var tag = new net.minecraft.nbt.CompoundTag();
        diagon.addAdditionalSaveData(tag);
        tag.putInt("Phase", 2);
        tag.putInt("WoundTicks", 0);
        diagon.readAdditionalSaveData(tag);
    }

    private static void wound(GameTestHelper helper, DiagonEntity diagon) {
        var knight = helper.makeMockPlayer();
        knight.setPos(diagon.position().add(2.0, 0.0, 0.0));
        knight.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ItemInit.SWORD.get()));
        diagon.hurt(diagon.damageSources().playerAttack(knight), 1.0F);
        helper.assertTrue(diagon.isWounded(), "Ascalon did not wound him");
    }

    private static void assertHealth(GameTestHelper helper,
            net.minecraft.world.entity.LivingEntity entity, float expected, String what) {
        helper.assertTrue(Math.abs(entity.getHealth() - expected) < 0.01F,
                what + ": health " + entity.getHealth() + ", expected " + expected);
    }

    private static void assertTentacles(GameTestHelper helper, DiagonEntity diagon, int count) {
        int held = diagon.attacks().getTentacles().size();
        helper.assertTrue(held == count, held + " tentacles, expected " + count);
    }

    private static void assertSubmerging(GameTestHelper helper,
            List<DiagonTentacleEntity> tentacles, String when) {
        for (var tentacle : tentacles) {
            helper.assertTrue(
                    tentacle.isRemoved()
                            || tentacle.getState() == DiagonTentacleEntity.State.SUBMERGE,
                    "a tentacle stayed up at " + when);
        }
    }

    private static <T extends net.minecraft.world.entity.Entity> List<T> minions(
            GameTestHelper helper, Class<T> type) {
        Vec3 centre = Vec3.atBottomCenterOf(helper.absolutePos(diagonSpot(helper)));
        return helper.getLevel()
            .getEntitiesOfClass(type, new AABB(centre, centre).inflate(48.0, 16.0, 48.0),
                    net.minecraft.world.entity.Entity::isAlive);
    }

    private static List<DiagonTentacleEntity> liveTentacles(GameTestHelper helper) {
        return minions(helper, DiagonTentacleEntity.class);
    }

    private static <T extends net.minecraft.world.entity.Mob> void assertMinions(
            GameTestHelper helper, Class<T> type, int count) {
        var found = minions(helper, type);
        // still, so that none wanders off the platform before the next count
        found.forEach(minion -> minion.setNoAi(true));
        helper.assertTrue(found.size() == count,
                found.size() + " " + type.getSimpleName() + ", expected " + count);
    }

    private static void finishFight(GameTestHelper helper, ServerPlayer... players) {
        var level = helper.getLevel();
        for (ServerPlayer player : players) {
            level.removePlayerImmediately(player,
                    net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        var spawned = SPAWNED.get(helper);
        if (spawned != null) {
            spawned.forEach(net.minecraft.world.entity.Entity::discard);
        }
        liveTentacles(helper).forEach(net.minecraft.world.entity.Entity::discard);
        minions(helper, LucubraEntity.class).forEach(net.minecraft.world.entity.Entity::discard);
        minions(helper, EsotericaEntity.class).forEach(net.minecraft.world.entity.Entity::discard);
        fightFloor(helper, Blocks.AIR);
        finish(helper);
    }

    private static BlockPos diagonSpot(GameTestHelper helper) {
        return new BlockPos(2, 220 - helper.absolutePos(BlockPos.ZERO).getY(), 2);
    }

    private static DiagonEntity testDiagon(GameTestHelper helper) {
        BlockPos spot = diagonSpot(helper);
        for (int x = -DIAGON_ARENA; x <= DIAGON_ARENA; x++) {
            for (int z = -DIAGON_ARENA; z <= DIAGON_ARENA; z++) {
                helper.setBlock(spot.offset(x, -1, z), Blocks.STONE);
            }
        }
        clearSpace(helper, spot.offset(-DIAGON_ARENA, 0, -DIAGON_ARENA),
                spot.offset(DIAGON_ARENA, 17, DIAGON_ARENA));
        return spawn(helper, EntityTypesInit.DIAGON.get(), spot);
    }

    private static void finishDiagon(GameTestHelper helper) {
        BlockPos spot = diagonSpot(helper);
        for (int x = -DIAGON_ARENA; x <= DIAGON_ARENA; x++) {
            for (int z = -DIAGON_ARENA; z <= DIAGON_ARENA; z++) {
                helper.setBlock(spot.offset(x, -1, z), Blocks.AIR);
            }
        }
        finish(helper);
    }

    /** Saves him and loads that into a fresh entity, as a chunk reload would. */
    private static DiagonEntity reload(GameTestHelper helper, DiagonEntity old,
            DiagonEntity fresh) {
        var tag = new net.minecraft.nbt.CompoundTag();
        old.saveWithoutId(tag);
        old.discard();
        fresh.load(tag);
        helper.assertTrue(helper.getLevel().addFreshEntity(fresh), "he could not be loaded back");
        SPAWNED.computeIfAbsent(helper, h -> new ArrayList<>()).add(fresh);
        return fresh;
    }

    private static List<HitboxPartEntity> diagonParts(GameTestHelper helper, DiagonEntity diagon) {
        return helper.getLevel()
            .getEntitiesOfClass(HitboxPartEntity.class, diagon.getBoundingBox().inflate(16.0),
                    part -> part.owner() == diagon)
            .stream()
            .sorted(java.util.Comparator.comparingInt(HitboxPartEntity::index))
            .toList();
    }

    // ------------------------------------------------------------------ Diagon's tentacle (#122)

    public static void tentacleCannotBeHurtAsItBreaksOut(GameTestHelper helper) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        var generic = tentacle.damageSources();
        helper.assertTrue(
                tentacle.getMaxHealth() == 60.0F
                        && tentacle.getAttributeValue(Attributes.ARMOR) == 4.0,
                "wrong health or armour");
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            helper.assertFalse(tentacle.hurt(generic.generic(), 5.0F),
                    "it was hurt as it broke out");
            var parts = partsOf(helper, tentacle);
            helper.assertFalse(parts.get(0).hurt(generic.generic(), 5.0F),
                    "a part was hurt as it broke out");
        }).thenExecuteAfter(9, () -> {
            helper.assertTrue(tentacle.getState() == DiagonTentacleEntity.State.EMERGE,
                    "it emerged too quickly");
            helper.assertTrue(tentacle.hurt(generic.generic(), 5.0F),
                    "it could not be hurt late in emerging");
        }).thenExecuteAfter(12, () -> {
            helper.assertTrue(tentacle.isFree(), "it never finished emerging");
            finish(helper);
        });
    }

    private static String lastHurtBy(net.minecraft.world.entity.LivingEntity victim) {
        var last = victim.getLastDamageSource();
        if (last == null) {
            return "nothing";
        }
        // what stands in the column shows what got into a cleared space
        StringBuilder column = new StringBuilder(last.getMsgId() + " of " + last.getEntity());
        BlockPos feet = victim.blockPosition();
        for (int y = -1; y <= 16; y++) {
            BlockState state = victim.level().getBlockState(feet.above(y));
            if (!state.isAir()) {
                column.append(' ')
                    .append(y)
                    .append('=')
                    .append(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                        .getKey(state.getBlock())
                        .getPath());
            }
        }
        return column + " at " + feet;
    }

    public static void tentacleSlamHitsOnlyItsStrip(GameTestHelper helper) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        // +Z from (2, 2, 1): the strip runs to z = 9.5 and is one block to either side
        var near = still(helper, EntityType.VILLAGER, new BlockPos(2, 2, 5));
        var far = still(helper, EntityType.VILLAGER, new BlockPos(2, 2, 9));
        var beyond = still(helper, EntityType.VILLAGER, new BlockPos(2, 2, 12));
        var beside = still(helper, EntityType.VILLAGER, new BlockPos(5, 2, 5));
        var behind = still(helper, EntityType.VILLAGER, new BlockPos(2, 2, -2));
        var jumping = still(helper, EntityType.VILLAGER, new BlockPos(2, 4, 7));
        var rift = still(helper, EntityTypesInit.LUCUBRA.get(), new BlockPos(2, 2, 3));
        var creative = mockPlayerAt(helper, new Vec3(1.8, 2.0, 7.5));
        helper.startSequence().thenIdle(25).thenExecute(() -> {
            helper.assertTrue(tentacle.startSlam(near), "a free tentacle would not slam");
            helper.assertFalse(tentacle.startSlam(far) || tentacle.isFree(),
                    "it took a second slam while busy");
        }).thenExecuteAfter(DiagonTentacleEntity.SLAM_WIND_UP_TICKS, () -> {
            helper.assertTrue(near.getHealth() == near.getMaxHealth(),
                    "the slam hurt during its wind-up: " + lastHurtBy(near));
        }).thenExecuteAfter(6, () -> {
            for (var hit : List.of(near, far)) {
                helper.assertTrue(hit.getMaxHealth() - hit.getHealth() == 12.0F,
                        "the strip took " + (hit.getMaxHealth() - hit.getHealth()) + ", last from "
                                + lastHurtBy(hit));
                helper.assertTrue(hit.getDeltaMovement().y > 0.4, "no knock-up");
            }
            for (var missed : List.of(beyond, beside, behind, jumping, rift)) {
                helper.assertTrue(missed.getHealth() == missed.getMaxHealth(),
                        "the slam hit " + missed.getType().toShortString() + " at "
                                + missed.position().subtract(tentacle.position())
                                + ", last hurt by " + lastHurtBy(missed));
            }
            var last = creative.getLastDamageSource();
            helper.assertTrue(last == null || last.getEntity() != tentacle,
                    "the slam hit a creative player");
            tentacle.invulnerableTime = 0;
            var fromRift = tentacle.damageSources().mobAttack(rift);
            helper.assertFalse(
                    tentacle.hurt(fromRift, 1.0F)
                            || partsOf(helper, tentacle).get(0).hurt(fromRift, 1.0F),
                    "a rift mob hurt the tentacle");
            finish(helper);
        });
    }

    public static void stuckTentacleLiesInItsStripAndTakesMore(GameTestHelper helper) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        var target = spawn(helper, EntityType.ARMOR_STAND, new BlockPos(2, 2, 7));
        float[] upright = new float[1];
        helper.startSequence().thenIdle(25).thenExecute(() -> {
            var parts = partsOf(helper, tentacle);
            helper.assertTrue(parts.get(3).getY() > tentacle.getY() + 6.0,
                    "upright, the last part was only at " + parts.get(3).getY());
            upright[0] = hurtThroughPart(tentacle, parts.get(1));
            helper.assertTrue(tentacle.startSlam(target), "no slam");
        }).thenExecuteAfter(DiagonTentacleEntity.SLAM_IMPACT_TICK + 8, () -> {
            helper.assertTrue(tentacle.getState() == DiagonTentacleEntity.State.STUCK,
                    "not stuck after the slam: " + tentacle.getState());
            var parts = partsOf(helper, tentacle);
            double previous = 0.0;
            for (var part : parts) {
                Vec3 offset = part.position().subtract(tentacle.position());
                helper.assertTrue(
                        offset.z > previous && offset.z < DiagonTentacleEntity.STRIP_LENGTH
                                && Math.abs(offset.x) < 0.01,
                        "part " + part.index() + " is not along the strip: " + offset);
                helper.assertTrue(Math.abs(offset.y) < 0.4 && part.getBbHeight() < 2.0F,
                        "part " + part.index() + " is not lying down: " + offset);
                previous = offset.z;
            }
            float stuck = hurtThroughPart(tentacle, parts.get(1));
            helper.assertTrue(Math.abs(stuck - 1.5F * upright[0]) < 0.01F,
                    "stuck took " + stuck + " against " + upright[0] + " upright");
            tentacle.invulnerableTime = 0;
            float health = tentacle.getHealth();
            tentacle.hurt(tentacle.damageSources().magic(), 10.0F);
            float base = health - tentacle.getHealth();
            helper.assertTrue(Math.abs(base - stuck) < 0.01F,
                    "the base box took " + base + " against " + stuck + " on a part");
        })
            .thenExecuteAfter(DiagonTentacleEntity.STUCK_TICKS + DiagonTentacleEntity.RISE_TICKS,
                    () -> {
                        helper.assertTrue(tentacle.isFree(), "it never got up again");
                        finish(helper);
                    });
    }

    private static float hurtThroughPart(DiagonTentacleEntity tentacle, HitboxPartEntity part) {
        tentacle.invulnerableTime = 0;
        float health = tentacle.getHealth();
        part.hurt(tentacle.damageSources().generic(), 10.0F);
        return health - tentacle.getHealth();
    }

    public static void tentacleSubmergesOrIsSevered(GameTestHelper helper) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        DiagonTentacleEntity other =
                spawn(helper, EntityTypesInit.DIAGON_TENTACLE.get(), new BlockPos(6, 2, 8));
        other.setControlled(true);
        int[] severed = new int[2];
        tentacle.setOnSevered(() -> severed[0]++);
        other.setOnSevered(() -> severed[1]++);
        helper.startSequence().thenIdle(25).thenExecute(() -> {
            tentacle.submerge();
            other.kill();
            other.kill();
        }).thenExecuteAfter(DiagonTentacleEntity.DEATH_TICKS + 4, () -> {
            helper.assertTrue(tentacle.isRemoved() && other.isRemoved(), "one of them stayed");
            helper.assertTrue(severed[0] == 0 && severed[1] == 1,
                    "severed hooks ran " + severed[0] + " and " + severed[1] + " times");
            finish(helper);
        });
    }

    public static void loneTentaclePicksAPlayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DiagonTentacleEntity tentacle = testTentacle(helper);
        tentacle.setControlled(false);
        ServerPlayer player = tickablePlayer(helper, "tentaclePrey", new ArrayList<>());
        player.setGameMode(GameType.SURVIVAL);
        Vec3 spot = helper.absoluteVec(new Vec3(5.5, 2.0, 1.5));
        player.moveTo(spot.x, spot.y, spot.z);
        level.addNewPlayer(player);
        helper.startSequence().thenIdle(55).thenExecute(() -> {
            var state = tentacle.getState();
            float yaw = tentacle.getYRot();
            level.removePlayerImmediately(player,
                    net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            helper.assertTrue(
                    state == DiagonTentacleEntity.State.SLAM
                            || state == DiagonTentacleEntity.State.STUCK,
                    "it did not slam on its own: " + state);
            helper.assertTrue(Math.abs(Mth.wrapDegrees(yaw + 90.0F)) < 2.0F,
                    "it did not face the player: " + yaw);
            finish(helper);
        });
    }

    public static void beamHitsATentaclePart(GameTestHelper helper, ServerPlayer player) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        helper.startSequence().thenIdle(25).thenExecute(() -> {
            transformAtOrigin(helper, player, "eyeguy");
            BlockPos feet = helper.absolutePos(new BlockPos(2, 2, 8));
            player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 180.0F, 0.0F);
            // high up, far above the tentacle's own box
            lookAtCentreOf(player, partsOf(helper, tentacle).get(2));
            float health = tentacle.getHealth();
            helper.assertTrue(OmnitrixService.usePower(player), "Eye Beam was refused");
            float dealt = health - tentacle.getHealth();
            helper.assertTrue(dealt > 11.0F && dealt < 12.0F,
                    "one Eye Beam on a part dealt " + dealt);
            AbilityTicker.forget(player);
            finish(helper);
        });
    }

    public static void areaPowersReachTheTipOfAStuckTentacle(GameTestHelper helper,
            ServerPlayer player) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        var target = spawn(helper, EntityType.ARMOR_STAND, new BlockPos(2, 2, 7));
        helper.startSequence()
            .thenIdle(25)
            .thenExecute(() -> helper.assertTrue(tentacle.startSlam(target), "no slam"))
            .thenExecuteAfter(DiagonTentacleEntity.SLAM_IMPACT_TICK + 8, () -> {
                target.discard();
                transformAtOrigin(helper, player, "fourarms");
                BlockPos feet = helper.absolutePos(new BlockPos(2, 2, 9));
                player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 180.0F, 0.0F);
                AABB reach = player.getBoundingBox().inflate(6.0, 1.5, 6.0);
                helper.assertTrue(!reach.intersects(tentacle.getBoundingBox()),
                        "the base is in reach, so this proves nothing");
                Vec3 rooted = tentacle.position();

                tentacle.invulnerableTime = 0;
                float health = tentacle.getHealth();
                helper.assertTrue(OmnitrixService.usePower(player), "the slam was refused");
                float slam = health - tentacle.getHealth();
                // 24, half as much again while stuck, once
                helper.assertTrue(slam > 34.0F && slam < 36.0F, "the slam dealt " + slam);

                tentacle.invulnerableTime = 0;
                health = tentacle.getHealth();
                helper.assertTrue(OmnitrixService.useSecondaryPower(player), "no thunder clap");
                float clap = health - tentacle.getHealth();
                helper.assertTrue(clap > 14.0F && clap < 15.0F, "the clap dealt " + clap);
                helper.assertTrue(tentacle.position().equals(rooted), "it was pushed about");
                AbilityTicker.forget(player);
                finish(helper);
            });
    }

    public static void raisedShieldStopsATentacleSlam(GameTestHelper helper) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        var villager = spawn(helper, EntityType.VILLAGER, new BlockPos(2, 2, 5));
        villager.setNoAi(true);
        villager.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        villager.setYRot(180.0F);
        villager.setYHeadRot(180.0F);
        float[] health = new float[1];
        helper.startSequence().thenIdle(25).thenExecute(() -> {
            villager.startUsingItem(InteractionHand.OFF_HAND);
            health[0] = villager.getHealth();
            helper.assertTrue(tentacle.startSlam(villager), "no slam");
        }).thenExecuteAfter(DiagonTentacleEntity.SLAM_IMPACT_TICK + 2, () -> {
            helper.assertTrue(villager.isBlocking(), "the shield was not up");
            helper.assertTrue(villager.getHealth() == health[0],
                    "the shield let through " + (health[0] - villager.getHealth()));
            helper.assertTrue(villager.getDeltaMovement().y < 0.1, "knocked up through a shield");
            finish(helper);
        });
    }

    public static void nullVoidPortalLeavesATentacleAlone(GameTestHelper helper) {
        DiagonTentacleEntity tentacle = testTentacle(helper);
        Zombie zombie = spawn(helper, EntityType.ZOMBIE, new BlockPos(6, 2, 3));
        zombie.setNoAi(true);
        var portal = spawn(helper, EntityTypesInit.NULL_VOID_PORTAL.get(), new BlockPos(2, 2, 3));
        Vec3 rooted = tentacle.position();
        helper.startSequence().thenIdle(30).thenExecute(() -> {
            helper.assertTrue(
                    zombie.isRemoved() || zombie.level() != tentacle.level()
                            || zombie.getDeltaMovement().x < -0.02,
                    "the portal did not even pull a zombie");
            helper.assertTrue(
                    tentacle.isAlive() && tentacle.level() == helper.getLevel()
                            && tentacle.position().equals(rooted)
                            && tentacle.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4,
                    "the portal moved the tentacle");
            helper.assertTrue(
                    !NullVoidProjectorItem.banishEntity(helper.getLevel(), tentacle)
                            && !NullVoidProjectorItem.banishEntity(helper.getLevel(),
                                    partsOf(helper, tentacle).get(0)),
                    "the tentacle could be banished");
            portal.discard();
            finish(helper);
        });
    }

    private static DiagonTentacleEntity testTentacle(GameTestHelper helper) {
        prepareArena(helper, -2, -3, 7, 12, 10);
        DiagonTentacleEntity tentacle =
                spawn(helper, EntityTypesInit.DIAGON_TENTACLE.get(), new BlockPos(2, 2, 1));
        // no picking its own targets: it slams when the test says
        tentacle.setControlled(true);
        return tentacle;
    }

    private static List<HitboxPartEntity> partsOf(GameTestHelper helper,
            DiagonTentacleEntity tentacle) {
        return helper.getLevel()
            .getEntitiesOfClass(HitboxPartEntity.class, tentacle.getBoundingBox().inflate(12.0),
                    part -> part.owner() == tentacle)
            .stream()
            .sorted(java.util.Comparator.comparingInt(HitboxPartEntity::index))
            .toList();
    }

    // ------------------------------------------------------------------ Forever Knight (#135)

    public static void foreverKnightHasAttributes(GameTestHelper helper) {
        var knight = helper.spawn(EntityTypesInit.FOREVER_KNIGHT.get(), new BlockPos(1, 2, 1));
        helper.assertTrue(knight instanceof net.minecraft.world.entity.monster.Monster,
                "the Forever Knight should be a hostile monster");
        helper.assertTrue(knight.getMaxHealth() == 30.0F, "Forever Knight should have 30 health");
        helper.assertTrue(knight.getAttributeValue(Attributes.ARMOR) == 4.0,
                "Forever Knight should have 4 armour");
        helper.assertTrue(
                Math.abs(knight.getAttributeValue(Attributes.MOVEMENT_SPEED) - 0.23) < 1.0E-6,
                "Forever Knight should walk at zombie speed");
        helper.assertTrue(knight.getAttributeValue(Attributes.ATTACK_DAMAGE) == 6.0,
                "Forever Knight should slash for 6");
        helper.succeed();
    }

    public static void foreverKnightSlashesOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        // 2 blocks apart sat right at the strike's reach (about 2.13 blocks), so any drift made
        // the slash miss; 1 block keeps the target well inside it.
        var knight = mobAndDummy(helper, EntityTypesInit.FOREVER_KNIGHT.get(), 2, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(knight.startSlash(dummy), "the knight did not start a slash");
        helper.assertTrue(knight.getAttackKind() == ForeverKnightEntity.AttackKind.SLASH,
                "the slash is not the current attack");
        helper.assertFalse(knight.startSlash(dummy),
                "the knight started a second slash mid-attack");
        helper.assertFalse(knight.startBlock(), "the knight raised its shield mid-slash");
        assertHurtOnlyAfterWindUp(helper, dummy, ForeverKnightEntity.AttackKind.SLASH.windUpTicks,
                4, "the slash");
    }

    public static void foreverKnightBlockCutsFrontalDamage(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 8, 5, 4);
        var frontBlocker =
                spawn(helper, EntityTypesInit.FOREVER_KNIGHT.get(), new BlockPos(1, 2, 1));
        var free = spawn(helper, EntityTypesInit.FOREVER_KNIGHT.get(), new BlockPos(4, 2, 1));
        var rearBlocker =
                spawn(helper, EntityTypesInit.FOREVER_KNIGHT.get(), new BlockPos(7, 2, 1));
        var frontGolem = spawn(helper, EntityType.IRON_GOLEM, new BlockPos(1, 2, 3));
        var freeGolem = spawn(helper, EntityType.IRON_GOLEM, new BlockPos(4, 2, 3));
        var rearGolem = spawn(helper, EntityType.IRON_GOLEM, new BlockPos(7, 2, -1));
        for (var mob : java.util.List.of(frontBlocker, free, rearBlocker, frontGolem, freeGolem,
                rearGolem)) {
            mob.setNoAi(true);
        }
        helper.assertTrue(frontBlocker.startBlock() && rearBlocker.startBlock(),
                "the knights did not raise their shields");
        helper.assertTrue(frontBlocker.isShieldUp() && !free.isShieldUp(),
                "only the knights that started a block should be blocking");
        helper.assertFalse(frontBlocker.startSlash(frontGolem),
                "the knight slashed while its shield was up");
        helper.runAfterDelay(2, () -> {
            float full = free.getHealth();
            free.hurt(free.damageSources().mobAttack(freeGolem), 10.0F);
            frontBlocker.hurt(frontBlocker.damageSources().mobAttack(frontGolem), 10.0F);
            rearBlocker.hurt(rearBlocker.damageSources().mobAttack(rearGolem), 10.0F);
            float lostFree = full - free.getHealth();
            float lostFront = frontBlocker.getMaxHealth() - frontBlocker.getHealth();
            float lostRear = rearBlocker.getMaxHealth() - rearBlocker.getHealth();
            helper.assertTrue(lostFree > 0.0F, "an unguarded knight took no damage");
            helper.assertTrue(lostFront > 0.0F && lostFront < lostFree * 0.6F,
                    "a raised shield should cut frontal damage by about 60%: lost " + lostFront
                            + " against " + lostFree + " unguarded");
            helper.assertTrue(Math.abs(lostRear - lostFree) < 0.01F,
                    "a raised shield should not stop a hit from behind: lost " + lostRear
                            + " against " + lostFree);
        });
        helper.runAfterDelay(ForeverKnightEntity.AttackKind.BLOCK.windUpTicks + 3, () -> {
            helper.assertFalse(frontBlocker.isShieldUp(), "the shield stayed up past its 30 ticks");
            finish(helper);
        });
    }

    public static void foreverKnightLootDropsIron(GameTestHelper helper) {
        var knight = helper.spawn(EntityTypesInit.FOREVER_KNIGHT.get(), new BlockPos(1, 2, 1));
        assertLootExists(helper, "entities/forever_knight", knight, Items.IRON_NUGGET, 100);
        assertLootExists(helper, "entities/forever_knight", knight, Items.IRON_INGOT, 200);
        assertLootExists(helper, "entities/forever_knight", knight,
                ItemInit.FOREVER_KNIGHT_SWORD.get(), 4000);
        // the sword is rare (about 5%): far fewer than 15% of 2000 kills may drop one
        LootTable table = entityLootTable(helper, "entities/forever_knight");
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.THIS_ENTITY, knight)
            .withParameter(LootContextParams.ORIGIN, knight.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, knight.damageSources().generic())
            .create(LootContextParamSets.ENTITY);
        int swords = 0;
        for (long seed = 0; seed < 2000; seed++) {
            if (table.getRandomItems(params, seed)
                .stream()
                .anyMatch(stack -> stack.is(ItemInit.FOREVER_KNIGHT_SWORD.get()))) {
                swords++;
            }
        }
        helper.assertTrue(swords > 0 && swords < 300,
                "the Forever Knight sword dropped " + swords + " times in 2000 kills");
        helper.succeed();
    }

    public static void foreverKnightSpawnRulesAreRegistered(GameTestHelper helper) {
        var type = EntityTypesInit.FOREVER_KNIGHT.get();
        helper.assertTrue(
                net.minecraft.world.entity.SpawnPlacements.getPlacementType(
                        type) == net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
                "the Forever Knight has no on-ground spawn placement on this loader");
        helper.assertTrue(net.minecraft.world.entity.SpawnPlacements.getHeightmapType(
                type) == net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                "the Forever Knight spawn placement uses the wrong heightmap");
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : io.github.realyusufismail.bentenmod.entity.ForeverKnightSpawns.BIOMES) {
            var spawns = biomes.getOrThrow(key)
                .getMobSettings()
                .getMobs(net.minecraft.world.entity.MobCategory.MONSTER)
                .unwrap();
            var entry = spawns.stream().filter(data -> data.type == type).findFirst();
            helper.assertTrue(entry.isPresent(),
                    "Forever Knights are missing from the spawns of " + key.location());
            entry.ifPresent(data -> helper.assertTrue(data.getWeight()
                .asInt() == io.github.realyusufismail.bentenmod.entity.ForeverKnightSpawns.WEIGHT
                    && data.minCount == 2 && data.maxCount == 3,
                    "wrong Forever Knight spawn weight or group size in " + key.location()));
        }
        for (var key : java.util.List.of(net.minecraft.world.level.biome.Biomes.PLAINS,
                net.minecraft.world.level.biome.Biomes.FOREST,
                net.minecraft.world.level.biome.Biomes.BIRCH_FOREST,
                net.minecraft.world.level.biome.Biomes.DARK_FOREST)) {
            helper.assertTrue(
                    biomes.getOrThrow(key)
                        .getMobSettings()
                        .getMobs(net.minecraft.world.entity.MobCategory.MONSTER)
                        .unwrap()
                        .stream()
                        .anyMatch(data -> data.type == type),
                    "Forever Knights should spawn in " + key.location());
        }
        var desert = biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.DESERT);
        helper.assertTrue(
                desert.getMobSettings()
                    .getMobs(net.minecraft.world.entity.MobCategory.MONSTER)
                    .unwrap()
                    .stream()
                    .noneMatch(data -> data.type == type),
                "Forever Knights should not spawn in deserts");
        helper.succeed();
    }

    public static void prisonerSwingsOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        NullVoidPrisonerEntity prisoner =
                mobAndDummy(helper, EntityTypesInit.NULL_VOID_PRISONER.get(), 3, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(prisoner.startMelee(dummy), "the prisoner did not start a swing");
        helper.assertTrue(prisoner.getAttackKind() == NullVoidPrisonerEntity.AttackKind.MELEE,
                "the swing is not the current attack");
        helper.assertFalse(prisoner.startMelee(dummy),
                "the prisoner started a second swing mid-attack");
        assertHurtOnlyAfterWindUp(helper, dummy,
                NullVoidPrisonerEntity.AttackKind.MELEE.windUpTicks, 4, "the swing");
    }

    public static void wardenBatonLandsOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        PrisonWardenEntity warden =
                mobAndDummy(helper, EntityTypesInit.PRISON_WARDEN.get(), 3, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(warden.startMelee(dummy), "the warden did not start a baton swing");
        helper.assertTrue(warden.getAttackKind() == PrisonWardenEntity.AttackKind.ATTACK,
                "the baton swing is not the current attack");
        helper.assertFalse(warden.startMelee(dummy),
                "the warden started a second swing mid-attack");
        assertHurtOnlyAfterWindUp(helper, dummy, PrisonWardenEntity.AttackKind.ATTACK.windUpTicks,
                4, "the baton swing");
    }

    public static void wardenGuardsAppearOnlyAfterWindUp(GameTestHelper helper) {
        prepareArena(helper, 1, 1, 7, 7, 4);
        var warden = spawn(helper, EntityTypesInit.PRISON_WARDEN.get(), new BlockPos(4, 2, 4));
        warden.setNoAi(true);
        java.util.function.Supplier<java.util.List<NullVoidPrisonerEntity>> prisoners =
                () -> helper.getLevel()
                    .getEntitiesOfClass(NullVoidPrisonerEntity.class,
                            warden.getBoundingBox().inflate(40.0));
        helper.runAtTickTime(1, () -> {
            var known = prisoners.get()
                .stream()
                .map(net.minecraft.world.entity.Entity::getUUID)
                .collect(java.util.stream.Collectors.toSet());
            if (!warden.startSummon(helper.getLevel())) {
                // other tests' prisoners may already fill the warden's cap of four
                helper.assertTrue(known.size() >= 4,
                        "the warden would not start a summon although there is room");
                finish(helper);
                return;
            }
            helper.assertTrue(warden.getAttackKind() == PrisonWardenEntity.AttackKind.SUMMON,
                    "the summon is not the current attack");
            helper.runAfterDelay(1,
                    () -> helper.assertTrue(
                            prisoners.get().stream().allMatch(p -> known.contains(p.getUUID())),
                            "guards appeared on the first tick, with no wind-up"));
            int windUp = PrisonWardenEntity.AttackKind.SUMMON.windUpTicks;
            helper.runAfterDelay(windUp - 3,
                    () -> helper.assertTrue(
                            prisoners.get().stream().allMatch(p -> known.contains(p.getUUID())),
                            "guards appeared before the wind-up finished"));
            helper.runAfterDelay(windUp + 3, () -> {
                var fresh =
                        prisoners.get().stream().filter(p -> !known.contains(p.getUUID())).toList();
                helper.assertTrue(!fresh.isEmpty(), "no guards appeared after the wind-up");
                fresh.forEach(net.minecraft.world.entity.Entity::discard);
                finish(helper);
            });
        });
    }

    public static void lepidopterranSpitLeavesOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        LepidopterranEntity bug =
                mobAndDummy(helper, EntityTypesInit.LEPIDOPTERAN.get(), 5, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(bug.startSpit(dummy), "the lepidopterran did not start a spit");
        helper.assertTrue(bug.getAttackKind() == LepidopterranEntity.AttackKind.SPIT,
                "the spit is not the current attack");
        helper.assertFalse(bug.startSpit(dummy),
                "the lepidopterran started a second spit mid-attack");
        // the spit leaves after the wind-up and then needs a few ticks to cross the arena
        assertHurtOnlyAfterWindUp(helper, dummy, LepidopterranEntity.AttackKind.SPIT.windUpTicks, 8,
                "the spit");
    }

    public static void guardianBeamPullsOnlyAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        NullGuardianEntity guardian =
                mobAndDummy(helper, EntityTypesInit.NULL_GUARDIAN.get(), 6, dummyBox);
        var dummy = dummyBox[0];
        helper.assertTrue(guardian.startBeam(dummy), "the guardian did not start its beam");
        helper.assertTrue(guardian.getAttackKind() == NullGuardianEntity.AttackKind.BEAM,
                "the beam is not the current attack");
        helper.assertFalse(guardian.startBeam(dummy),
                "the guardian started a second beam mid-attack");
        // a noAI golem does not travel, so the pull shows up as motion toward the guardian (-Z)
        helper.runAfterDelay(1, () -> helper.assertTrue(dummy.getDeltaMovement().z == 0.0,
                "the beam pulled the target on the first tick, with no wind-up"));
        int windUp = NullGuardianEntity.AttackKind.BEAM.windUpTicks;
        helper.runAfterDelay(windUp - 3, () -> helper.assertTrue(dummy.getDeltaMovement().z == 0.0,
                "the beam pulled the target before the wind-up finished"));
        helper.runAfterDelay(windUp + 8, () -> {
            helper.assertTrue(dummy.getDeltaMovement().z < -0.05,
                    "the beam never pulled the target after the wind-up");
            finish(helper);
        });
    }

    public static void vilgaxMeleeCancelsWhenTargetLeavesReach(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        VilgaxEntity vilgax = vilgaxAndDummy(helper, dummyBox)[0];
        var dummy = dummyBox[0];
        float full = dummy.getHealth();
        helper.assertTrue(vilgax.startMelee(dummy),
                "Vilgax did not start a swing at a close target");
        // the dummy is moved 12 blocks along +X, so that spot needs ground and air as well
        prepareArena(helper, 12, 2, 14, 4, 4);
        helper.runAfterDelay(3,
                () -> dummy.setPos(dummy.getX() + 12.0, dummy.getY(), dummy.getZ()));
        helper.runAfterDelay(VilgaxEntity.AttackKind.MELEE.windUpTicks + 6, () -> {
            helper.assertTrue(untouchedByAttacker(dummy, full),
                    "the swing hurt a target that had left reach");
            helper.assertTrue(vilgax.isAttacking(),
                    "a missed swing should still play out its recovery");
            finish(helper);
        });
    }

    public static void vilgaxSlamLandsAfterWindUp(GameTestHelper helper) {
        var dummyBox = new net.minecraft.world.entity.animal.IronGolem[1];
        VilgaxEntity vilgax = vilgaxAndDummy(helper, dummyBox)[0];
        var dummy = dummyBox[0];
        float full = dummy.getHealth();
        helper.assertTrue(vilgax.startAttack(VilgaxEntity.AttackKind.SLAM),
                "Vilgax did not start the ground slam");
        int windUp = VilgaxEntity.AttackKind.SLAM.windUpTicks;
        helper.runAfterDelay(windUp - 3, () -> helper.assertTrue(untouchedByAttacker(dummy, full),
                "the slam hurt the target before the wind-up finished"));
        helper.runAfterDelay(windUp + 4, () -> {
            helper.assertTrue(dummy.getHealth() < full, "the slam never landed after the wind-up");
            finish(helper);
        });
    }

    public static void kraabLootDropsClaw(GameTestHelper helper) {
        var kraab = helper.spawn(EntityTypesInit.CRAB_ENTITY.get(), new BlockPos(1, 2, 1));
        LootTable table = entityLootTable(helper, "entities/crab");
        helper.assertTrue(table != null, "Kraab loot table is missing");
        if (table == null) {
            return;
        }
        var drops = entityLoot(helper, kraab, table);
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(ItemInit.KRAAB_CLAW.get())),
                "Kraab loot table did not drop a claw");
        int clawCount = drops.stream()
            .filter(stack -> stack.is(ItemInit.KRAAB_CLAW.get()))
            .mapToInt(ItemStack::getCount)
            .sum();
        helper.assertTrue(clawCount >= 1 && clawCount <= 2,
                "Kraab must always drop one or two claws");
        helper.succeed();
    }

    public static void vilgaxLootDropsCore(GameTestHelper helper) {
        var vilgax = helper.spawn(EntityTypesInit.VILGAX_ENTITY.get(), new BlockPos(1, 2, 1));
        LootTable table = entityLootTable(helper, "entities/vilgax");
        helper.assertTrue(table != null, "Vilgax loot table is missing");
        if (table == null) {
            return;
        }
        var drops = entityLoot(helper, vilgax, table);
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(ItemInit.VILGAX_CORE.get())),
                "Vilgax loot table is missing the Vilgax Core");
        helper.assertTrue(drops.stream()
            .filter(stack -> stack.is(ItemInit.VILGAX_CORE.get()))
            .mapToInt(ItemStack::getCount)
            .sum() == 1, "Vilgax must always drop exactly one core");
        helper.succeed();
    }

    public static void vilgaxBeaconRecipeLoads(GameTestHelper helper) {
        var recipe = helper.getLevel()
            .getRecipeManager()
            .byKey(BenTenMod.getModIdAndName("vilgax_beacon"));
        helper.assertTrue(recipe.isPresent(), "Vilgax beacon recipe is missing");
        if (recipe.isEmpty()) {
            return;
        }
        helper.assertTrue(recipe.orElseThrow()
            .getResultItem(helper.getLevel().registryAccess())
            .is(ItemInit.VILGAX_BEACON.get()), "Vilgax beacon recipe has the wrong result");
        helper.succeed();
    }

    public static void nullVoidDimensionExists(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(NullVoidWorldgen.DIMENSION);
        helper.assertTrue(level != null, "Null Void dimension did not load on the server");
        helper.succeed();
    }

    public static void riftKeyRecipeResolves(GameTestHelper helper) {
        var menu = new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return false;
            }
        };
        var grid = new OmnitrixCrafterContainer(menu, 3, 3);
        grid.setItem(0, new ItemStack(ItemInit.VILGAX_CORE.get()));
        grid.setItem(1, new ItemStack(ItemInit.ECTONURITE_SHARD.get()));
        grid.setItem(3, new ItemStack(ItemInit.NULL_CRYSTAL.get()));
        grid.setItem(4, new ItemStack(ItemInit.INFINITUM.get()));
        var recipe = helper.getLevel()
            .getRecipeManager()
            .getRecipeFor(RecipeTypeInit.OMNITRIX_CRAFTER_TYPE.get(), grid, helper.getLevel());
        helper.assertTrue(recipe.isPresent(),
                "the Omnitrix Crafter does not resolve the Rift Key recipe");
        helper.assertTrue(recipe.orElseThrow()
            .getResultItem(helper.getLevel().registryAccess())
            .is(ItemInit.RIFT_KEY.get()), "the Rift Key recipe has the wrong result");
        ItemStack masterControl = new ItemStack(ItemInit.MASTER_CONTROL.get());
        helper.assertTrue(
                recipe.orElseThrow()
                    .getIngredients()
                    .stream()
                    .noneMatch(ingredient -> ingredient.test(masterControl)),
                "the Rift Key recipe must not use Master Control");
        helper.succeed();
    }

    public static void zsSkayrLootDropsMasterControlAndShard(GameTestHelper helper) {
        var skayr = helper.spawn(EntityTypesInit.ZS_SKAYR_ENTITY.get(), new BlockPos(1, 2, 1));
        LootTable table = entityLootTable(helper, "entities/zs_skayr");
        helper.assertTrue(table != null, "Missing entity loot table: entities/zs_skayr");
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.THIS_ENTITY, skayr)
            .withParameter(LootContextParams.ORIGIN, skayr.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, skayr.damageSources().generic())
            .create(LootContextParamSets.ENTITY);
        for (long seed = 0; seed < 200; seed++) {
            var drops = table.getRandomItems(params, seed);
            for (Item item : java.util.List.of(ItemInit.MASTER_CONTROL.get(),
                    ItemInit.ECTONURITE_SHARD.get())) {
                int count = drops.stream()
                    .filter(stack -> stack.is(item))
                    .mapToInt(ItemStack::getCount)
                    .sum();
                helper.assertTrue(count == 1,
                        "Zs'Skayr dropped " + count + " of " + item + " (seed " + seed + ")");
            }
            helper.assertTrue(drops.size() == 2,
                    "Zs'Skayr dropped " + drops + " (seed " + seed + ")");
        }
        skayr.discard();
        helper.succeed();
    }

    public static void riftSavedDataSurvivesSaveAndLoad(GameTestHelper helper) {
        UUID playerId = UUID.randomUUID();
        var point = new OmnitrixSavedData.ReturnPoint(new ResourceLocation("the_nether"), 1.5, 70.0,
                -3.5, 90.0F, 10.0F);
        RiftSavedData data = new RiftSavedData();
        data.setFightId(4);
        data.setState(RiftSavedData.State.WON);
        data.setReturnPoint(playerId, point);
        data.setUnpaidLoot(2);
        data.setKeyCarrier(playerId, true);
        data.setArena(new ResourceLocation("the_nether"));
        data.setWonAt(1234L);
        data.setPutOff(true);
        helper.assertTrue(data.isDirty(), "changing the rift data did not mark it dirty");

        RiftSavedData loaded = RiftSavedData.load(data.save(new CompoundTag()));
        helper.assertTrue(loaded.fightId() == 4, "the fight id was lost");
        helper.assertTrue(loaded.state() == RiftSavedData.State.WON, "the state was lost");
        helper.assertTrue(point.equals(loaded.returnPoint(playerId)), "the return point was lost");
        helper.assertTrue(loaded.unpaidLoot() == 2, "the unpaid loot was lost");
        helper.assertTrue(loaded.isKeyCarrier(playerId), "the key carrier was lost");
        helper.assertTrue(loaded.arena().equals(new ResourceLocation("the_nether")),
                "the arena's dimension was lost");
        helper.assertTrue(loaded.wonAt() == 1234L, "the time of the win was lost");
        helper.assertTrue(loaded.putOff(), "the put-off fight was lost");

        CompoundTag malformed = new CompoundTag();
        malformed.putString("fight_id", "three");
        malformed.putString("state", "LOST");
        malformed.putString("unpaid_loot", "some");
        ListTag returns = new ListTag();
        returns.add(new CompoundTag());
        CompoundTag noPosition = new CompoundTag();
        noPosition.putUUID("player", playerId);
        noPosition.putString("dimension", "minecraft:overworld");
        returns.add(noPosition);
        CompoundTag badDimension = point.save();
        badDimension.putUUID("player", playerId);
        badDimension.putString("dimension", "Not A Dimension");
        returns.add(badDimension);
        malformed.put("returns", returns);
        CompoundTag wrongType = new CompoundTag();
        wrongType.putString("returns", "none");

        for (CompoundTag tag : java.util.List.of(new CompoundTag(), malformed, wrongType)) {
            RiftSavedData empty = RiftSavedData.load(tag);
            helper.assertTrue(
                    empty.fightId() == 0 && empty.state() == RiftSavedData.State.IDLE
                            && empty.returnPoint(playerId) == null && empty.unpaidLoot() == 0
                            && empty.arena().equals(RiftWorldgen.DIMENSION.location()),
                    "loading " + tag + " did not give an idle fight");
        }
        helper.succeed();
    }

    public static void riftArenaBuildsAndRestores(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // far to one side and high up, so the platform neither overlaps nor shades another test
        BlockPos centre = helper.absolutePos(BlockPos.ZERO).offset(-600, 0, -600).atY(240);
        BoundingBox volume = RiftArena.volume(centre);
        ItemEntity dropped = null;
        try {
            // generating this world's chunks costs far more than the arena, so time it apart
            long start = System.nanoTime();
            for (int x = volume.minX(); x <= volume.maxX() + 15; x += 16) {
                for (int z = volume.minZ(); z <= volume.maxZ() + 15; z += 16) {
                    level.getChunk(new BlockPos(Math.min(x, volume.maxX()), centre.getY(),
                            Math.min(z, volume.maxZ())));
                }
            }
            long chunks = System.nanoTime() - start;
            start = System.nanoTime();
            int built = RiftArena.build(level, centre);
            long firstBuild = System.nanoTime() - start;
            start = System.nanoTime();
            int rebuilt = RiftArena.build(level, centre);
            long unchangedRebuild = System.nanoTime() - start;
            BenTenMod.LOGGER.info(
                    "Rift arena: chunks {} ms, first build {} ms ({} blocks), unchanged rebuild {} ms",
                    chunks / 1_000_000, firstBuild / 1_000_000, built,
                    unchangedRebuild / 1_000_000);
            helper.assertTrue(built > 0, "building the arena set no blocks");
            helper.assertTrue(rebuilt == 0, "an unchanged arena had " + rebuilt + " blocks reset");

            int clear = RiftArena.CLEAR_RADIUS;
            for (int x = -clear; x <= clear; x++) {
                for (int z = -clear; z <= clear; z++) {
                    if (x * x + z * z > clear * clear + clear) {
                        continue;
                    }
                    assertStandable(helper, centre.offset(x, 0, z), "the centre");
                    assertOpenAbove(helper, centre.offset(x, 0, z), volume, "the centre");
                }
            }
            var shrines = RiftArena.shrineSpots(centre);
            helper.assertTrue(shrines.size() == 4, "there are not four shrine spots");
            for (BlockPos shrine : shrines) {
                helper.assertTrue(shrine.distSqr(centre) == 26 * 26,
                        "a shrine spot is not at radius 26: " + shrine);
                assertStandable(helper, shrine, "a shrine spot");
                assertOpenAbove(helper, shrine, volume, "a shrine spot");
            }
            assertStandable(helper, RiftArena.arrival(centre), "the arrival spot");
            for (BlockPos shelter : RiftArena.shelterSpots(centre)) {
                assertStandable(helper, shelter, "a tower");
                helper.assertTrue(
                        java.util.stream.IntStream.rangeClosed(2, 12)
                            .anyMatch(up -> !level.getBlockState(shelter.above(up)).isAir()),
                        "a tower gives no cover at " + shelter);
            }

            dropped = new ItemEntity(level, centre.getX() + 2.5, centre.getY(), centre.getZ() + 2.5,
                    new ItemStack(Items.DIAMOND));
            level.addFreshEntity(dropped);
            java.util.Map<BlockPos, BlockState> changes =
                    java.util.Map.of(centre.offset(0, -1, -26), Blocks.AIR.defaultBlockState(),
                            centre.offset(20, 0, 20), Blocks.AIR.defaultBlockState(), centre,
                            Blocks.STONE.defaultBlockState(), centre.offset(0, 12, 0),
                            Blocks.OBSIDIAN.defaultBlockState(), RiftArena.arrival(centre).below(),
                            Blocks.WATER.defaultBlockState());
            java.util.Map<BlockPos, BlockState> before = new java.util.HashMap<>();
            changes.forEach((pos, state) -> {
                before.put(pos, level.getBlockState(pos));
                level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            });
            int restored = RiftArena.build(level, centre);
            helper.assertTrue(restored == changes.size(),
                    "rebuilding reset " + restored + " blocks, expected " + changes.size());
            before.forEach((pos, state) -> helper.assertTrue(level.getBlockState(pos) == state,
                    "rebuilding did not restore " + pos));
            helper.assertFalse(dropped.isRemoved(), "rebuilding removed a dropped item");
        } finally {
            if (dropped != null) {
                dropped.discard();
            }
            clearArena(level, centre);
        }
        helper.succeed();
    }

    private static void clearArena(ServerLevel level, BlockPos centre) {
        BoundingBox volume = RiftArena.volume(centre);
        for (BlockPos pos : BlockPos.betweenClosed(volume.minX(), volume.minY(), volume.minZ(),
                volume.maxX(), volume.maxY(), volume.maxZ())) {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private static void assertStandable(GameTestHelper helper, BlockPos feet, String what) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(
                level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP),
                what + " has no floor at " + feet);
        helper.assertTrue(
                level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir(),
                what + " is blocked at " + feet);
    }

    private static void assertOpenAbove(GameTestHelper helper, BlockPos feet, BoundingBox volume,
            String what) {
        for (int y = feet.getY(); y <= volume.maxY(); y++) {
            helper.assertTrue(helper.getLevel().getBlockState(feet.atY(y)).isAir(),
                    what + " has a block above it at " + feet.atY(y));
        }
    }

    public static void diagonRiftDataLoaded(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        ResourceLocation id = BenTenMod.getModIdAndName("diagon_rift");
        var type = registries.registryOrThrow(Registries.DIMENSION_TYPE).get(id);
        helper.assertTrue(type != null, "Diagon rift dimension type is missing");
        helper.assertTrue(
                type.fixedTime().orElse(-1) == 6000 && !type.hasSkyLight() && !type.hasCeiling()
                        && !type.bedWorks() && !type.respawnAnchorWorks() && !type.natural(),
                "Diagon rift dimension type has the wrong settings");
        var biome = registries.registryOrThrow(Registries.BIOME).get(id);
        helper.assertTrue(biome != null, "Diagon rift biome is missing");
        for (var category : net.minecraft.world.entity.MobCategory.values()) {
            helper.assertTrue(biome.getMobSettings().getMobs(category).isEmpty(),
                    "something spawns in the Diagon rift: " + category);
        }
        helper.succeed();
    }

    public static void diagonRiftDimensionExists(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(RiftWorldgen.DIMENSION);
        helper.assertTrue(level != null, "Diagon rift dimension did not load on the server");
        helper.assertTrue(level.getChunkSource().getGenerator() instanceof FlatLevelSource,
                "Diagon rift is not a flat world");
        helper.succeed();
    }

    /**
     * Vanilla's GameTest server (used by Fabric) bakes its world from an empty level-stem registry,
     * so datapack dimensions never load there. This checks the parts it does load: the dimension
     * type, biome and noise settings.
     */
    public static void nullVoidWorldgenDataLoaded(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        ResourceLocation id = BenTenMod.getModIdAndName("null_void");
        helper.assertTrue(registries.registryOrThrow(Registries.DIMENSION_TYPE).containsKey(id),
                "Null Void dimension type is missing");
        helper.assertTrue(registries.registryOrThrow(Registries.BIOME).containsKey(id),
                "Null Void biome is missing");
        helper.assertTrue(registries.registryOrThrow(Registries.NOISE_SETTINGS).containsKey(id),
                "Null Void noise settings are missing");
        helper.succeed();
    }

    public static void nullVoidProjectorRoundTrips(GameTestHelper helper, ServerPlayer player) {
        ServerLevel source = player.serverLevel();
        BlockPos feet = helper.absolutePos(new BlockPos(1, 2, 1));
        source.setBlockAndUpdate(feet.below(),
                net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        source.setBlockAndUpdate(feet,
                net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        source.setBlockAndUpdate(feet.above(),
                net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0.0F, 0.0F);
        source.addNewPlayer(player);
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        ItemStack projector = new ItemStack(ItemInit.NULL_VOID_PROJECTOR.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, projector);

        InteractionResult entered = ItemInit.NULL_VOID_PROJECTOR.get()
            .use(player.level(), player, InteractionHand.MAIN_HAND)
            .getResult();
        helper.assertTrue(entered.consumesAction(), "projector did not open a portal");
        NullVoidPortalEntity entryPortal = source
            .getEntitiesOfClass(NullVoidPortalEntity.class, player.getBoundingBox().inflate(8.0))
            .stream()
            .filter(portal -> portal.ownerId().filter(player.getUUID()::equals).isPresent())
            .findFirst()
            .orElse(null);
        helper.assertTrue(entryPortal != null, "projector did not spawn its portal entity");
        if (entryPortal == null) {
            return;
        }
        helper.assertTrue(projector.getDamageValue() == 1,
                "opening the portal did not cost one durability");
        entryPortal.setPos(player.getX(), player.getY(), player.getZ());
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(player.serverLevel().dimension().equals(NullVoidWorldgen.DIMENSION),
                    "portal did not carry the player into the Null Void");
            OmnitrixSavedData.ReturnPoint point =
                    OmnitrixSavedData.get(player.serverLevel()).returnPoint(player.getUUID());
            helper.assertTrue(
                    point != null && point.dimension().equals(source.dimension().location()),
                    "projector did not save the return dimension");

            player.getCooldowns().removeCooldown(ItemInit.NULL_VOID_PROJECTOR.get());
            InteractionResult returned = ItemInit.NULL_VOID_PROJECTOR.get()
                .use(player.level(), player, InteractionHand.MAIN_HAND)
                .getResult();
            helper.assertTrue(returned.consumesAction(),
                    "projector did not open the return portal");
            helper.assertTrue(NullVoidProjectorItem.transferPlayer(player),
                    "the return portal could not carry the player home");
            helper.assertTrue(player.serverLevel() == source,
                    "projector returned to the wrong level");
            helper.assertTrue(
                    Math.abs(player.getX() - x) < 0.01 && Math.abs(player.getY() - y) < 0.01
                            && Math.abs(player.getZ() - z) < 0.01,
                    "projector ignored the saved return point: expected " + x + " " + y + " " + z
                            + ", got " + player.position());
            helper.assertTrue(
                    Math.abs(player.getYRot() - yaw) < 0.01
                            && Math.abs(player.getXRot() - pitch) < 0.01,
                    "projector did not restore the saved rotation");
            helper.assertTrue(projector.getDamageValue() == 2,
                    "opening the return portal did not cost one durability");
            // left in the level he would despawn other tests' far-off mobs
            source.removePlayerImmediately(player,
                    net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            helper.succeed();
        });
    }

    public static void zsSkayrAttributesAndLoot(GameTestHelper helper) {
        ZsSkayrEntity zsSkayr =
                helper.spawn(EntityTypesInit.ZS_SKAYR_ENTITY.get(), new BlockPos(1, 2, 1));
        helper.assertTrue(zsSkayr.getMaxHealth() == 500.0F, "Zs'Skayr should have 500 health");
        LootTable table = entityLootTable(helper, "entities/zs_skayr");
        helper.assertTrue(table != null, "Zs'Skayr loot table is missing");
        if (table == null) {
            return;
        }
        List<ItemStack> drops = entityLoot(helper, zsSkayr, table);
        int masterControls = drops.stream()
            .filter(stack -> stack.is(ItemInit.MASTER_CONTROL.get()))
            .mapToInt(ItemStack::getCount)
            .sum();
        helper.assertTrue(masterControls == 1,
                "Zs'Skayr must always drop exactly one Master Control");
        helper.succeed();
    }

    public static void masterControlUnlocksAliensAndDisablesTimeout(GameTestHelper helper,
            ServerPlayer player) {
        equipWithWatch(player);
        ItemStack masterControl = new ItemStack(ItemInit.MASTER_CONTROL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, masterControl);
        InteractionResult result = ItemInit.MASTER_CONTROL.get()
            .use(player.level(), player, InteractionHand.MAIN_HAND)
            .getResult();
        helper.assertTrue(result.consumesAction(), "Master Control activation was refused");
        helper.assertTrue(masterControl.isEmpty(), "Master Control was not consumed");

        OmnitrixSnapshot state = OmnitrixService.snapshot(player);
        helper.assertTrue(state.timeoutDisabled(), "Master Control did not disable the timeout");
        helper.assertTrue(state.unlockedAlienIds().containsAll(Aliens.DATA.all().keySet()),
                "Master Control did not unlock every alien");
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "Master Control did not allow transformation");
        helper.assertTrue(OmnitrixService.snapshot(player).expiresAt() == Long.MAX_VALUE,
                "Master Control transformation still has a timeout");
        helper.assertFalse(OmnitrixService.tick(player, Long.MAX_VALUE),
                "Master Control transformation expired");

        OmnitrixSavedData saved = OmnitrixSavedData.get(player.serverLevel());
        OmnitrixSavedData loaded = OmnitrixSavedData.load(saved.save(new CompoundTag()));
        helper.assertTrue(loaded.getOrCreate(player).timeoutDisabled(),
                "Master Control timeout flag did not persist");
        helper.succeed();
    }

    public static void masterControlRequiresWatch(GameTestHelper helper, ServerPlayer player) {
        ItemStack masterControl = new ItemStack(ItemInit.MASTER_CONTROL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, masterControl);
        InteractionResult result = ItemInit.MASTER_CONTROL.get()
            .use(player.level(), player, InteractionHand.MAIN_HAND)
            .getResult();
        helper.assertFalse(result.consumesAction(), "Master Control activated without an Omnitrix");
        helper.assertTrue(masterControl.getCount() == 1,
                "Master Control was consumed without a watch");
        helper.assertFalse(OmnitrixService.snapshot(player).timeoutDisabled(),
                "timeout was disabled without an equipped Omnitrix");
        helper.succeed();
    }

    public static void nullCrystalOreDropsCrystal(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, BlockInit.NULL_CRYSTAL_ORE.get());
        BlockPos absolute = helper.absolutePos(pos);
        ItemStack ironPickaxe = new ItemStack(Items.IRON_PICKAXE);
        List<ItemStack> drops = Block.getDrops(BlockInit.NULL_CRYSTAL_ORE.get().defaultBlockState(),
                helper.getLevel(), absolute, null, null, ironPickaxe);
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(ItemInit.NULL_CRYSTAL.get())),
                "Null Crystal Ore did not drop a Null Crystal");

        BlockPos taydenitePos = new BlockPos(2, 2, 1);
        helper.setBlock(taydenitePos, BlockInit.TAYDENITE_ORE.get());
        BlockPos taydeniteAbsolute = helper.absolutePos(taydenitePos);
        ItemStack fortunePickaxe = new ItemStack(Items.IRON_PICKAXE);
        fortunePickaxe.enchant(Enchantments.BLOCK_FORTUNE, 3);
        List<ItemStack> taydeniteDrops =
                Block.getDrops(BlockInit.TAYDENITE_ORE.get().defaultBlockState(), helper.getLevel(),
                        taydeniteAbsolute, null, null, fortunePickaxe);
        helper.assertTrue(
                taydeniteDrops.stream().anyMatch(stack -> stack.is(ItemInit.TAYDENITE.get())),
                "Taydenite Ore did not drop Taydenite with Fortune");

        ItemStack silkPickaxe = new ItemStack(Items.IRON_PICKAXE);
        silkPickaxe.enchant(Enchantments.SILK_TOUCH, 1);
        List<ItemStack> silkDrops =
                Block.getDrops(BlockInit.TAYDENITE_ORE.get().defaultBlockState(), helper.getLevel(),
                        taydeniteAbsolute, null, null, silkPickaxe);
        helper.assertTrue(
                silkDrops.stream()
                    .anyMatch(stack -> stack.is(BlockInit.TAYDENITE_ORE.get().asItem())),
                "Silk Touch did not drop Taydenite Ore itself");
        helper.succeed();
    }

    public static void nullVoidProjectorRecipeLoads(GameTestHelper helper) {
        var recipe = helper.getLevel()
            .getRecipeManager()
            .byKey(BenTenMod.getModIdAndName("null_void_projector"));
        helper.assertTrue(recipe.isPresent(), "Null Void Projector recipe is missing");
        if (recipe.isEmpty()) {
            return;
        }
        helper.assertTrue(
                recipe.orElseThrow()
                    .getResultItem(helper.getLevel().registryAccess())
                    .is(ItemInit.NULL_VOID_PROJECTOR.get()),
                "Null Void Projector recipe has the wrong result");
        helper.succeed();
    }

    public static void powerKeyRepeatsAfterRespawn(GameTestHelper helper) {
        var repeat = new io.github.realyusufismail.bentenmod.omnitrix.PowerKeyRepeat();
        helper.assertTrue(repeat.tryFire(5000), "the first power request was blocked");
        helper.assertFalse(repeat.tryFire(5001),
                "power requests repeated faster than every 2 ticks");
        helper.assertTrue(repeat.tryFire(5002), "a held power key stopped repeating");
        helper.assertTrue(repeat.tryFire(10), "the power key stayed blocked after the clock reset");
        var states = new PlayerAnimationStateCache();
        var state = states.bind(java.util.UUID.randomUUID(),
                new ResourceLocation(BenTenMod.MOD_ID, "heatblast"), 9000L, 5000L);
        helper.assertTrue(state.isTransforming(5019) && !state.isTransforming(5020),
                "the transform animation window is not 20 ticks of game time");
        helper.succeed();
    }

    public static void cutInAsksForTheAlienOnce(GameTestHelper helper) {
        int[] requests = {0};
        var cutIn = new TransformCutIn();
        helper.assertTrue(cutIn.begin(() -> requests[0]++), "the cut-in did not start");
        helper.assertFalse(cutIn.begin(() -> requests[0]++), "a second cut-in started on top");
        for (int i = 0; i < 10; i++) {
            cutIn.tick(false, false);
        }
        helper.assertTrue(cutIn.age() == 0, "the cut-in ran behind the dial screen");
        for (int i = 1; i < TransformCutIn.SLAM_TICK; i++) {
            cutIn.tick(true, false);
        }
        helper.assertTrue(requests[0] == 0, "the alien was requested before the slam");
        cutIn.tick(true, false);
        helper.assertTrue(requests[0] == 1, "the slam did not request the alien");
        for (int i = 0; i < 20; i++) {
            cutIn.tick(true, false);
        }
        helper.assertTrue(requests[0] == 1, "the alien was requested more than once");
        helper.assertFalse(cutIn.isActive(), "a refused transformation left the arms up");

        cutIn.begin(() -> requests[0]++);
        cutIn.tick(true, false);
        cutIn.tick(true, true);
        helper.assertTrue(requests[0] == 2 && !cutIn.isActive(),
                "skipping did not request the alien at once");
        cutIn.begin(() -> requests[0]++);
        cutIn.stop();
        cutIn.tick(true, false);
        helper.assertTrue(requests[0] == 2, "a cancelled cut-in still requested the alien");
        helper.succeed();
    }

    public static void xlr8RunsOnWater(GameTestHelper helper, ServerPlayer player) {
        BlockPos water = helper.absolutePos(new BlockPos(2, 2, 2));
        helper.getLevel().setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(water.above(), Blocks.AIR.defaultBlockState());
        double surface = water.getY()
                + helper.getLevel().getFluidState(water).getHeight(helper.getLevel(), water);
        player.setSprinting(true);
        player.moveTo(water.getX() + 0.5, surface - 0.15, water.getZ() + 0.5);
        player.setDeltaMovement(0.3, -0.08, 0.0);
        helper.assertTrue(
                io.github.realyusufismail.bentenmod.omnitrix.WaterRunning.keepOnSurface(player),
                "a fast sprint did not hold the player on the water");
        helper.assertTrue(
                Math.abs(player.getY() - surface) < 1.0e-6 && player.onGround()
                        && player.getDeltaMovement().y >= 0.0,
                "the player was not standing on the water surface");

        player.moveTo(water.getX() + 0.5, surface - 0.15, water.getZ() + 0.5);
        player.setDeltaMovement(0.05, -0.08, 0.0);
        helper.assertFalse(
                io.github.realyusufismail.bentenmod.omnitrix.WaterRunning.keepOnSurface(player),
                "a slow player stayed on the water");
        player.setDeltaMovement(0.3, -0.08, 0.0);
        player.setSprinting(false);
        helper.assertFalse(
                io.github.realyusufismail.bentenmod.omnitrix.WaterRunning.keepOnSurface(player),
                "a walking player stayed on the water");
        helper.succeed();
    }

    public static void starterGliderFallsBackToChest(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = helper.absolutePos(new BlockPos(2, 2, 2));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.getLevel()
                    .setBlockAndUpdate(feet.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
            }
        }
        clearSpace(helper.getLevel(), feet.offset(-1, 0, -1), feet.offset(1, 0, 1));
        player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
        player.getInventory().clearContent();
        NullVoidProjectorItem.giveStarterGlider(player);
        helper.assertTrue(
                player.getInventory().contains(new ItemStack(ItemInit.NULL_VOID_GLIDER.get())),
                "the starter glider did not go into an empty inventory");

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            player.getInventory().setItem(slot, new ItemStack(Blocks.DIRT, 64));
        }
        NullVoidProjectorItem.giveStarterGlider(player);
        boolean inChest = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (helper.getLevel()
                .getBlockEntity(feet.relative(
                        side)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest
                    && chest.getItem(0).is(ItemInit.NULL_VOID_GLIDER.get())) {
                inChest = true;
            }
        }
        helper.assertTrue(inChest, "a full inventory did not get the glider in a chest");
        helper.succeed();
    }

    public static void nullVoidHasIslandsWherePlayersArrive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(NullVoidWorldgen.DIMENSION);
        helper.assertTrue(level != null, "the Null Void dimension is not loaded");
        if (level == null) {
            return;
        }
        // 150-1000 blocks from 0,0 was an empty ring when the Null Void reused the End's islands.
        int[][] arrivals =
                {{0, 0}, {240, 90}, {-410, 330}, {650, -520}, {-880, -140}, {3100, 2700}};
        for (int[] arrival : arrivals) {
            helper.assertTrue(
                    NullVoidProjectorItem.findSafeLanding(level,
                            new BlockPos(arrival[0], 0, arrival[1])) != null,
                    "no island to land on near " + arrival[0] + ", " + arrival[1]);
        }
        helper.succeed();
    }

    /**
     * Enters the Null Void through the real projector path from the overworld, then checks that the
     * player is on solid ground and that a mob placed at the same spot stays on it.
     */
    public static void nullVoidLandingIsSolid(GameTestHelper helper, ServerPlayer player) {
        ServerLevel source = player.serverLevel();
        ServerLevel target = source.getServer().getLevel(NullVoidWorldgen.DIMENSION);
        helper.assertTrue(target != null, "the Null Void dimension is not loaded");
        if (target == null) {
            return;
        }
        player.moveTo(1.5, 93.0, 6.5, 0.0F, 0.0F);
        source.addNewPlayer(player);
        helper.assertTrue(NullVoidProjectorItem.transferPlayer(player),
                "the projector could not carry the player into the Null Void");
        helper.assertTrue(player.serverLevel() == target, "the player did not arrive");
        BlockPos at = player.blockPosition();
        BlockPos ground = at.below();
        helper.assertTrue(target.getBlockState(ground).isFaceSturdy(target, ground, Direction.UP),
                "nothing solid under the arriving player at " + at);
        helper.assertTrue(
                target.getBlockState(at).isAir() && target.getBlockState(at.above()).isAir(),
                "the arriving player is inside blocks at " + at);
        helper.assertTrue(NullVoidProjectorItem.hasFooting(target, at, 1),
                "the arriving player stands on a single block at " + at);
        Zombie zombie = EntityType.ZOMBIE.create(target);
        zombie.setPos(player.getX() + 1.0, player.getY(), player.getZ());
        target.addFreshEntity(zombie);
        double startY = zombie.getY();
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(zombie.getY() > startY - 2.0,
                    "a mob placed at the landing fell from " + startY + " to " + zombie.getY());
            zombie.discard();
            helper.succeed();
        });
    }

    /**
     * The Null Void's natural monsters have no registered spawn placement, so vanilla let them
     * spawn in any air at a random height under the islands (#138). They must need ground.
     */
    public static void nullVoidMobsNeedGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Sealed cells keep daylight out, since vanilla monsters also refuse bright spots.
        BlockPos onFloor = helper.absolutePos(new BlockPos(1, 25, 1));
        BlockPos midAir = helper.absolutePos(new BlockPos(1, 50, 1));
        sealedCell(level, onFloor, 1);
        sealedCell(level, midAir, NullVoidSpawns.FLYER_HEIGHT + 4);
        helper.runAfterDelay(10, () -> {
            for (EntityType<? extends net.minecraft.world.entity.Mob> type : java.util.List.of(
                    EntityTypesInit.NULL_VOID_PRISONER.get(), EntityTypesInit.NULL_GUARDIAN.get(),
                    EntityTypesInit.LEPIDOPTERAN.get())) {
                net.minecraft.world.entity.Mob mob = type.create(level);
                helper.assertTrue(mob != null, "could not create " + type);
                if (mob == null) {
                    return;
                }
                mob.moveTo(onFloor.getX() + 0.5, onFloor.getY(), onFloor.getZ() + 0.5);
                helper.assertTrue(
                        mob.checkSpawnRules(level, net.minecraft.world.entity.MobSpawnType.NATURAL),
                        type + " cannot spawn on solid ground");
                mob.moveTo(midAir.getX() + 0.5, midAir.getY(), midAir.getZ() + 0.5);
                helper.assertFalse(
                        mob.checkSpawnRules(level, net.minecraft.world.entity.MobSpawnType.NATURAL),
                        type + " can spawn in mid-air");
                helper.assertFalse(
                        mob.checkSpawnRules(level,
                                net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION),
                        type + " can generate in mid-air");
                helper.assertTrue(
                        mob.checkSpawnRules(level, net.minecraft.world.entity.MobSpawnType.SPAWNER),
                        type + " cannot be spawned by a spawner in mid-air");
                mob.discard();
            }
            helper.succeed();
        });
    }

    /** A sealed stone box 5 wide with its floor {@code floorDepth} blocks under {@code centre}. */
    private static void sealedCell(ServerLevel level, BlockPos centre, int floorDepth) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = -floorDepth; y <= 3; y++) {
                    boolean shell =
                            Math.abs(x) == 2 || Math.abs(z) == 2 || y == -floorDepth || y == 3;
                    level.setBlockAndUpdate(centre.offset(x, y, z),
                            shell ? Blocks.STONE.defaultBlockState()
                                    : Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    /** A landing needs ground on every side, not just under the player's feet (#138). */
    public static void nullVoidLandingKeepsFromEdges(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = helper.absolutePos(new BlockPos(0, 30, 0));
        // The test world is solid rock up here, so carve out the air around the island first.
        clearSpace(level, corner.offset(-3, -3, -3), corner.offset(9, 3, 9));
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                level.setBlockAndUpdate(corner.offset(x, 0, z), Blocks.STONE.defaultBlockState());
            }
        }
        BlockPos centre = corner.offset(3, 1, 3);
        BlockPos rim = corner.offset(0, 1, 3);
        helper.assertTrue(NullVoidProjectorItem.hasFooting(level, centre, 2),
                "the middle of a 7x7 island is not accepted as a landing");
        helper.assertFalse(NullVoidProjectorItem.hasFooting(level, rim, 2),
                "the rim of an island is accepted as a landing");
        // from the west rim, 0 looks along it, 90 off it and -90 across the island
        float turned = NullVoidProjectorItem.yawOverGround(level, rim, 90.0F);
        helper.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(turned + 90.0F)) < 50.0F,
                "someone facing the drop was turned to " + turned + ", not over the island");
        helper.assertTrue(NullVoidProjectorItem.yawOverGround(level, rim, -90.0F) == -90.0F,
                "someone already facing the longest way over the island was turned");
        helper.succeed();
    }

    /** Falling under the islands throws the player back to the last ground they stood on (#138). */
    public static void nullVoidRescuesFallenPlayers(GameTestHelper helper, ServerPlayer player) {
        ServerLevel source = player.serverLevel();
        ServerLevel target = source.getServer().getLevel(NullVoidWorldgen.DIMENSION);
        helper.assertTrue(target != null, "the Null Void dimension is not loaded");
        if (target == null) {
            return;
        }
        player.moveTo(1.5, 93.0, 6.5, 0.0F, 0.0F);
        source.addNewPlayer(player);
        helper.assertTrue(NullVoidProjectorItem.transferPlayer(player), "could not enter");
        player.setOnGround(true);
        NullVoidRescue.tick(player);
        Vec3 ground = player.position();
        player.moveTo(ground.x + 4.0, NullVoidRescue.RESCUE_Y - 10.0, ground.z);
        player.setOnGround(false);
        player.fallDistance = 12.0F;
        player.setDeltaMovement(0.0, -2.0, 0.0);
        helper.assertTrue(NullVoidRescue.shouldHurt(player), "survival players take damage");
        NullVoidRescue.tick(player);
        helper.assertTrue(player.position().distanceTo(ground) < 0.01,
                "the player was not returned to the last ground: " + player.position());
        helper.assertTrue(player.fallDistance == 0.0F,
                "fall distance was not reset: " + player.fallDistance);
        helper.assertTrue(player.getDeltaMovement().lengthSqr() == 0.0, "motion was not reset");
        BlockPos under = player.blockPosition().below();
        helper.assertTrue(target.getBlockState(under).isFaceSturdy(target, under, Direction.UP),
                "the rescue did not land on solid ground");

        // A player on the last two hearts is rescued without damage.
        player.setHealth(4.0F);
        player.moveTo(ground.x, NullVoidRescue.RESCUE_Y - 10.0, ground.z);
        NullVoidRescue.tick(player);
        helper.assertFalse(NullVoidRescue.shouldHurt(player), "a player on 2 hearts is hurt");
        helper.assertTrue(player.getY() >= NullVoidRescue.RESCUE_Y,
                "low-health player not rescued");
        helper.succeed();
    }

    public static void prisonChestLoot(GameTestHelper helper) {
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
            .create(LootContextParamSets.CHEST);
        LootTable vault = entityLootTable(helper, "chests/prison_vault");
        LootTable cell = entityLootTable(helper, "chests/prison_cell");
        helper.assertTrue(vault != null && cell != null, "Prison chest loot tables are missing");
        if (vault == null || cell == null) {
            return;
        }
        List<ItemStack> vaultDrops = vault.getRandomItems(params);
        helper.assertTrue(vaultDrops.stream().anyMatch(stack -> stack.is(Items.DIAMOND)),
                "Prison vault loot is missing diamonds");
        helper.assertTrue(vaultDrops.stream()
            .filter(stack -> stack.is(ItemInit.TAYDENITE.get()))
            .mapToInt(ItemStack::getCount)
            .sum() >= 4, "Prison vault gives too little taydenite");
        helper.assertTrue(vaultDrops.size() >= 8, "Prison vault loot is too small");
        helper.assertTrue(!cell.getRandomItems(params).isEmpty(), "Prison cell chest is empty");
        helper.succeed();
    }

    public static void nullVoidFortressChestLoot(GameTestHelper helper) {
        LootTable table = entityLootTable(helper, "chests/null_void_fortress");
        helper.assertTrue(table != null, "Null Void fortress chest loot table is missing");
        if (table == null) {
            return;
        }
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
            .create(LootContextParamSets.CHEST);
        List<ItemStack> drops = table.getRandomItems(params);
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(ItemInit.NULL_CRYSTAL.get())),
                "Fortress chest loot is missing Null Crystals");
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(ItemInit.INFINITUM.get())),
                "Fortress chest loot is missing Infinitum");
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(Items.GOLDEN_APPLE)),
                "Fortress chest loot is missing golden apples");
        helper.succeed();
    }

    public static void hunterSpawnSchedulePersistsAndIsOneShot(GameTestHelper helper) {
        UUID playerId = UUID.randomUUID();
        OmnitrixSavedData data = new OmnitrixSavedData();
        helper.assertTrue(data.scheduleHunterSpawn(playerId, 6_000L),
                "first hunter spawn schedule was rejected");
        OmnitrixSavedData reloaded = OmnitrixSavedData.load(data.save(new CompoundTag()));
        helper.assertTrue(reloaded.hunterSpawnAt(playerId) == 6_000L,
                "hunter spawn schedule did not persist");
        helper.assertFalse(reloaded.scheduleHunterSpawn(playerId, 9_000L),
                "player received a duplicate hunter schedule");
        helper.assertTrue(reloaded.completeHunterSpawn(playerId),
                "first hunter spawn completion was rejected");
        OmnitrixSavedData afterSpawn = OmnitrixSavedData.load(reloaded.save(new CompoundTag()));
        helper.assertTrue(afterSpawn.hasSpawnedHunter(playerId),
                "hunter spawned flag did not persist");
        helper.assertFalse(afterSpawn.completeHunterSpawn(playerId),
                "player spawned more than one bounty hunter");
        helper.assertFalse(afterSpawn.scheduleHunterSpawn(playerId, 12_000L),
                "completed hunter schedule was recreated");
        helper.succeed();
    }

    public static void equippedPlayerMigrationSchedulesKraab(GameTestHelper helper,
            ServerPlayer player) {
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        helper.assertTrue(data.getOrCreate(player).equip(),
                "could not set up an equipped player without a hunter schedule");
        helper.assertTrue(data.hunterSpawnAt(player.getUUID()) < 0,
                "test player unexpectedly has a pending hunter schedule");

        OmnitrixService.onJoin(player);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        long scheduledAt = data.hunterSpawnAt(player.getUUID());
        helper.assertTrue(scheduledAt >= now + 2_400L && scheduledAt <= now + 6_000L,
                "login migration did not schedule the Kraab hunter");
        OmnitrixService.onJoin(player);
        helper.assertTrue(data.hunterSpawnAt(player.getUUID()) == scheduledAt,
                "login migration replaced an existing hunter schedule");
        helper.succeed();
    }

    private static LootTable entityLootTable(GameTestHelper helper, String lootPath) {
        var lootId = new ResourceLocation(BenTenMod.MOD_ID, lootPath);
        return helper.getLevel()
            .getServer()
            .getLootData()
            .getElement(new LootDataId<>(LootDataType.TABLE, lootId));
    }

    private static void assertLootExists(GameTestHelper helper, String path,
            net.minecraft.world.entity.Mob entity, Item expected, int seeds) {
        LootTable table = entityLootTable(helper, path);
        helper.assertTrue(table != null, "Missing entity loot table: " + path);
        if (table == null) {
            return;
        }
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.THIS_ENTITY, entity)
            .withParameter(LootContextParams.ORIGIN, entity.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, entity.damageSources().generic())
            .create(LootContextParamSets.ENTITY);
        boolean found = false;
        for (long seed = 0; seed < seeds && !found; seed++) {
            found = table.getRandomItems(params, seed)
                .stream()
                .anyMatch(stack -> stack.is(expected));
        }
        helper.assertTrue(found, "Loot table " + path + " never returned " + expected);
    }

    private static java.util.List<ItemStack> entityLoot(GameTestHelper helper,
            net.minecraft.world.entity.Mob entity, LootTable table) {
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.THIS_ENTITY, entity)
            .withParameter(LootContextParams.ORIGIN, entity.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, entity.damageSources().generic())
            .create(LootContextParamSets.ENTITY);
        return table.getRandomItems(params);
    }

    /** Worldgen JSON is generated by the Forge data run and must ship in both jars. */
    public static void oreFeaturesLoaded(GameTestHelper helper) {
        var placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        Stream
            .concat(ModOrePlacements.OVERWORLD_ORES.stream(), ModOrePlacements.NETHER_ORES.stream())
            .forEach(key -> helper.assertTrue(placed.containsKey(key),
                    "missing placed feature " + key.location()));
        helper.assertTrue(placed.containsKey(NullVoidWorldgen.NULL_CRYSTAL_ORE_PLACED),
                "Null Void crystal ore placed feature is missing");
        helper.assertTrue(placed.containsKey(NullVoidWorldgen.TAYDENITE_ORE_PLACED),
                "Taydenite ore placed feature is missing");
        helper.assertTrue(placed.containsKey(NullVoidWorldgen.FORTRESS_PLACED),
                "Null Void fortress placed feature is missing");
        helper.assertTrue(placed.containsKey(NullVoidWorldgen.FLOATING_PRISON_PLACED),
                "Floating prison placed feature is missing");
        helper.assertTrue(placed.containsKey(NullVoidWorldgen.PLUMBER_OUTPOST_PLACED),
                "Plumber outpost placed feature is missing");
        helper.succeed();
    }

    public static void omnitrixCrashSiteFeatureRegistered(GameTestHelper helper) {
        var placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        ResourceLocation featureId = BenTenMod.getModIdAndName("omnitrix_crash_site");
        helper.assertTrue(BuiltInRegistries.FEATURE.containsKey(featureId),
                "Omnitrix crash-site feature is not registered");
        helper.assertTrue(placed.containsKey(OmnitrixCrashSiteWorldgen.PLACED_FEATURE),
                "Omnitrix crash-site placed feature is missing");
        helper.succeed();
    }

    public static void omnitrixPodDropsWatch(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, BlockInit.OMNITRIX_POD.get());
        var drops = Block.getDrops(BlockInit.OMNITRIX_POD.get().defaultBlockState(),
                helper.getLevel(), pos, null, null, ItemStack.EMPTY);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(ItemInit.OMNITRIX_WATCH.get()),
                "Omnitrix pod must drop exactly one watch");
        helper.succeed();
    }

    public static void omnitrixCrafterWatchRecipeLoaded(GameTestHelper helper) {
        var recipes = helper.getLevel()
            .getRecipeManager()
            .getAllRecipesFor(RecipeTypeInit.OMNITRIX_CRAFTER_TYPE.get());
        boolean watchRecipeLoaded = recipes.stream()
            .anyMatch(recipe -> recipe.getResultItem(helper.getLevel().registryAccess())
                .is(ItemInit.OMNITRIX_WATCH.get()));
        helper.assertTrue(watchRecipeLoaded,
                "Omnitrix watch recipe is missing from the Omnitrix Crafter");
        helper.succeed();
    }

    public static void omnitrixScanUnlocksWildmutt(GameTestHelper helper, ServerPlayer player) {
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(1, 2, 1));
        equipWithWatch(player);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        ResourceLocation wildmutt = BenTenMod.getModIdAndName("wildmutt");

        InteractionResult result = OmnitrixInteractions.scanEntity(player, wolf);
        helper.assertTrue(result.consumesAction(), "wolf scan was not accepted");
        helper.assertTrue(OmnitrixService.snapshot(player).unlockedAlienIds().contains(wildmutt),
                "scanning a wolf did not unlock Wildmutt");
        helper.succeed();
    }

    public static void omnitrixRepeatScanIsSafe(GameTestHelper helper, ServerPlayer player) {
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(1, 2, 1));
        equipWithWatch(player);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        ResourceLocation wildmutt = BenTenMod.getModIdAndName("wildmutt");
        OmnitrixInteractions.scanEntity(player, wolf);
        OmnitrixInteractions.scanEntity(player, wolf);

        long unlockCount = OmnitrixService.snapshot(player)
            .unlockedAlienIds()
            .stream()
            .filter(wildmutt::equals)
            .count();
        helper.assertTrue(unlockCount == 1, "repeat scan duplicated the Wildmutt unlock");
        helper.succeed();
    }

    public static void omnitrixScanRequiresEquippedAndUntransformedPlayer(GameTestHelper helper,
            ServerPlayer player) {
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(1, 2, 1));
        ResourceLocation wildmutt = BenTenMod.getModIdAndName("wildmutt");
        ResourceLocation heatblast = BenTenMod.getModIdAndName("heatblast");
        OmnitrixService.snapshot(player);
        player.setShiftKeyDown(true);

        InteractionResult unequipped = OmnitrixInteractions.scanEntity(player, wolf);
        helper.assertFalse(unequipped.consumesAction(), "scan succeeded without an equipped watch");
        helper.assertFalse(OmnitrixService.snapshot(player).unlockedAlienIds().contains(wildmutt),
                "Wildmutt unlocked without an equipped watch");

        equipWithWatch(player);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(OmnitrixService.transform(player, heatblast),
                "could not transform player for scan guard check");
        InteractionResult transformed = OmnitrixInteractions.scanEntity(player, wolf);
        helper.assertFalse(transformed.consumesAction(), "transformed player scanned DNA");
        helper.assertFalse(OmnitrixService.snapshot(player).unlockedAlienIds().contains(wildmutt),
                "Wildmutt unlocked while transformed");
        helper.succeed();
    }

    public static void omnitrixScanBuddingAmethystUnlocksDiamondhead(GameTestHelper helper,
            ServerPlayer player) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, Blocks.BUDDING_AMETHYST);
        equipWithWatch(player);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        BlockPos absolute = helper.absolutePos(pos);
        InteractionResult result =
                OmnitrixInteractions.scanBlock(player, helper.getLevel().getBlockState(absolute));
        ResourceLocation diamondhead = BenTenMod.getModIdAndName("diamondhead");
        helper.assertTrue(result.consumesAction(), "budding amethyst scan was not accepted");
        helper.assertTrue(OmnitrixService.snapshot(player).unlockedAlienIds().contains(diamondhead),
                "scanning budding amethyst did not unlock Diamondhead");
        helper.succeed();
    }

    /** Recipes are generated data too. */
    public static void recipesLoaded(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        helper.assertTrue(recipes.byKey(BenTenMod.getModIdAndName("ruby_block")).isPresent(),
                "ruby_block recipe is missing");
        helper.succeed();
    }

    /** Every recipe survives the packet a server sends to a player who joins. */
    public static void recipesReachPlayers(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager().getRecipes();
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        new ClientboundUpdateRecipesPacket(recipes).write(buffer);
        var received = new ClientboundUpdateRecipesPacket(buffer).getRecipes();
        helper.assertTrue(buffer.readableBytes() == 0, "bytes were left over after the recipes");
        helper.assertTrue(
                received.stream()
                    .map(Recipe::getId)
                    .toList()
                    .equals(recipes.stream().map(Recipe::getId).toList()),
                "the recipes received are not the recipes sent");
        helper.succeed();
    }

    public static void omnitrixCrafterPlaces(GameTestHelper helper) {
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, BlockInit.OmnitrixCrafter.get());
        helper.assertBlockPresent(BlockInit.OmnitrixCrafter.get(), pos);
        helper.succeed();
    }

    /** All eighteen alien definitions parse (a bad JSON file is skipped and logged, not loaded). */
    public static void aliensLoaded(GameTestHelper helper) {
        var aliens = Aliens.DATA.all();
        List.of("heatblast", "wildmutt", "diamondhead", "xlr8", "greymatter", "fourarms",
                "stinkfly", "ripjaws", "upgrade", "ghostfreak", "cannonbolt", "wildvine", "ditto",
                "eyeguy", "waybig", "blitzwolfer", "snareoh", "frankenstrike")
            .forEach(id -> helper.assertTrue(aliens.containsKey(BenTenMod.getModIdAndName(id)),
                    "alien missing: " + id));
        long starters = aliens.values().stream().filter(a -> a.unlockedByDefault()).count();
        helper.assertTrue(starters == 3, "expected 3 starter aliens, found " + starters);
        aliens.forEach((id, definition) -> helper.assertTrue(definition.power().isPresent(),
                "alien has no active power: " + id));
        helper.succeed();
    }

    /** Rendering different players must not restart or suppress each other's transform clips. */
    public static void alienTransformAnimationIsPerPlayer(GameTestHelper helper) {
        PlayerAnimationStateCache states = new PlayerAnimationStateCache();
        UUID firstPlayer = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID secondPlayer = UUID.fromString("00000000-0000-0000-0000-000000000002");
        ResourceLocation heatblast = BenTenMod.getModIdAndName("heatblast");

        var first = states.bind(firstPlayer, heatblast, 1_000, 100);
        var second = states.bind(secondPlayer, heatblast, 2_000, 500);
        var firstAfterInterleavedRender = states.bind(firstPlayer, heatblast, 1_000, 101);

        helper.assertTrue(first.transformUntilTick() == 120,
                "first player's transform window was not initialized from their tick");
        helper.assertTrue(second.transformUntilTick() == 520,
                "second player inherited the first player's transform window");
        helper.assertTrue(firstAfterInterleavedRender.transformUntilTick() == 120,
                "rendering another player restarted the first player's transform animation");
        helper.assertTrue(firstAfterInterleavedRender.isTransforming(119),
                "first player's transform animation ended too early");
        helper.assertFalse(firstAfterInterleavedRender.isTransforming(120),
                "first player's transform animation did not end on time");

        var nextForm = states.bind(secondPlayer, BenTenMod.getModIdAndName("wildmutt"), 3_000, 501);
        helper.assertTrue(nextForm.transformUntilTick() == 521,
                "a player's new form did not start a new transform animation");
        helper.assertTrue(firstAfterInterleavedRender.transformUntilTick() == 120,
                "changing the second player's form altered the first player's animation");
        helper.succeed();
    }

    /**
     * Server validates the equipped state and unlock list, then applies definition-driven size and
     * powers.
     */
    public static void omnitrixTransformIsServerValidated(GameTestHelper helper,
            ServerPlayer player) {
        ResourceLocation heatblast = BenTenMod.getModIdAndName("heatblast");
        ResourceLocation diamondhead = BenTenMod.getModIdAndName("diamondhead");
        OmnitrixSnapshot initial = OmnitrixService.snapshot(player);
        helper.assertTrue(initial.unlockedAlienIds().size() == 3,
                "new Omnitrix must start with exactly three unlocked aliens");
        helper.assertFalse(OmnitrixService.transform(player, heatblast),
                "transformation succeeded without an equipped watch");
        helper.assertFalse(OmnitrixService.revert(player),
                "revert succeeded without an equipped watch");
        equipWithWatch(player);
        helper.assertFalse(OmnitrixService.transform(player, diamondhead),
                "server accepted a locked alien");
        helper.assertTrue(OmnitrixService.transform(player, heatblast),
                "server rejected an unlocked alien with an equipped watch");

        OmnitrixSnapshot transformed = OmnitrixService.snapshot(player);
        helper.assertTrue(heatblast.equals(transformed.currentAlien()),
                "current alien was not persisted");
        helper.assertTrue(transformed.expiresAt() > 0, "transformation has no timeout");
        helper.assertTrue(Math.abs(player.getBoundingBox().getXsize() - 0.7) < 0.01,
                "Heatblast width from JSON was not applied");
        helper.assertTrue(Math.abs(player.getBoundingBox().getYsize() - 2.1) < 0.01,
                "Heatblast height from JSON was not applied");

        AbilityTicker.tick(player);
        helper.assertTrue(player.hasEffect(MobEffects.FIRE_RESISTANCE),
                "Heatblast ability was not activated");
        helper.assertTrue(player.getAbilities().mayfly,
                "Heatblast flight ability was not activated");
        AbilityTicker.forget(player);
        OmnitrixService.revert(player);
        helper.succeed();
    }

    /** Expiry reverts dimensions and removes transformation abilities on the next ability tick. */
    public static void omnitrixTimeoutReverts(GameTestHelper helper, ServerPlayer player) {
        equipWithWatch(player);
        ResourceLocation heatblast = BenTenMod.getModIdAndName("heatblast");
        helper.assertTrue(OmnitrixService.transform(player, heatblast),
                "could not start Heatblast for timeout check");
        AbilityTicker.tick(player);
        OmnitrixSnapshot state = OmnitrixService.snapshot(player);
        helper.assertTrue(OmnitrixService.tick(player, state.expiresAt()),
                "expired transformation did not revert");
        AbilityTicker.tick(player);
        helper.assertTrue(OmnitrixService.snapshot(player).currentAlien() == null,
                "expired form is still active");
        helper.assertFalse(player.hasEffect(MobEffects.FIRE_RESISTANCE),
                "expired Heatblast still grants fire resistance");
        helper.assertFalse(player.getAbilities().mayfly, "expired Heatblast still grants flight");
        helper.assertTrue(Math.abs(player.getBoundingBox().getXsize() - 0.6) < 0.01,
                "player width did not return after timeout");
        AbilityTicker.forget(player);
        helper.succeed();
    }

    public static void heatblastPowerSpawnsFireball(GameTestHelper helper, ServerPlayer player) {
        equipWithWatch(player);
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "Heatblast transformation failed");
        helper.assertTrue(OmnitrixService.usePower(player), "Heatblast power did not activate");
        helper.assertTrue(!player.level()
            .getEntitiesOfClass(SmallFireball.class, player.getBoundingBox().inflate(16))
            .isEmpty(), "Heatblast power did not spawn a Small Fireball");
        helper.succeed();
    }

    /** Three crystal shards, not arrows, that leave the hand and still land on the crosshair. */
    public static void diamondheadFiresCrystalShards(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 140, 12, 4);
        standAt(helper, player, pos);
        helper.assertTrue(turnInto(player, "diamondhead"), "could not transform");
        Zombie zombie = still(helper, EntityType.ZOMBIE, pos.offset(0, 0, 7));
        Wolf wolf = pet(helper, player, pos.offset(0, 0, 7));
        lookAtCentreOf(player, zombie);
        float health = zombie.getHealth();
        float wolfHealth = wolf.getHealth();
        helper.assertTrue(OmnitrixService.usePower(player), "the volley was refused");
        var around = player.getBoundingBox().inflate(4);
        var shards = player.level().getEntitiesOfClass(CrystalShardEntity.class, around);
        helper.assertTrue(shards.size() == 3, "expected 3 shards, found " + shards.size());
        helper.assertTrue(player.level().getEntitiesOfClass(AbstractArrow.class, around).isEmpty(),
                "the volley fired arrows");
        for (CrystalShardEntity shard : shards) {
            helper.assertTrue(shard.getY() < player.getEyeY() - 0.2,
                    "a shard left from the eyes, not the hand");
            for (int tick = 0; tick < 10 && !shard.isRemoved(); tick++) {
                shard.tick();
            }
        }
        helper.assertTrue(zombie.getHealth() < health, "no shard hit the mob under the crosshair");
        helper.assertTrue(wolf.getHealth() == wolfHealth, "a shard hurt a tamed pet");
        finish(helper);
    }

    /** A shot aims at the point under the crosshair, not at the feet, so it clears a low wall. */
    public static void shotsClearALowWall(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 260, 12, 4);
        standAt(helper, player, pos);
        helper.assertTrue(turnInto(player, "diamondhead"), "could not transform");
        // no further: chunks outside the test's own area may not be loaded
        Zombie zombie = still(helper, EntityType.ZOMBIE, pos.offset(0, 0, 7));
        zombie.setBaby(false); // a baby is lower than the wall
        for (int x = -2; x <= 2; x++) {
            helper.setBlock(pos.offset(x, 0, 6), Blocks.STONE);
        }
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                zombie.position().add(0, zombie.getBbHeight() * 0.85, 0));
        float health = zombie.getHealth();
        helper.assertTrue(OmnitrixService.usePower(player), "the volley was refused");
        for (CrystalShardEntity shard : player.level()
            .getEntitiesOfClass(CrystalShardEntity.class, player.getBoundingBox().inflate(4))) {
            for (int tick = 0; tick < 20 && !shard.isRemoved(); tick++) {
                shard.tick();
            }
        }
        helper.assertTrue(zombie.getHealth() < health, "the shards hit the wall, not the mob");
        finish(helper);
    }

    public static void alienPowerCooldownBlocksImmediateUse(GameTestHelper helper,
            ServerPlayer player) {
        equipWithWatch(player);
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "Heatblast transformation failed");
        helper.assertTrue(OmnitrixService.usePower(player), "first power use was refused");
        helper.assertFalse(OmnitrixService.usePower(player),
                "power cooldown allowed a second immediate use");
        helper.succeed();
    }

    public static void alienEyeHeightTracksTransformation(GameTestHelper helper,
            ServerPlayer player) {
        helper.assertTrue(Math.abs(AlienEyeHeight.forPose(2.0F, Pose.STANDING) - 1.8F) < 0.001F,
                "standing eye height is not 90 percent of the hitbox");
        float expectedCrouch = 2.0F * 0.9F * (1.27F / 1.62F);
        helper.assertTrue(
                Math.abs(AlienEyeHeight.forPose(2.0F, Pose.CROUCHING) - expectedCrouch) < 0.001F,
                "crouching eye height did not scale from the standing ratio");
        helper.assertTrue(AlienEyeHeight.forPose(0.2F, Pose.STANDING) <= 0.2F,
                "eye height exceeded the hitbox");

        player.getAbilities().instabuild = true;
        equipWithWatch(player);
        ResourceLocation greyMatter = BenTenMod.getModIdAndName("greymatter");
        ResourceLocation fourArms = BenTenMod.getModIdAndName("fourarms");
        helper.assertTrue(OmnitrixService.transform(player, greyMatter),
                "Grey Matter transformation failed");
        player.refreshDimensions();
        helper.assertTrue(player.getEyeHeight() < 1.0F,
                "Grey Matter camera height was not scaled below one block");
        helper.assertTrue(OmnitrixService.revert(player), "Grey Matter revert failed");
        helper.assertTrue(OmnitrixService.transform(player, fourArms),
                "Four Arms transformation failed");
        player.refreshDimensions();
        helper.assertTrue(player.getEyeHeight() > 2.0F,
                "Four Arms camera height was not scaled above two blocks");
        helper.assertTrue(OmnitrixService.revert(player), "Four Arms revert failed");
        player.refreshDimensions();
        helper.assertTrue(Math.abs(player.getEyeHeight() - 1.62F) < 0.02F,
                "reverting did not restore vanilla standing eye height");
        helper.succeed();
    }

    public static void heatblastFireballDamagesVilgax(GameTestHelper helper, ServerPlayer player) {
        prepareArena(helper, 4, 0, 6, 2, 4);
        VilgaxEntity vilgax =
                helper.spawn(EntityTypesInit.VILGAX_ENTITY.get(), new BlockPos(5, 2, 1));
        vilgax.setNoAi(true);
        equipWithWatch(player);
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "Heatblast transformation failed");
        SmallFireball projectile = new SmallFireball(helper.getLevel(), player, 1, 0, 0);
        float health = vilgax.getHealth();
        OmnitrixPowerService.applyFireballHit(player, projectile, vilgax);
        helper.assertTrue(vilgax.getHealth() < health,
                "Heatblast fireball did no non-fire damage to fire-immune Vilgax");
        helper.assertFalse(vilgax.isOnFire(), "fire-immune Vilgax was set on fire");
        helper.succeed();
    }

    public static void fourArmsSlamDamagesVilgax(GameTestHelper helper, ServerPlayer player) {
        prepareArena(helper, 0, 0, 4, 2, 4);
        BlockPos playerFeet = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(playerFeet.getX() + 0.5, playerFeet.getY(), playerFeet.getZ() + 0.5);
        VilgaxEntity vilgax =
                helper.spawn(EntityTypesInit.VILGAX_ENTITY.get(), new BlockPos(3, 2, 1));
        vilgax.setNoAi(true);
        player.getAbilities().instabuild = true;
        equipWithWatch(player);
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("fourarms")),
                "Four Arms transformation failed");
        float health = vilgax.getHealth();
        helper.assertTrue(OmnitrixService.usePower(player), "Four Arms slam was refused");
        helper.assertTrue(vilgax.getHealth() < health, "Four Arms slam did no damage to Vilgax");
        helper.succeed();
    }

    static void becomeFourArms(GameTestHelper helper, ServerPlayer player) {
        equipWithWatch(player);
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("fourarms")),
                "Four Arms transformation failed");
    }

    /** The combo cycles the arms, the fourth hit is a haymaker, and the timers reset it. */
    public static void fourArmsComboCyclesAndHaymaker(GameTestHelper helper, ServerPlayer player) {
        becomeFourArms(helper, player);
        FourArmsMoves.forget(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.setNoAi(true);
        var hit = player.damageSources().playerAttack(player);
        for (int i = 0; i < 4; i++) {
            float out = FourArmsMoves.onHurt(zombie, hit, 4.0F, 1000 + i * 10L);
            float expected = i < 3 ? 4.0F : 4.0F * FourArmsMoves.HAYMAKER_MULTIPLIER;
            helper.assertTrue(out == expected,
                    "hit " + (i + 1) + " of the combo dealt " + out + ", expected " + expected);
        }
        helper.assertTrue(FourArmsMoves.comboStep(player) == 0,
                "the combo did not wrap after the haymaker");
        helper.assertTrue(
                FourArmsMoves.onHurt(zombie, hit, 4.0F, 2000) == 4.0F
                        && FourArmsMoves.comboStep(player) == 1,
                "first hit of a new combo was wrong");
        helper.assertTrue(
                FourArmsMoves.onHurt(zombie, hit, 4.0F, 2000) == 4.0F
                        && FourArmsMoves.comboStep(player) == 1,
                "a second hit in the same tick advanced the combo");
        FourArmsMoves.onHurt(zombie, hit, 4.0F, 2010);
        helper.assertTrue(FourArmsMoves.comboStep(player) == 2, "second hit did not advance");
        FourArmsMoves.onHurt(zombie, hit, 4.0F, 2010 + FourArmsMoves.COMBO_TIMEOUT_TICKS + 1);
        helper.assertTrue(FourArmsMoves.comboStep(player) == 1,
                "a pause longer than the timeout did not reset the combo");
        FourArmsMoves.onSwing(player, 2010 + FourArmsMoves.COMBO_TIMEOUT_TICKS + 2);
        helper.assertTrue(FourArmsMoves.comboStep(player) == 1,
                "a swing that came with the hit reset the combo");
        FourArmsMoves.onSwing(player, 2010 + FourArmsMoves.COMBO_TIMEOUT_TICKS + 10);
        helper.assertTrue(FourArmsMoves.comboStep(player) == 0,
                "a swing that hit nothing did not reset the combo");
        FourArmsMoves.forget(player);
        helper.succeed();
    }

    /**
     * Goes through the loader's own damage hook (Forge LivingHurtEvent, Fabric mixin) with a real
     * hit, and checks that a power's damage does not advance the combo.
     */
    public static void fourArmsLoaderHookAdvancesCombo(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
        becomeFourArms(helper, player);
        FourArmsMoves.forget(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 1));
        zombie.setNoAi(true);
        float health = zombie.getHealth();
        helper.assertTrue(zombie.hurt(player.damageSources().playerAttack(player), 4.0F),
                "a punch did not hurt the zombie");
        // zombies have 2 armour, so a 4 damage punch lands a little under 4
        helper.assertTrue(health - zombie.getHealth() > 3.0F && health - zombie.getHealth() <= 4.0F,
                "the first punch dealt " + (health - zombie.getHealth()) + " damage");
        helper.assertTrue(FourArmsMoves.comboStep(player) == 1,
                "the loader's damage hook did not advance the combo");
        zombie.invulnerableTime = 0;
        helper.assertTrue(OmnitrixService.usePower(player), "Four Arms slam was refused");
        helper.assertTrue(zombie.getHealth() < health - 4.0F, "the slam did no damage");
        helper.assertTrue(FourArmsMoves.comboStep(player) == 1,
                "slam damage advanced the punch combo");
        FourArmsMoves.forget(player);
        helper.succeed();
    }

    /** Guarding cuts damage from the front only, and only while sneaking. */
    public static void fourArmsGuardCutsFrontalDamage(GameTestHelper helper, ServerPlayer player) {
        prepareArena(helper, 0, -1, 2, 3, 3);
        BlockPos feet = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
        player.setYRot(0.0F);
        Zombie front = spawn(helper, EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        Zombie behind = spawn(helper, EntityType.ZOMBIE, new BlockPos(1, 2, -1));
        front.setNoAi(true);
        behind.setNoAi(true);
        var fromFront = player.damageSources().mobAttack(front);
        var fromBehind = player.damageSources().mobAttack(behind);
        player.setShiftKeyDown(true);
        helper.assertTrue(FourArmsMoves.onHurt(player, fromFront, 10.0F, 5000) == 10.0F,
                "guard worked in human form while sneaking");
        becomeFourArms(helper, player);
        player.setShiftKeyDown(false);
        helper.assertTrue(FourArmsMoves.onHurt(player, fromFront, 10.0F, 5000) == 10.0F,
                "guard worked without sneaking");
        player.setShiftKeyDown(true);
        float guarded = FourArmsMoves.onHurt(player, fromFront, 10.0F, 5000);
        helper.assertTrue(Math.abs(guarded - 10.0F * FourArmsMoves.GUARD_MULTIPLIER) < 0.001F,
                "a frontal hit was cut to " + guarded);
        helper.assertTrue(FourArmsMoves.onHurt(player, fromBehind, 10.0F, 5000) == 10.0F,
                "guard cut a hit from behind");
        helper.assertTrue(FourArmsMoves.onHurt(player, player.damageSources().fellOutOfWorld(),
                10.0F, 5000) == 10.0F, "guard cut void damage");
        player.setShiftKeyDown(false);
        finish(helper);
    }

    /**
     * A real survival {@link ServerPlayer} (not a FakePlayer, which is invulnerable) is hurt
     * through the real {@code hurt} path, so each loader's damage hook is what applies the guard.
     */
    public static void fourArmsGuardRealHurt(GameTestHelper helper) {
        prepareArena(helper, 0, 0, 2, 3, 3);
        var level = helper.getLevel();
        // A real survival ServerPlayer with an unconnected listener: damage broadcasts need
        // player.connection, and Forge's mock-player helper can't be used (no netty channel).
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "fourArmsGuard"));
        new net.minecraft.server.network.ServerGamePacketListenerImpl(level.getServer(),
                new net.minecraft.network.Connection(
                        net.minecraft.network.protocol.PacketFlow.SERVERBOUND),
                player);
        skipSpawnProtection(player);
        BlockPos feet = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
        player.setYRot(0.0F);
        becomeFourArms(helper, player);
        Zombie front = spawn(helper, EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        front.setNoAi(true);
        var source = player.damageSources().mobAttack(front);
        player.setShiftKeyDown(false);
        player.setHealth(player.getMaxHealth());
        float before = player.getHealth();
        try {
            player.hurt(source, 0.0F);
        } catch (RuntimeException e) {
            e.printStackTrace();
            throw e;
        }
        helper.assertTrue(player.hurt(source, 10.0F), "the unguarded hit did not land");
        float plainLoss = before - player.getHealth();
        helper.assertTrue(plainLoss > 0.0F, "the unguarded hit did no damage");
        player.invulnerableTime = 0;
        player.setHealth(player.getMaxHealth());
        player.setShiftKeyDown(true);
        before = player.getHealth();
        helper.assertTrue(player.hurt(source, 10.0F), "the guarded hit did not land");
        float guardedLoss = before - player.getHealth();
        helper.assertTrue(
                Math.abs(guardedLoss - plainLoss * FourArmsMoves.GUARD_MULTIPLIER) < plainLoss
                        * 0.05F,
                "guarded loss " + guardedLoss + " was not about 40% of " + plainLoss);
        player.setShiftKeyDown(false);
        finish(helper);
    }

    /** The second power has its own cooldown and the clap pushes, stuns and breaks glass. */
    public static void fourArmsThunderClap(GameTestHelper helper, ServerPlayer player) {
        prepareArena(helper, -1, -2, 3, 5, 3);
        BlockPos feet = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
        player.setYRot(0.0F);
        helper.assertFalse(OmnitrixService.useSecondaryPower(player),
                "the second power fired in human form");
        becomeFourArms(helper, player);
        var definition = OmnitrixService.activeDefinition(player).orElseThrow();
        helper.assertTrue(
                definition.secondaryPower().isPresent() && definition.secondaryPower()
                    .orElseThrow()
                    .type()
                    .equals(BenTenMod.getModIdAndName("thunder_clap")),
                "fourarms.json has no thunder_clap secondary power");
        var level = helper.getLevel();
        BlockPos glass = helper.absolutePos(new BlockPos(1, 3, 3));
        BlockPos leaves = helper.absolutePos(new BlockPos(2, 3, 4));
        BlockPos stone = helper.absolutePos(new BlockPos(0, 3, 3));
        level.setBlock(glass, Blocks.GLASS.defaultBlockState(), 3);
        level.setBlock(leaves, Blocks.OAK_LEAVES.defaultBlockState(), 3);
        level.setBlock(stone, Blocks.STONE.defaultBlockState(), 3);
        BlockPos floorGlass = helper.absolutePos(new BlockPos(1, 1, 2));
        level.setBlock(floorGlass, Blocks.GLASS.defaultBlockState(), 3);
        Zombie front = spawn(helper, EntityType.ZOMBIE, new BlockPos(1, 2, 4));
        Zombie behind = spawn(helper, EntityType.ZOMBIE, new BlockPos(1, 2, -2));
        front.setNoAi(true);
        behind.setNoAi(true);
        float frontHealth = front.getHealth();
        float behindHealth = behind.getHealth();
        helper.assertTrue(OmnitrixService.useSecondaryPower(player), "Thunder Clap was refused");
        helper.assertTrue(front.getHealth() < frontHealth, "the clap did no damage in front");
        helper.assertTrue(front.getDeltaMovement().z > 0.3, "the clap did not knock back");
        helper.assertTrue(front.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN),
                "the clap did not stun");
        helper.assertTrue(behind.getHealth() == behindHealth, "the clap hit a mob behind");
        helper.assertTrue(level.getBlockState(glass).isAir(), "the clap did not break glass");
        helper.assertTrue(level.getBlockState(leaves).isAir(), "the clap did not break leaves");
        helper.assertTrue(level.getBlockState(stone).is(Blocks.STONE), "the clap broke stone");
        helper.assertTrue(level.getBlockState(floorGlass).is(Blocks.GLASS),
                "the clap broke glass in the floor below the player's feet");
        long now = level.getServer().overworld().getGameTime();
        helper.assertTrue(OmnitrixPowerService.secondaryCooldownUntil(player) > now,
                "the second power started no cooldown");
        helper.assertTrue(OmnitrixService.snapshot(player).secondaryCooldownUntil() > now,
                "the snapshot does not carry the second cooldown");
        helper.assertFalse(OmnitrixService.useSecondaryPower(player),
                "the second power ignored its cooldown");
        helper.assertTrue(OmnitrixService.snapshot(player).powerCooldownUntil() <= now,
                "the second power used the first power's cooldown");
        level.setBlock(stone, Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(floorGlass, Blocks.AIR.defaultBlockState(), 3);
        finish(helper);
    }

    /**
     * The snapshot carries what the HUD panel needs (power ids, passive lines, hints), it survives
     * the buffer round trip both loaders use, and tracking snapshots and human form carry none.
     */
    public static void alienHudSnapshotCarriesFourArms(GameTestHelper helper, ServerPlayer player) {
        helper.assertTrue(OmnitrixService.snapshot(player).hud().equals(AlienHud.EMPTY),
                "the human-form snapshot carries HUD data");
        becomeFourArms(helper, player);
        AlienHud hud = OmnitrixService.snapshot(player).hud();
        helper.assertTrue(BenTenMod.getModIdAndName("ground_slam").equals(hud.power()),
                "the snapshot has no ground_slam primary power: " + hud.power());
        helper.assertTrue(BenTenMod.getModIdAndName("thunder_clap").equals(hud.secondaryPower()),
                "the snapshot has no thunder_clap secondary power: " + hud.secondaryPower());
        helper.assertTrue(hud.abilities().size() == 4,
                "expected 4 passive lines, got " + hud.abilities());
        AlienHud.Line attack = hud.abilities().get(0);
        helper.assertTrue(
                attack.key().equals("hud.bentenmod.ability.attribute") && attack.args()
                    .equals(java.util.List.of("+6", "t:attribute.name.generic.attack_damage")),
                "the attack damage line is wrong: " + attack);
        AlienHud.Line jump = hud.abilities().get(3);
        helper.assertTrue(
                jump.key().equals("hud.bentenmod.ability.effect")
                        && jump.args()
                            .equals(java.util.List.of("t:effect.minecraft.jump_boost",
                                    "t:enchantment.level.2")),
                "the jump boost line is wrong: " + jump);
        helper.assertTrue(
                hud.hints()
                    .equals(java.util.List.of("hint.bentenmod.fourarms.guard",
                            "hint.bentenmod.fourarms.combo")),
                "the hints are wrong: " + hud.hints());
        var buffer = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        hud.write(buffer);
        helper.assertTrue(AlienHud.read(buffer).equals(hud),
                "the HUD data changed over the buffer round trip");
        helper.assertTrue(OmnitrixService.trackingSnapshot(player).hud().equals(AlienHud.EMPTY),
                "the tracking snapshot carries the owner's HUD data");
        OmnitrixService.revert(player);
        helper.assertTrue(OmnitrixService.snapshot(player).hud().equals(AlienHud.EMPTY),
                "the snapshot keeps HUD data after reverting");
        finish(helper);
    }

    private static final java.util.Map<GameTestHelper, java.util.List<net.minecraft.world.entity.Entity>> SPAWNED =
            new java.util.WeakHashMap<>();

    /** Like {@code helper.spawn}, but remembers the entity so {@link #finish} can remove it. */
    static <T extends net.minecraft.world.entity.Entity> T spawn(GameTestHelper helper,
            EntityType<T> type, BlockPos pos) {
        // outside the template a chunk may still be loading, and its mobs can't be hit until it has
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(pos);
        awaitTicking(helper, level, at, at);
        T entity = helper.spawn(type, pos);
        long giveUp = System.nanoTime() + 5_000_000_000L;
        while (level.getEntity(entity.getUUID()) == null && System.nanoTime() < giveUp) {
            if (!level.getChunkSource().pollTask()) {
                Thread.onSpinWait();
            }
        }
        helper.assertTrue(level.getEntity(entity.getUUID()) != null,
                "the chunk of " + type.toShortString() + " never finished loading");
        SPAWNED.computeIfAbsent(helper, h -> {
            atEnd(h, () -> discardSpawned(h));
            return new java.util.ArrayList<>();
        }).add(entity);
        return entity;
    }

    /**
     * Loads the chunks round these blocks and waits, within this tick, until what is in them ticks.
     * The GameTest server does not wait between ticks, so a slow machine would otherwise start a
     * test, or count its ticks, while nothing there moves yet.
     */
    static void awaitTicking(GameTestHelper helper, ServerLevel level, BlockPos from, BlockPos to) {
        BoundingBox box = BoundingBox.fromCorners(from, to);
        BlockPos centre = box.getCenter();
        // a chunk to spare all round, for what a test throws, spawns or walks over the edge
        ChunkPos min = new ChunkPos(SectionPos.blockToSectionCoord(box.minX()) - 1,
                SectionPos.blockToSectionCoord(box.minZ()) - 1);
        ChunkPos max = new ChunkPos(SectionPos.blockToSectionCoord(box.maxX()) + 1,
                SectionPos.blockToSectionCoord(box.maxZ()) + 1);
        ChunkPos middle = new ChunkPos(centre);
        int reach = Math.max(Math.max(middle.x - min.x, max.x - middle.x),
                Math.max(middle.z - min.z, max.z - middle.z));
        // entities tick two chunks in from the edge of a ticket
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, middle, reach + 2, centre);
        List<BlockPos> chunks = ChunkPos.rangeClosed(min, max)
            .map(chunk -> chunk.getMiddleBlockPosition(centre.getY()))
            .toList();
        long giveUp = System.nanoTime() + 10_000_000_000L;
        while (!chunks.stream().allMatch(level::isPositionEntityTicking)
                && System.nanoTime() < giveUp) {
            if (!level.getChunkSource().pollTask()) {
                Thread.onSpinWait();
            }
        }
        helper.assertTrue(chunks.stream().allMatch(level::isPositionEntityTicking),
                "the chunks round " + centre.toShortString() + " never started to tick");
    }

    /**
     * Removes the mobs this test spawned, then passes. These tests spawn mobs outside the 3x3x3
     * template bounds, and the framework only clears entities inside it, so leftovers would push
     * around other tests' mobs.
     */
    static void finish(GameTestHelper helper) {
        discardSpawned(helper);
        helper.succeed();
    }

    private static void discardSpawned(GameTestHelper helper) {
        var spawned = SPAWNED.remove(helper);
        if (spawned != null) {
            spawned.forEach(net.minecraft.world.entity.Entity::discard);
        }
    }

    /** Stone floor under the test area: the empty structure has no floor of its own. */
    private static void testFloor(GameTestHelper helper) {
        floor(helper, -3, -3, 8, 12);
    }

    static void floor(GameTestHelper helper, int minX, int minZ, int maxX, int maxZ) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    /**
     * Makes the footprint a known place: stone at y=1 and air from y=2 up to {@code 1 + height}.
     * The test grid only clears each structure's own 3x3x3 box, so anything a test spawns, rays
     * through or pushes outside it would otherwise depend on natural terrain and on what other
     * tests left behind. Keep the footprint to what the test uses, since neighbouring tests run at
     * the same time. Build walls and other fixtures after calling this.
     */
    static void prepareArena(GameTestHelper helper, int minX, int minZ, int maxX, int maxZ,
            int height) {
        awaitTicking(helper, helper.getLevel(), helper.absolutePos(new BlockPos(minX, 1, minZ)),
                helper.absolutePos(new BlockPos(maxX, 1, maxZ)));
        floor(helper, minX, minZ, maxX, maxZ);
        clearSpace(helper, new BlockPos(minX, 2, minZ), new BlockPos(maxX, 1 + height, maxZ));
    }

    static void clearSpace(GameTestHelper helper, BlockPos from, BlockPos to) {
        clearSpace(helper.getLevel(), helper.absolutePos(from), helper.absolutePos(to));
    }

    /**
     * Empties a box, first turning any falling block or fluid above it or in its walls to stone:
     * natural terrain would otherwise drop or flow into it afterwards.
     */
    static void clearSpace(ServerLevel level, BlockPos from, BlockPos to) {
        BoundingBox space = BoundingBox.fromCorners(from, to);
        for (BlockPos pos : BlockPos.betweenClosed(space.minX() - 1, space.minY(), space.minZ() - 1,
                space.maxX() + 1, space.maxY() + 1, space.maxZ() + 1)) {
            BlockState state = level.getBlockState(pos);
            if (!space.isInside(pos) && (state.getBlock() instanceof FallingBlock
                    || !state.getFluidState().isEmpty())) {
                level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(space.minX(), space.minY(), space.minZ(),
                space.maxX(), space.maxY(), space.maxZ())) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }

    public static void clearedSpaceStaysEmpty(GameTestHelper helper) {
        BlockPos from = new BlockPos(-1, 1, -1);
        BlockPos to = new BlockPos(4, 5, 3);
        // stone all round, so that only what the test puts there can move
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        helper.setBlock(new BlockPos(1, 5, 1), Blocks.GRAVEL);
        helper.setBlock(new BlockPos(3, 2, 1), Blocks.LAVA);
        prepareArena(helper, 0, 0, 2, 2, 3);
        helper.runAfterDelay(40, () -> {
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 2, 0),
                    new BlockPos(2, 4, 2))) {
                helper.assertTrue(helper.getBlockState(pos).isAir(),
                        helper.getBlockState(pos).getBlock() + " got into the cleared space");
            }
            clearSpace(helper, from.above(), to);
            helper.succeed();
        });
    }

    /** Stands the player at (1, 2, 1) facing +Z and transforms them (creative skips unlocks). */
    private static void transformAtOrigin(GameTestHelper helper, ServerPlayer player,
            String alien) {
        player.getAbilities().instabuild = true;
        equipWithWatch(player);
        BlockPos feet = helper.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0.0F, 0.0F);
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName(alien)),
                alien + " transformation failed");
        OmnitrixService.tick(player, player.serverLevel().getServer().overworld().getGameTime());
    }

    static void lookAtCentreOf(ServerPlayer player, net.minecraft.world.entity.Entity target) {
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                target.position().add(0, target.getBbHeight() * 0.5, 0));
    }

    public static void originalSeriesDnaSourcesUnlock(GameTestHelper helper, ServerPlayer player) {
        equipWithWatch(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        BlockPos pos = new BlockPos(1, 2, 1);
        var scans = List.of(new Object[] {"cannonbolt", spawn(helper, EntityType.TURTLE, pos)},
                new Object[] {"ditto", spawn(helper, EntityType.SLIME, pos)},
                new Object[] {"eyeguy", spawn(helper, EntityType.SPIDER, pos)});
        for (Object[] scan : scans) {
            ResourceLocation alien = BenTenMod.getModIdAndName((String) scan[0]);
            player.getCooldowns().removeCooldown(ItemInit.OMNITRIX_WATCH.get());
            InteractionResult result = OmnitrixInteractions.scanEntity(player,
                    (net.minecraft.world.entity.Entity) scan[1]);
            helper.assertTrue(result.consumesAction(), scan[0] + " scan was not accepted");
            helper.assertTrue(OmnitrixService.snapshot(player).unlockedAlienIds().contains(alien),
                    "scanning did not unlock " + scan[0]);
        }
        ResourceLocation wildvine = BenTenMod.getModIdAndName("wildvine");
        List<ResourceLocation> wildvineBlocks =
                Aliens.DATA.get(wildvine).orElseThrow().dnaSources().blocks();
        helper.assertTrue(
                wildvineBlocks.contains(new ResourceLocation("minecraft:vine")) && wildvineBlocks
                    .contains(new ResourceLocation("minecraft:flowering_azalea")),
                "Wildvine should list vines and flowering azalea as DNA sources");
        helper.assertFalse(OmnitrixService.snapshot(player).unlockedAlienIds().contains(wildvine),
                "Wildvine was unlocked before scanning");
        player.getCooldowns().removeCooldown(ItemInit.OMNITRIX_WATCH.get());
        InteractionResult vine =
                OmnitrixInteractions.scanBlock(player, Blocks.VINE.defaultBlockState());
        helper.assertTrue(vine.consumesAction(), "vine scan was not accepted");
        helper.assertTrue(OmnitrixService.snapshot(player).unlockedAlienIds().contains(wildvine),
                "scanning vines did not unlock Wildvine");
        finish(helper);
    }

    /*
     * The batch 2 aliens. Their arenas are stacked high above the test grid, one height each, so
     * long rays and an eight-block body don't touch other tests' fixtures or mobs.
     */

    private static BlockPos arenaAt(GameTestHelper helper, int y, int maxZ, int height) {
        for (int x = -2; x <= 4; x++) {
            for (int z = -3; z <= maxZ; z++) {
                helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
            }
        }
        clearSpace(helper, new BlockPos(-2, y + 1, -3), new BlockPos(4, y + height, maxZ));
        return new BlockPos(1, y + 1, 1);
    }

    static void standAt(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        player.getAbilities().instabuild = true;
        equipWithWatch(player);
        BlockPos feet = helper.absolutePos(pos);
        player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0.0F, 0.0F);
    }

    static boolean turnInto(ServerPlayer player, String alien) {
        return OmnitrixService.transform(player, BenTenMod.getModIdAndName(alien));
    }

    static <T extends Mob> T still(GameTestHelper helper, EntityType<T> type, BlockPos pos) {
        T mob = spawn(helper, type, pos);
        mob.setNoAi(true);
        return mob;
    }

    static Wolf pet(GameTestHelper helper, ServerPlayer owner, BlockPos pos) {
        Wolf wolf = still(helper, EntityType.WOLF, pos);
        wolf.setTame(true);
        wolf.setOwnerUUID(owner.getUUID());
        return wolf;
    }

    static long overworldTime(ServerPlayer player) {
        return player.serverLevel().getServer().overworld().getGameTime();
    }

    public static void batch2DnaSourcesUnlock(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 20, 3, 4);
        standAt(helper, player, pos);
        player.getAbilities().instabuild = false;
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        var scans = List.of(new Object[] {"waybig", still(helper, EntityType.WARDEN, pos)},
                new Object[] {"blitzwolfer", still(helper, EntityType.FOX, pos)},
                new Object[] {"snareoh", still(helper, EntityType.HUSK, pos)},
                new Object[] {"frankenstrike", still(helper, EntityType.ZOMBIE_VILLAGER, pos)});
        for (Object[] scan : scans) {
            ResourceLocation alien = BenTenMod.getModIdAndName((String) scan[0]);
            helper.assertFalse(OmnitrixService.snapshot(player).unlockedAlienIds().contains(alien),
                    scan[0] + " was unlocked before scanning");
            player.getCooldowns().removeCooldown(ItemInit.OMNITRIX_WATCH.get());
            helper.assertTrue(OmnitrixInteractions
                .scanEntity(player, (net.minecraft.world.entity.Entity) scan[1])
                .consumesAction(), scan[0] + " scan was not accepted");
            helper.assertTrue(OmnitrixService.snapshot(player).unlockedAlienIds().contains(alien),
                    "scanning did not unlock " + scan[0]);
        }
        helper.assertTrue(
                Aliens.DATA.get(BenTenMod.getModIdAndName("frankenstrike"))
                    .orElseThrow()
                    .dnaSources()
                    .blocks()
                    .contains(new ResourceLocation("minecraft:lightning_rod")),
                "Frankenstrike should list the lightning rod as a DNA source");
        finish(helper);
    }

    public static void cosmicRayChargesThenHits(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 40, 14, 10);
        standAt(helper, player, pos);
        helper.assertTrue(turnInto(player, "waybig"), "Way Big refused in open space");
        BlockPos far = pos.offset(0, 0, 11);
        IronGolem golem = still(helper, EntityType.IRON_GOLEM, far);
        Zombie beside = still(helper, EntityType.ZOMBIE, far.offset(2, 0, 0));
        Wolf wolf = pet(helper, player, far.offset(-2, 0, 0));
        lookAtCentreOf(player, golem);
        float golemHealth = golem.getHealth();
        float besideHealth = beside.getHealth();
        float wolfHealth = wolf.getHealth();
        float ownHealth = player.getHealth();
        helper.assertTrue(OmnitrixService.usePower(player), "Cosmic Ray was refused");
        long now = overworldTime(player);
        OmnitrixPowerService.tick(player, now + 1);
        helper.assertTrue(OmnitrixPowerService.isChargingCosmicRay(player), "no charge");
        helper.assertTrue(golem.getHealth() == golemHealth, "the ray fired without charging");
        OmnitrixPowerService.tick(player, now + OmnitrixPowerService.COSMIC_CHARGE_TICKS + 1);
        helper.assertTrue(golem.getHealth() <= golemHealth - 19.0F,
                "Cosmic Ray did not do its damage: " + golem.getHealth());
        helper.assertTrue(beside.getHealth() < besideHealth, "no splash damage");
        helper.assertTrue(wolf.getHealth() == wolfHealth, "the splash hurt a tamed pet");
        helper.assertTrue(player.getHealth() == ownHealth, "the ray hurt the caster");
        helper.assertFalse(OmnitrixService.usePower(player), "no cooldown");
        AbilityTicker.forget(player);
        finish(helper);
    }

    public static void cosmicRayCancelledByRevert(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 60, 14, 10);
        standAt(helper, player, pos);
        helper.assertTrue(turnInto(player, "waybig"), "Way Big refused in open space");
        IronGolem golem = still(helper, EntityType.IRON_GOLEM, pos.offset(0, 0, 9));
        lookAtCentreOf(player, golem);
        float health = golem.getHealth();
        helper.assertTrue(OmnitrixService.usePower(player), "Cosmic Ray was refused");
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        helper.assertFalse(OmnitrixPowerService.isChargingCosmicRay(player),
                "the charge outlived the form");
        OmnitrixPowerService.tick(player,
                overworldTime(player) + OmnitrixPowerService.COSMIC_CHARGE_TICKS + 1);
        helper.assertTrue(golem.getHealth() == health, "a reverted player still fired the ray");
        finish(helper);
    }

    public static void howlHitsOnlyInFront(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 80, 12, 4);
        standAt(helper, player, pos);
        helper.assertTrue(turnInto(player, "blitzwolfer"), "could not transform");
        Zombie front = still(helper, EntityType.ZOMBIE, pos.offset(0, 0, 4));
        Zombie behind = still(helper, EntityType.ZOMBIE, pos.offset(0, 0, -3));
        Wolf wolf = pet(helper, player, pos.offset(-1, 0, 6));
        float health = front.getHealth();
        float wolfHealth = wolf.getHealth();
        helper.assertTrue(OmnitrixService.usePower(player), "Howl was refused");
        helper.assertTrue(front.getHealth() < health, "Howl did no damage");
        helper.assertTrue(front.getDeltaMovement().z > 0.5,
                "Howl did not knock back: " + front.getDeltaMovement());
        helper.assertTrue(front.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Howl did not slow");
        helper.assertTrue(behind.getHealth() == behind.getMaxHealth(), "Howl hit behind");
        helper.assertTrue(
                wolf.getHealth() == wolfHealth && !wolf.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "Howl affected a tamed pet");
        finish(helper);
    }

    public static void bandageGrabPullsAndBinds(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 100, 12, 4);
        standAt(helper, player, pos);
        helper.assertTrue(turnInto(player, "snareoh"), "could not transform");
        player.setDeltaMovement(Vec3.ZERO);
        helper.assertFalse(OmnitrixService.usePower(player), "grabbed with nothing there");
        helper.assertTrue(OmnitrixPowerService.cooldownUntil(player) == 0,
                "a miss started the cooldown");
        Wolf wolf = pet(helper, player, pos.offset(0, 0, 5));
        lookAtCentreOf(player, wolf);
        float wolfHealth = wolf.getHealth();
        OmnitrixService.usePower(player);
        helper.assertTrue(
                wolf.getHealth() == wolfHealth && !wolf.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "grabbed a tamed pet");
        wolf.discard();
        Zombie zombie = still(helper, EntityType.ZOMBIE, pos.offset(0, 0, 9));
        lookAtCentreOf(player, zombie);
        float health = zombie.getHealth();
        player.setDeltaMovement(Vec3.ZERO);
        helper.assertTrue(OmnitrixService.usePower(player), "Bandage Grab found no target");
        helper.assertTrue(zombie.getHealth() < health, "no damage");
        helper.assertTrue(zombie.getDeltaMovement().z < -0.3,
                "the mob was not pulled: " + zombie.getDeltaMovement());
        var slow = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        helper.assertTrue(slow != null && slow.getAmplifier() >= 5, "the mob was not bound");
        helper.assertTrue(player.getDeltaMovement().lengthSqr() < 1.0e-6,
                "the player was pulled: " + player.getDeltaMovement());
        finish(helper);
    }

    public static void lightningStrikeChains(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 120, 16, 4);
        standAt(helper, player, pos);
        helper.assertTrue(turnInto(player, "frankenstrike"), "could not transform");
        helper.assertFalse(OmnitrixService.usePower(player), "struck with nothing there");
        List<Zombie> line = new java.util.ArrayList<>();
        for (int z = 4; z <= 12; z += 2) {
            line.add(still(helper, EntityType.ZOMBIE, pos.offset(0, 0, z)));
        }
        Cow cow = still(helper, EntityType.COW, pos.offset(2, 0, 4));
        Wolf wolf = pet(helper, player, pos.offset(-2, 0, 4));
        float cowHealth = cow.getHealth();
        float wolfHealth = wolf.getHealth();
        lookAtCentreOf(player, line.get(0));
        helper.assertTrue(OmnitrixService.usePower(player), "Lightning Strike found no target");
        float[] lost = new float[line.size()];
        for (int i = 0; i < lost.length; i++) {
            lost[i] = line.get(i).getMaxHealth() - line.get(i).getHealth();
        }
        helper.assertTrue(
                lost[0] > lost[1] && lost[1] > lost[2] && lost[2] > lost[3] && lost[3] > 0,
                "the chain did not weaken: " + java.util.Arrays.toString(lost));
        helper.assertTrue(lost[4] == 0, "the chain went past three more targets");
        helper.assertTrue(cow.getHealth() == cowHealth, "the chain hurt a passive mob");
        helper.assertTrue(wolf.getHealth() == wolfHealth, "the chain hurt a tamed pet");
        finish(helper);
    }

    public static void wayBigRefusedWithoutRoom(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 140, 3, 10);
        for (int x = -2; x <= 4; x++) {
            for (int z = -3; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, pos.getY() + 3, z), Blocks.STONE);
            }
        }
        standAt(helper, player, pos);
        Vec3 before = player.position();
        float health = player.getHealth();
        helper.assertFalse(turnInto(player, "waybig"), "Way Big appeared under a low ceiling");
        helper.assertTrue(OmnitrixService.activeDefinition(player).isEmpty(), "transformed anyway");
        helper.assertTrue(player.position().equals(before) && player.getBbHeight() < 2.0F,
                "the refused player was moved or resized");
        helper.assertTrue(player.getHealth() == health, "the refused player was hurt");
        helper.assertTrue(turnInto(player, "blitzwolfer"), "the refusal used up the watch");
        finish(helper);
    }

    /** A form taller than a two-block tunnel would suffocate in it; a small one is fine. */
    public static void tallFormsRefusedInLowTunnel(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 220, 3, 10);
        for (int x = -2; x <= 4; x++) {
            for (int z = -3; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, pos.getY() + 2, z), Blocks.STONE);
            }
        }
        standAt(helper, player, pos);
        helper.assertFalse(turnInto(player, "frankenstrike"), "Frankenstrike fits a low tunnel");
        helper.assertTrue(turnInto(player, "greymatter"), "Grey Matter was refused in a tunnel");
        finish(helper);
    }

    /** Buckets look for their block themselves, so they need the giant's reach too. */
    public static void wayBigReachesGroundWithItems(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 240, 3, 10);
        standAt(helper, player, pos);
        helper.assertTrue(turnInto(player, "waybig"), "Way Big refused in open space");
        player.setXRot(90.0F);
        ItemStack bucket = new ItemStack(Items.WATER_BUCKET);
        player.setItemInHand(InteractionHand.MAIN_HAND, bucket);
        bucket.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        boolean placed = helper.getBlockState(pos).is(Blocks.WATER);
        helper.setBlock(pos, Blocks.AIR);
        helper.assertTrue(placed, "Way Big's bucket did not reach the ground");
        finish(helper);
    }

    public static void wayBigShiftsAwayFromWall(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 160, 4, 10);
        for (int z = -3; z <= 4; z++) {
            for (int up = 0; up < 10; up++) {
                helper.setBlock(new BlockPos(2, pos.getY() + up, z), Blocks.STONE);
            }
        }
        standAt(helper, player, pos);
        double wall = helper.absolutePos(new BlockPos(2, pos.getY(), 1)).getX();
        helper.assertTrue(turnInto(player, "waybig"), "no room found beside a wall");
        helper.assertTrue(player.getBoundingBox().maxX <= wall + 1.0e-6,
                "Way Big stands inside the wall: " + player.getBoundingBox());
        finish(helper);
    }

    public static void wayBigRevertsWhenRoomIsLost(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 180, 3, 10);
        standAt(helper, player, pos);
        helper.assertTrue(turnInto(player, "waybig"), "Way Big refused in open space");
        for (int x = -2; x <= 4; x++) {
            for (int z = -3; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, pos.getY() + 3, z), Blocks.STONE);
            }
        }
        OmnitrixService.tick(player, overworldTime(player));
        helper.assertTrue(OmnitrixService.activeDefinition(player).isEmpty(),
                "a squeezed Way Big did not change back");
        helper.assertTrue(player.getBbHeight() < 2.0F && player.maxUpStep() < GiantForm.STEP_HEIGHT,
                "the change back left the giant's size or step");
        helper.assertTrue(turnInto(player, "blitzwolfer"), "the watch was left recharging");
        finish(helper);
    }

    public static void wayBigSizeAndStepRestored(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = arenaAt(helper, 200, 3, 10);
        standAt(helper, player, pos);
        float step = player.maxUpStep();
        float eye = player.getEyeHeight();
        helper.assertTrue(turnInto(player, "waybig"), "Way Big refused in open space");
        OmnitrixService.tick(player, overworldTime(player));
        helper.assertTrue(player.maxUpStep() >= 1.25F, "Way Big has no taller step");
        helper.assertTrue(player.getBbHeight() > 7.9F && player.getBbWidth() > 2.3F,
                "wrong size: " + player.getBbWidth() + " x " + player.getBbHeight());
        helper.assertTrue(player.getEyeHeight() > 7.0F, "eye height " + player.getEyeHeight());
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        helper.assertTrue(player.maxUpStep() == step, "step not restored: " + player.maxUpStep());
        helper.assertTrue(player.getBbHeight() < 1.9F && player.getBbWidth() < 0.7F,
                "size not restored");
        helper.assertTrue(player.getEyeHeight() == eye, "eye height not restored");
        finish(helper);
    }

    public static void cannonRollMovesPlayerAndHitsMobs(GameTestHelper helper,
            ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, -1, -1, 3, 6, 3);
        transformAtOrigin(helper, player, "cannonbolt");
        AbilityTicker.tick(player);
        helper.assertTrue(player.getAttributeValue(Attributes.ARMOR) >= 8.0,
                "Cannonbolt did not gain armour");
        helper.assertTrue(player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0,
                "Cannonbolt did not gain knockback resistance");
        Zombie zombie = spawn(helper, EntityType.ZOMBIE, new BlockPos(1, 2, 2));
        zombie.setNoAi(true);
        float health = zombie.getHealth();
        helper.assertTrue(OmnitrixService.usePower(player), "Cannon Roll was refused");
        helper.assertTrue(OmnitrixPowerService.isRolling(player), "Cannon Roll did not start");
        Vec3 motion = player.getDeltaMovement();
        helper.assertTrue(motion.horizontalDistance() > 1.0 && motion.z > 0,
                "Cannon Roll did not launch the player forward: " + motion);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        OmnitrixPowerService.tick(player, now + 1);
        helper.assertTrue(zombie.getHealth() < health, "Cannon Roll did not hurt the mob");
        helper.assertTrue(zombie.getDeltaMovement().z > 0,
                "Cannon Roll did not knock the mob back");
        OmnitrixPowerService.tick(player, now + OmnitrixPowerService.ROLL_TICKS);
        helper.assertFalse(OmnitrixPowerService.isRolling(player), "Cannon Roll never ended");
        helper.assertFalse(OmnitrixService.usePower(player),
                "Cannon Roll cooldown allowed a second immediate use");
        AbilityTicker.forget(player);
        finish(helper);
    }

    public static void cannonRollStopsAtWall(GameTestHelper helper, ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, -1, -1, 3, 4, 4);
        for (int y = 2; y <= 5; y++) {
            for (int x = -1; x <= 3; x++) {
                helper.setBlock(new BlockPos(x, y, 3), Blocks.STONE);
            }
        }
        transformAtOrigin(helper, player, "cannonbolt");
        helper.assertTrue(OmnitrixService.usePower(player), "Cannon Roll was refused");
        long now = player.serverLevel().getServer().overworld().getGameTime();
        OmnitrixPowerService.tick(player, now + 1);
        helper.assertTrue(OmnitrixPowerService.isRolling(player),
                "Cannon Roll stopped with open space ahead");
        player.setPos(player.getX(), player.getY(), player.getZ() + 0.6);
        // setPos rebuilds the vanilla hitbox; the service tick puts the Cannonbolt one back, as
        // it does every tick in game
        OmnitrixService.tick(player, now + 2);
        OmnitrixPowerService.tick(player, now + 3);
        helper.assertFalse(OmnitrixPowerService.isRolling(player),
                "Cannon Roll did not stop at the wall: box=" + player.getBoundingBox() + " wall="
                        + helper.absolutePos(new BlockPos(1, 2, 3)));
        helper.assertTrue(player.getDeltaMovement().horizontalDistance() < 0.3,
                "the player kept their speed after hitting the wall");
        finish(helper);
    }

    public static void vineGrabPullsMobCloser(GameTestHelper helper, ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, 0, 0, 2, 8, 3);
        transformAtOrigin(helper, player, "wildvine");
        Zombie zombie = spawn(helper, EntityType.ZOMBIE, new BlockPos(1, 2, 7));
        lookAtCentreOf(player, zombie);
        double before = zombie.distanceTo(player);
        helper.assertTrue(OmnitrixService.usePower(player), "Vine Grab found no target");
        Vec3 toPlayer = player.position().subtract(zombie.position()).multiply(1, 0, 1).normalize();
        helper.assertTrue(zombie.getDeltaMovement().multiply(1, 0, 1).dot(toPlayer) > 0.3,
                "Vine Grab did not pull the mob toward the player");
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(zombie.distanceTo(player) < before - 1.0,
                    "the mob was not pulled closer: " + before + " -> "
                            + zombie.distanceTo(player));
            finish(helper);
        });
    }

    public static void vineGrabPullsPlayerToBlock(GameTestHelper helper, ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, 0, 0, 2, 8, 4);
        transformAtOrigin(helper, player, "wildvine");
        BlockPos anchor = new BlockPos(1, 5, 8);
        helper.setBlock(anchor, Blocks.STONE);
        Vec3 centre = Vec3.atCenterOf(helper.absolutePos(anchor));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, centre);
        helper.assertTrue(OmnitrixService.usePower(player), "Vine Grab found no block");
        Vec3 toward = centre.subtract(player.getEyePosition()).normalize();
        helper.assertTrue(player.getDeltaMovement().dot(toward) > 0.5,
                "Vine Grab did not pull the player toward the block: " + player.getDeltaMovement());
        finish(helper);
    }

    public static void vineGrabWithNothingInRangeKeepsCooldown(GameTestHelper helper,
            ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, 1, 1, 1, 1, 20);
        transformAtOrigin(helper, player, "wildvine");
        player.setXRot(-90.0F);
        helper.assertFalse(OmnitrixService.usePower(player), "Vine Grab fired at the sky");
        helper.assertTrue(OmnitrixPowerService.cooldownUntil(player) == 0,
                "a missed Vine Grab started the cooldown");
        finish(helper);
    }

    public static void dittoSplitSpawnsClonesThatExpire(GameTestHelper helper,
            ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, -1, -1, 7, 8, 3);
        transformAtOrigin(helper, player, "ditto");
        helper.assertTrue(
                net.minecraft.world.entity.ai.attributes.DefaultAttributes
                    .hasSupplier(EntityTypesInit.DITTO_CLONE.get()),
                "Ditto clones have no registered attributes");
        helper.assertTrue(DittoCloneEntity.LIFETIME_TICKS == 300, "clones should live 15 seconds");
        // an Endermite only hunts players, so other tests' mobs can't steal its target
        var hostile = spawn(helper, EntityType.ENDERMITE, new BlockPos(1, 2, 6));
        hostile.setNoAi(true);
        hostile.setTarget(player);
        // a bystander that isn't after anyone must be left alone
        var bystander = spawn(helper, EntityType.ZOMBIE, new BlockPos(5, 2, 6));
        bystander.setNoAi(true);
        helper.assertTrue(OmnitrixService.usePower(player), "Ditto split was refused");
        List<DittoCloneEntity> clones = helper.getLevel()
            .getEntitiesOfClass(DittoCloneEntity.class, player.getBoundingBox().inflate(8),
                    clone -> player.getUUID().equals(clone.getOwnerUUID()));
        helper.assertTrue(clones.size() == 2, "expected two clones, found " + clones.size());
        for (DittoCloneEntity clone : clones) {
            helper.assertTrue(clone.remainingTicks() == DittoCloneEntity.LIFETIME_TICKS,
                    "a fresh clone did not have its full lifetime");
            helper.assertTrue(clone.isAlliedTo(player), "a clone is not allied to its owner");
        }
        helper.startSequence().thenIdle(15).thenExecute(() -> {
            helper.assertTrue(hostile.getTarget() instanceof DittoCloneEntity,
                    "the hostile mob did not switch to a clone: " + hostile.getTarget());
            helper.assertTrue(bystander.getTarget() == null,
                    "a clone provoked a mob that was not hunting anyone");
            clones.forEach(clone -> clone.setRemainingTicks(3));
        }).thenIdle(10).thenExecute(() -> {
            helper.assertTrue(clones.stream().allMatch(DittoCloneEntity::isRemoved),
                    "the clones did not expire: " + clones.stream()
                        .map(clone -> clone.blockPosition() + " ticks=" + clone.tickCount + " left="
                                + clone.remainingTicks() + " removed=" + clone.isRemoved()
                                + " ticking="
                                + helper.getLevel().isPositionEntityTicking(clone.blockPosition()))
                        .toList() + ", test at " + helper.absolutePos(BlockPos.ZERO));
        }).thenExecute(() -> finish(helper)).thenSucceed();
    }

    public static void eyeBeamDamagesAndIgnitesTarget(GameTestHelper helper, ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, 0, 0, 2, 8, 3);
        transformAtOrigin(helper, player, "eyeguy");
        AbilityTicker.tick(player);
        helper.assertTrue(player.hasEffect(MobEffects.NIGHT_VISION),
                "Eye Guy did not gain night vision");
        var golem = spawn(helper, EntityType.POLAR_BEAR, new BlockPos(1, 2, 7));
        golem.setNoAi(true);
        lookAtCentreOf(player, golem);
        float health = golem.getHealth();
        helper.assertTrue(OmnitrixService.usePower(player), "Eye Beam was refused");
        helper.assertTrue(golem.getHealth() < health, "Eye Beam did no damage");
        helper.assertTrue(golem.isOnFire(), "Eye Beam did not set the target on fire");
        AbilityTicker.forget(player);
        finish(helper);
    }

    public static void vineGrabRefusesBossesAndOwnClones(GameTestHelper helper,
            ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, -1, 0, 3, 9, 4);
        transformAtOrigin(helper, player, "wildvine");
        var vilgax = spawn(helper, EntityTypesInit.VILGAX_ENTITY.get(), new BlockPos(1, 2, 7));
        vilgax.setNoAi(true);
        lookAtCentreOf(player, vilgax);
        helper.assertFalse(OmnitrixService.usePower(player), "Vine Grab pulled a boss");
        helper.assertTrue(Math.abs(vilgax.getDeltaMovement().z) < 1.0e-6,
                "a full-knockback-resistance mob was pulled: " + vilgax.getDeltaMovement());
        helper.assertTrue(OmnitrixPowerService.cooldownUntil(player) == 0,
                "a refused Vine Grab started the cooldown");
        vilgax.discard();

        DittoCloneEntity clone =
                spawn(helper, EntityTypesInit.DITTO_CLONE.get(), new BlockPos(1, 2, 7));
        clone.setNoAi(true);
        clone.setOwner(player.getUUID());
        lookAtCentreOf(player, clone);
        // the ray passes through the clone (it may still grapple the floor behind it)
        OmnitrixService.usePower(player);
        helper.assertTrue(Math.abs(clone.getDeltaMovement().z) < 1.0e-6,
                "the owner's clone was pulled: " + clone.getDeltaMovement());
        finish(helper);
    }

    public static void vineGrabIgnoresGrassInTheWay(GameTestHelper helper, ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, 0, 0, 2, 8, 3);
        transformAtOrigin(helper, player, "wildvine");
        helper.setBlock(new BlockPos(1, 2, 3), Blocks.TALL_GRASS);
        Zombie zombie = spawn(helper, EntityType.ZOMBIE, new BlockPos(1, 2, 7));
        zombie.setNoAi(true);
        lookAtCentreOf(player, zombie);
        helper.assertTrue(OmnitrixService.usePower(player),
                "grass in the way blocked the Vine Grab");
        helper.assertTrue(zombie.getDeltaMovement().z < -0.3,
                "the mob was not pulled past the grass");
        finish(helper);
    }

    public static void cannonRollEndsOnRevert(GameTestHelper helper, ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, -1, -1, 3, 5, 3);
        transformAtOrigin(helper, player, "cannonbolt");
        helper.assertTrue(OmnitrixService.usePower(player), "Cannon Roll was refused");
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        helper.assertFalse(OmnitrixPowerService.isRolling(player), "the roll outlived the form");
        player.setDeltaMovement(Vec3.ZERO);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        OmnitrixPowerService.tick(player, now + 1);
        helper.assertTrue(player.getDeltaMovement().horizontalDistance() < 1.0e-6,
                "the roll still moved a reverted player: " + player.getDeltaMovement());
        finish(helper);
    }

    public static void cannonRollEndsWhenPowerIsGone(GameTestHelper helper, ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, -1, -1, 3, 5, 3);
        transformAtOrigin(helper, player, "cannonbolt");
        helper.assertTrue(OmnitrixService.usePower(player), "Cannon Roll was refused");
        // change form without going through revert()
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("xlr8")),
                "could not switch form");
        player.setDeltaMovement(Vec3.ZERO);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        OmnitrixPowerService.tick(player, now + 1);
        helper.assertFalse(OmnitrixPowerService.isRolling(player),
                "the roll survived a form change");
        helper.assertTrue(player.getDeltaMovement().horizontalDistance() < 0.2,
                "the roll kept driving a player in another form");
        finish(helper);
    }

    public static void cannonRollClimbsSlabs(GameTestHelper helper, ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, -1, -1, 3, 5, 3);
        helper.setBlock(new BlockPos(1, 2, 3),
                Blocks.STONE_SLAB.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.SlabBlock.TYPE,
                            net.minecraft.world.level.block.state.properties.SlabType.BOTTOM));
        transformAtOrigin(helper, player, "cannonbolt");
        helper.assertTrue(OmnitrixService.usePower(player), "Cannon Roll was refused");
        long now = player.serverLevel().getServer().overworld().getGameTime();
        player.setPos(player.getX(), player.getY(), player.getZ() + 0.9);
        OmnitrixService.tick(player, now + 1);
        helper.assertTrue(OmnitrixPowerService.isRolling(player),
                "a slab the player can step onto stopped the roll");
        finish(helper);
    }

    public static void eyeBeamSkipsOwnersClone(GameTestHelper helper, ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, 0, 0, 2, 6, 3);
        transformAtOrigin(helper, player, "eyeguy");
        DittoCloneEntity clone =
                spawn(helper, EntityTypesInit.DITTO_CLONE.get(), new BlockPos(1, 2, 5));
        clone.setNoAi(true);
        clone.setOwner(player.getUUID());
        lookAtCentreOf(player, clone);
        float health = clone.getHealth();
        OmnitrixService.usePower(player);
        helper.assertTrue(clone.getHealth() == health, "Eye Beam damaged the owner's clone");
        helper.assertFalse(clone.isOnFire(), "Eye Beam ignited the owner's clone");
        finish(helper);
    }

    public static void eyeBeamIsBlockedByWalls(GameTestHelper helper, ServerPlayer player) {
        testFloor(helper);
        prepareArena(helper, -1, 0, 3, 8, 6);
        for (int y = 2; y <= 7; y++) {
            for (int x = -1; x <= 3; x++) {
                helper.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
            }
        }
        transformAtOrigin(helper, player, "eyeguy");
        var golem = spawn(helper, EntityType.POLAR_BEAR, new BlockPos(1, 2, 7));
        golem.setNoAi(true);
        lookAtCentreOf(player, golem);
        float health = golem.getHealth();
        helper.assertTrue(OmnitrixService.usePower(player), "Eye Beam was refused");
        helper.assertTrue(golem.getHealth() == health, "Eye Beam went through a wall");
        helper.assertFalse(golem.isOnFire(), "Eye Beam ignited a target behind a wall");
        finish(helper);
    }

    public static void armorLayerTexturesExist(GameTestHelper helper) {
        int armorPieces = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof ArmorItem armor)
                    || !"bentenmod".equals(BuiltInRegistries.ITEM.getKey(item).getNamespace())) {
                continue;
            }
            armorPieces++;
            String[] material = armor.getMaterial().getName().split(":", 2);
            String namespace = material.length == 2 ? material[0] : "minecraft";
            String path = material.length == 2 ? material[1] : material[0];
            for (int layer = 1; layer <= 2; layer++) {
                String resource = "assets/" + namespace + "/textures/models/armor/" + path
                        + "_layer_" + layer + ".png";
                helper.assertTrue(
                        GameTestChecks.class.getClassLoader().getResource(resource) != null,
                        "missing armour layer resource " + resource);
            }
        }
        helper.assertTrue(armorPieces > 0, "no mod armour items were registered");
        helper.succeed();
    }

    public static void plumberBoltDealsFixedDamage(GameTestHelper helper, ServerPlayer player) {
        prepareArena(helper, 4, 0, 6, 2, 3);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 1));
        zombie.setNoAi(true);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            zombie.setItemSlot(slot, ItemStack.EMPTY);
        }
        PlumberBoltEntity bolt = new PlumberBoltEntity(helper.getLevel(), player);
        helper.assertTrue(bolt.isNoGravity(), "Plumber Bolt should not have gravity");
        float health = zombie.getHealth();
        bolt.damageTarget(player, zombie);
        helper.assertTrue(
                Math.abs((health - zombie.getHealth()) - PlumberBoltEntity.DAMAGE) < 0.01F,
                "Plumber Bolt should deal exactly six damage");
        helper.succeed();
    }

    public static void nullVoidProjectorOpensPortal(GameTestHelper helper, ServerPlayer player) {
        BlockPos playerFeet = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(playerFeet.getX() + 0.5, playerFeet.getY(), playerFeet.getZ() + 0.5);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        ItemStack projector = new ItemStack(ItemInit.NULL_VOID_PROJECTOR.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, projector);
        InteractionResult result = ItemInit.NULL_VOID_PROJECTOR.get()
            .use(player.level(), player, InteractionHand.MAIN_HAND)
            .getResult();
        helper.assertTrue(result.consumesAction(), "projector did not open a portal");
        NullVoidPortalEntity portal = helper.getLevel()
            .getEntitiesOfClass(NullVoidPortalEntity.class, player.getBoundingBox().inflate(8.0))
            .stream()
            .filter(candidate -> candidate.ownerId().filter(player.getUUID()::equals).isPresent())
            .findFirst()
            .orElse(null);
        helper.assertTrue(portal != null, "projector did not spawn a portal entity");
        helper.assertTrue(projector.getDamageValue() == 1,
                "opening the portal did not cost one durability");
        if (portal != null) {
            Vec3 look = player.getLookAngle();
            Vec3 expected = new Vec3(player.getX() + look.x * 3.0, player.getEyeY() - 1.5,
                    player.getZ() + look.z * 3.0);
            helper.assertTrue(portal.position().distanceTo(expected) < 0.01,
                    "portal did not spawn three blocks in front of the player");
        }
        helper.succeed();
    }

    public static void nullVoidPortalPullsZombie(GameTestHelper helper) {
        prepareArena(helper, 1, 1, 7, 3, 4);
        helper.spawn(EntityTypesInit.NULL_VOID_PORTAL.get(), new BlockPos(2, 2, 2));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(6, 2, 2));
        zombie.setNoAi(true);
        zombie.setDeltaMovement(Vec3.ZERO);
        helper.runAtTickTime(16, () -> {
            helper.assertTrue(zombie.getDeltaMovement().x < -0.02,
                    "nearby zombie was not pulled toward the portal");
            helper.succeed();
        });
    }

    public static void nullVoidPortalResistsBosses(GameTestHelper helper) {
        prepareArena(helper, -1, -1, 7, 7, 4);
        NullVoidPortalEntity portal =
                helper.spawn(EntityTypesInit.NULL_VOID_PORTAL.get(), new BlockPos(2, 2, 2));
        VilgaxEntity vilgax =
                helper.spawn(EntityTypesInit.VILGAX_ENTITY.get(), new BlockPos(6, 2, 2));
        ZsSkayrEntity zsSkayr =
                helper.spawn(EntityTypesInit.ZS_SKAYR_ENTITY.get(), new BlockPos(2, 2, 6));
        PrisonWardenEntity warden =
                helper.spawn(EntityTypesInit.PRISON_WARDEN.get(), new BlockPos(2, 2, 0));
        var kraab = helper.spawn(EntityTypesInit.CRAB_ENTITY.get(), new BlockPos(0, 2, 2));
        net.minecraft.world.entity.Mob[] bosses = {vilgax, zsSkayr, warden, kraab};
        for (net.minecraft.world.entity.Mob boss : bosses) {
            boss.setNoAi(true);
            boss.setDeltaMovement(Vec3.ZERO);
        }
        helper.runAtTickTime(16, () -> {
            assertPushedAwayFromPortal(helper, vilgax, portal, "Vilgax");
            assertPushedAwayFromPortal(helper, zsSkayr, portal, "Zs'Skayr");
            assertPushedAwayFromPortal(helper, warden, portal, "prison warden");
            assertPushedAwayFromPortal(helper, kraab, portal, "Kraab");
            helper.succeed();
        });
    }

    private static void assertPushedAwayFromPortal(GameTestHelper helper,
            net.minecraft.world.entity.Mob boss, NullVoidPortalEntity portal, String name) {
        Vec3 away = boss.position().subtract(portal.position()).multiply(1.0, 0.0, 1.0).normalize();
        helper.assertTrue(boss.getDeltaMovement().dot(away) > 0.02,
                "portal pulled " + name + " in instead of resisting them");
    }

    public static void nullVoidPortalCloses(GameTestHelper helper) {
        NullVoidPortalEntity portal =
                helper.spawn(EntityTypesInit.NULL_VOID_PORTAL.get(), new BlockPos(2, 2, 2));
        helper.runAtTickTime(205, () -> {
            helper.assertTrue(portal.isRemoved(), "portal was still alive after its lifetime");
            helper.succeed();
        });
    }

    public static void bossChatterRespectsCooldown(GameTestHelper helper, ServerPlayer player) {
        VilgaxEntity vilgax =
                helper.spawn(EntityTypesInit.VILGAX_ENTITY.get(), new BlockPos(2, 2, 2));
        vilgax.setNoAi(true);
        player.setPos(vilgax.getX(), vilgax.getY(), vilgax.getZ());
        boolean first = BossChatter.say(vilgax, net.minecraft.ChatFormatting.DARK_RED,
                "dialogue.bentenmod.vilgax.phase_two.1");
        boolean second = BossChatter.say(vilgax, net.minecraft.ChatFormatting.DARK_RED,
                "dialogue.bentenmod.vilgax.phase_two.2");
        helper.assertTrue(first, "boss chatter rejected its first line");
        helper.assertFalse(second, "boss chatter sent two lines inside its cooldown");
        helper.succeed();
    }

    public static void nullVoidLandingUsesNearbySurface(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().getLevel(NullVoidWorldgen.DIMENSION);
        helper.assertTrue(level != null, "Null Void dimension is missing for landing test");
        if (level == null) {
            return;
        }
        BlockPos origin = new BlockPos(32000, 200, 32000);
        BlockPos platform = origin;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                level.setBlock(platform.offset(dx, 0, dz), Blocks.END_STONE.defaultBlockState(), 3);
            }
        }
        BlockPos landing = NullVoidProjectorItem.findSafeLanding(level, origin);
        helper.assertTrue(landing != null, "landing search missed the nearby island surface");
        helper.assertTrue(landing != null && landing.equals(platform.above()),
                "landing search chose the fallback pad instead of the nearby island");
        helper.succeed();
    }

    public static void creativeCanTransformWithoutUnlocking(GameTestHelper helper,
            ServerPlayer player) {
        player.getAbilities().instabuild = true;
        equipWithWatch(player);
        ResourceLocation diamondhead = BenTenMod.getModIdAndName("diamondhead");
        OmnitrixSavedData.PlayerState state =
                OmnitrixSavedData.get(player.serverLevel()).getOrCreate(player);
        helper.assertFalse(state.isUnlocked(diamondhead), "test alien was already unlocked");
        helper.assertTrue(OmnitrixService.transform(player, diamondhead),
                "creative player could not select a locked alien");
        helper.assertFalse(state.isUnlocked(diamondhead),
                "creative selection persisted a permanent unlock");
        helper.assertTrue(OmnitrixService.snapshot(player).unlockedAlienIds().contains(diamondhead),
                "creative dial snapshot did not include every alien");
        helper.succeed();
    }

    public static void timeoutStartsRechargeAndBlocksTransform(GameTestHelper helper,
            ServerPlayer player) {
        equipWithWatch(player);
        ResourceLocation heatblast = BenTenMod.getModIdAndName("heatblast");
        helper.assertTrue(OmnitrixService.transform(player, heatblast),
                "Heatblast transformation failed");
        long expiresAt = OmnitrixService.snapshot(player).expiresAt();
        helper.assertTrue(OmnitrixService.tick(player, expiresAt),
                "timeout did not force a revert");
        OmnitrixSnapshot state = OmnitrixService.snapshot(player);
        helper.assertTrue(state.rechargeUntil() > expiresAt,
                "timeout did not start the recharge window");
        helper.assertFalse(OmnitrixService.transform(player, heatblast),
                "transformation started during recharge");
        helper.succeed();
    }

    public static void manualRevertSkipsRecharge(GameTestHelper helper, ServerPlayer player) {
        equipWithWatch(player);
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "Heatblast transformation failed");
        helper.assertTrue(OmnitrixService.revert(player), "manual revert failed");
        helper.assertTrue(OmnitrixService.snapshot(player).rechargeUntil() == 0,
                "manual revert started a recharge window");
        helper.succeed();
    }

    public static void deathRevertsToHuman(GameTestHelper helper, ServerPlayer player) {
        equipWithWatch(player);
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "Heatblast transformation failed");
        helper.assertTrue(OmnitrixService.onRespawn(player, true).currentAlien() != null,
                "returning from the End reverted the player");
        helper.assertTrue(OmnitrixService.onRespawn(player, false).currentAlien() == null,
                "respawning after death kept the alien form");
        OmnitrixSnapshot respawned = OmnitrixService.snapshot(player);
        helper.assertTrue(respawned.equipped() && !respawned.unlockedAlienIds().isEmpty(),
                "death took the Omnitrix or its aliens, so the dial would not open");
        helper.succeed();
    }

    public static void huntersLeaveCreativePlayersAlone(GameTestHelper helper,
            ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        player.setHealth(player.getMaxHealth());
        player.setGameMode(GameType.SURVIVAL);
        // the two loaders' test worlds differ in whether mobs may spawn
        boolean spawning = level.getDifficulty() != Difficulty.PEACEFUL
                && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
        helper.assertTrue(BountyHunt.isFairGame(player, level) == spawning,
                "hunters do not follow the world's spawn rules for a survival player");
        player.setGameMode(GameType.CREATIVE);
        helper.assertFalse(BountyHunt.isFairGame(player, level), "hunters chase a creative player");
        equipWithWatch(player);
        OmnitrixSavedData data = OmnitrixSavedData.get(level);
        long now = level.getServer().overworld().getGameTime();
        data.rescheduleHunterSpawn(player.getUUID(), now);
        OmnitrixService.tickHunterSpawn(player);
        helper.assertTrue(data.hunterSpawnAt(player.getUUID()) > now,
                "Kraab came for a creative player instead of waiting");
        helper.succeed();
    }

    /** The dial shows ten aliens at a time: the original ten first, whatever order they came in. */
    public static void dialGroupsAliensInTens(GameTestHelper helper) {
        List<ResourceLocation> all = new ArrayList<>(Aliens.DATA.all().keySet());
        ResourceLocation extra = new ResourceLocation("a_data_pack", "custom");
        all.add(extra);
        Collections.shuffle(all, new Random(10));
        List<ResourceLocation> sorted = DialSections.sort(all);
        helper.assertTrue(sorted.size() == all.size() && sorted.containsAll(all),
                "sorting the dial lost an alien");
        helper.assertTrue(
                sorted.subList(0, DialSections.SIZE)
                    .stream()
                    .map(ResourceLocation::getPath)
                    .toList()
                    .equals(DialSections.ORDER.subList(0, DialSections.SIZE)),
                "the first section is not the original ten: " + sorted);
        helper.assertTrue(sorted.get(sorted.size() - 1).equals(extra),
                "an alien from a data pack is not last");
        int[][] cases = {{0, 0, 0}, {1, 1, 1}, {10, 1, 10}, {11, 2, 1}, {18, 2, 8}, {30, 3, 10}};
        for (int[] c : cases) {
            int sections = DialSections.count(c[0]);
            helper.assertTrue(
                    sections == c[1] && DialSections.size(Math.max(0, sections - 1), c[0]) == c[2],
                    c[0] + " aliens made " + sections + " sections");
        }
        helper.assertTrue(DialSections.of(9) == 0 && DialSections.of(10) == 1,
                "the eleventh alien is not in the second section");
        helper.succeed();
    }

    public static void failSafeCancelsLethalHit(GameTestHelper helper, ServerPlayer player) {
        equipWithWatch(player);
        player.setHealth(player.getMaxHealth());
        helper.assertFalse(OmnitrixService.tryFailSafe(player, player.damageSources().generic()),
                "fail-safe fired in human form");
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "Heatblast transformation failed");
        helper.assertFalse(
                OmnitrixService.tryFailSafe(player, player.damageSources().fellOutOfWorld()),
                "fail-safe stopped void damage");
        helper.assertTrue(OmnitrixService.tryFailSafe(player, player.damageSources().generic()),
                "fail-safe did not fire for a transformed player");
        OmnitrixSnapshot state = OmnitrixService.snapshot(player);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        helper.assertTrue(state.currentAlien() == null, "fail-safe kept the alien form");
        helper.assertTrue(
                state.rechargeUntil() - now >= OmnitrixService.FAIL_SAFE_RECHARGE_TICKS - 1,
                "fail-safe did not start the long recharge");
        helper.assertTrue(player.getHealth() == OmnitrixService.FAIL_SAFE_HEALTH,
                "fail-safe did not restore health");
        helper.assertFalse(
                OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "player transformed during the fail-safe recharge");
        helper.assertFalse(OmnitrixService.tryFailSafe(player, player.damageSources().generic()),
                "fail-safe fired twice in one recharge");
        helper.succeed();
    }

    /**
     * Runs the loader's own death hook ({@code allowsDeath} posts Forge's LivingDeathEvent or
     * invokes Fabric's ALLOW_DEATH), so the registration on each loader is covered, plus the Master
     * Control recharge, {@code /kill} and the totem rule.
     */
    public static void failSafeLoaderHook(GameTestHelper helper, ServerPlayer player,
            java.util.function.BiPredicate<ServerPlayer, net.minecraft.world.damagesource.DamageSource> allowsDeath) {
        equipWithWatch(player);
        helper.assertTrue(OmnitrixService.applyMasterControl(player), "Master Control failed");
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "Heatblast transformation failed");
        helper.assertTrue(allowsDeath.test(player, player.damageSources().genericKill()),
                "loader hook cancelled /kill");
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,
                new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
        helper.assertTrue(allowsDeath.test(player, player.damageSources().generic()),
                "fail-safe fired while a totem was held");
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setHealth(0.0F);
        helper.assertFalse(allowsDeath.test(player, player.damageSources().generic()),
                "loader hook did not cancel a transformed player's death");
        OmnitrixSnapshot state = OmnitrixService.snapshot(player);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        helper.assertTrue(state.currentAlien() == null, "loader hook kept the alien form");
        helper.assertTrue(
                player.getHealth() == OmnitrixService.FAIL_SAFE_HEALTH && player.isAlive(),
                "loader hook left the player dead");
        long recharge = state.rechargeUntil() - now;
        helper.assertTrue(
                recharge > 0 && recharge <= OmnitrixService.FAIL_SAFE_MASTER_CONTROL_RECHARGE_TICKS,
                "Master Control fail-safe recharge was not one minute");
        helper.succeed();
    }

    public static void masterControlHasNoRecharge(GameTestHelper helper, ServerPlayer player) {
        equipWithWatch(player);
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "pre-Master Control transformation failed");
        long expiresAt = OmnitrixService.snapshot(player).expiresAt();
        OmnitrixService.tick(player, expiresAt);
        helper.assertTrue(OmnitrixService.snapshot(player).rechargeUntil() > 0,
                "test did not enter recharge");
        helper.assertTrue(OmnitrixService.applyMasterControl(player),
                "Master Control could not be applied");
        helper.assertTrue(OmnitrixService.snapshot(player).rechargeUntil() == 0,
                "Master Control did not clear active recharge");
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "Master Control player could not transform");
        long now = player.serverLevel().getServer().overworld().getGameTime();
        helper.assertFalse(OmnitrixService.tick(player, now + 72_000),
                "Master Control transformation timed out");
        OmnitrixSnapshot state = OmnitrixService.snapshot(player);
        helper.assertTrue(state.timeoutDisabled(), "Master Control did not disable timeout");
        helper.assertTrue(state.currentAlien() != null, "Master Control form was reverted");
        helper.assertTrue(state.rechargeUntil() == 0,
                "Master Control player received a recharge window");
        helper.succeed();
    }

    public static void guideIsGivenOnceOnJoin(GameTestHelper helper, ServerPlayer player) {
        OmnitrixService.onJoin(player);
        helper.assertTrue(guideCount(player) == 1, "first join did not give the field guide");
        OmnitrixService.onJoin(player);
        helper.assertTrue(guideCount(player) == 1, "field guide was given again on join");
        helper.assertTrue(
                OmnitrixSavedData.get(player.serverLevel()).getOrCreate(player).guideGiven(),
                "field guide delivery flag was not saved");
        helper.succeed();
    }

    public static void omnitrixWatchEquipsAndConsumes(GameTestHelper helper, ServerPlayer player) {
        ItemStack watch = new ItemStack(ItemInit.OMNITRIX_WATCH.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, watch);
        ItemInit.OMNITRIX_WATCH.get()
            .use(player.level(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(OmnitrixService.isEquipped(player),
                "watch use did not equip the Omnitrix");
        helper.assertTrue(watch.isEmpty(), "equipping did not consume the watch");
        long scheduledAt =
                OmnitrixSavedData.get(player.serverLevel()).hunterSpawnAt(player.getUUID());
        long now = player.serverLevel().getServer().overworld().getGameTime();
        helper.assertTrue(scheduledAt >= now + 2_400L && scheduledAt <= now + 6_000L,
                "first Omnitrix bind did not schedule a hunter 2–5 minutes later");
        helper.succeed();
    }

    public static void omnitrixSecondUseDoesNotConsume(GameTestHelper helper, ServerPlayer player) {
        equipWithWatch(player);
        ItemStack secondWatch = new ItemStack(ItemInit.OMNITRIX_WATCH.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, secondWatch);
        ItemInit.OMNITRIX_WATCH.get()
            .use(player.level(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(secondWatch.getCount() == 1,
                "second Omnitrix use consumed another watch");
        helper.succeed();
    }

    public static void omnitrixEquippedStateRoundTrips(GameTestHelper helper, ServerPlayer player) {
        equipWithWatch(player);
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        CompoundTag encoded = data.save(new CompoundTag());
        OmnitrixSavedData decoded = OmnitrixSavedData.load(encoded);
        helper.assertTrue(decoded.isEquipped(player.getUUID()),
                "equipped state was lost during SavedData encode/decode");

        CompoundTag legacyPlayer = new CompoundTag();
        legacyPlayer.putUUID("player", player.getUUID());
        ListTag legacyPlayers = new ListTag();
        legacyPlayers.add(legacyPlayer);
        CompoundTag legacySave = new CompoundTag();
        legacySave.put("players", legacyPlayers);
        helper.assertFalse(OmnitrixSavedData.load(legacySave).isEquipped(player.getUUID()),
                "a legacy save without equipped defaulted to true");
        helper.succeed();
    }

    /** Heatblast set: effects and flight while worn, flight removed once a piece comes off. */
    public static void heatblastSetGrantsAndRevokesFlight(GameTestHelper helper,
            ServerPlayer player) {
        reset(player);
        equip(player, ItemInit.HEATBLAST_HELMET, ItemInit.HEATBLAST_CHESTPLATE,
                ItemInit.HEATBLAST_LEGGINGS, ItemInit.HEATBLAST_BOOTS);
        AbilityTicker.tick(player);
        helper.assertTrue(player.hasEffect(MobEffects.FIRE_RESISTANCE), "no fire resistance");
        helper.assertTrue(player.getAbilities().mayfly, "flight not granted");

        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        AbilityTicker.tick(player);
        helper.assertFalse(player.getAbilities().mayfly, "flight not removed with the armour");
        AbilityTicker.forget(player);
        helper.succeed();
    }

    /** Was broken: the old code compared the boots slot with the helmet. */
    public static void fourArmsSetWorks(GameTestHelper helper, ServerPlayer player) {
        reset(player);
        equip(player, ItemInit.FOURARMS_HELMET, ItemInit.FOURARMS_CHESTPLATE,
                ItemInit.FOURARMS_LEGGINGS, ItemInit.FOURARMS_BOOT);
        AbilityTicker.tick(player);
        helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_BOOST),
                "no strength from Four Arms set");
        AbilityTicker.forget(player);
        helper.succeed();
    }

    /** Was broken: a stray semicolon applied the bonus for any single piece. */
    public static void legendaryNeedsFullSet(GameTestHelper helper, ServerPlayer player) {
        reset(player);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ItemInit.HELMET.get()));
        AbilityTicker.tick(player);
        helper.assertFalse(player.hasEffect(MobEffects.DAMAGE_BOOST),
                "legendary bonus from a single piece");
        AbilityTicker.forget(player);
        helper.succeed();
    }

    // ---- advancements (#141) ----

    /** The 42 ids from before the overhaul, which must stay so earned progress survives. */
    private static final String[] OLD_ADVANCEMENT_IDS = {"root", "ascalon", "black_diamond_armour",
            "black_diamond_block", "black_diamond_ingot", "black_diamond_scrap",
            "black_diamond_tools", "copper_block", "copper_ingot", "enchanted_omnitrix_apple",
            "fire_apple", "fire_block", "fire_ingot", "fire_ore", "heatblast_armour",
            "heatblast_sword", "imperium_block", "imperium_ingot", "imperium_ore", "imperium_tools",
            "infinitum_armour", "infinitum_block", "infinitum_ingot", "infinitum_scrap",
            "infinitum_tools", "knight_armour", "legendary_block", "legendary_ingot",
            "legendary_ore", "omnitrix_apple", "omnitrix_block", "omnitrix_ingot", "omnitrix_ore",
            "ruby_apple", "ruby_axe", "ruby_block", "ruby_ingot", "ruby_ore", "speed_block",
            "speed_ingot", "upgraded_imperium_pickaxe", "xlr8_armour"};

    private static final String[] STORY_ADVANCEMENT_IDS = {"story/root", "story/get_omnitrix",
            "story/first_transformation", "story/first_scan", "story/five_aliens",
            "story/all_aliens", "story/haymaker", "story/thunder_clap", "story/cannonbolt_roll",
            "story/fail_safe", "story/defeat_kraab", "story/summon_vilgax", "story/defeat_vilgax",
            "story/enter_null_void", "story/null_void_glider", "story/return_home",
            "story/defeat_zs_skayr", "story/master_control", "story/enter_diagon_rift",
            "story/defeat_diagon", "story/first_mission", "story/all_missions", "story/road_trip",
            "story/read_guide", "story/second_power", "story/way_big",
            "story/defeat_forever_knight", "story/defeat_techadon", "story/defeat_sixsix",
            "story/animo_mutants", "story/prison_vault", "story/missile_away"};

    private static net.minecraft.advancements.Advancement advancement(GameTestHelper helper,
            String path) {
        return helper.getLevel()
            .getServer()
            .getAdvancements()
            .getAdvancement(BenTenMod.getModIdAndName(path));
    }

    static boolean advancementDone(ServerPlayer player, String path) {
        var advancement = player.getServer()
            .getAdvancements()
            .getAdvancement(BenTenMod.getModIdAndName(path));
        return advancement != null
                && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    static void assertAdvancement(GameTestHelper helper, ServerPlayer player, String path) {
        helper.assertTrue(advancement(helper, path) != null, path + " advancement is missing");
        helper.assertTrue(advancementDone(player, path), path + " was not granted");
    }

    /** Both tabs load, every id is present, and the pre-overhaul ids are all still there. */
    public static void advancementTreesLoad(GameTestHelper helper) {
        for (String path : OLD_ADVANCEMENT_IDS) {
            helper.assertTrue(advancement(helper, path) != null,
                    "pre-overhaul advancement " + path + " is gone");
        }
        for (String path : STORY_ADVANCEMENT_IDS) {
            helper.assertTrue(advancement(helper, path) != null,
                    "story advancement " + path + " did not load");
        }
        for (String root : new String[] {"root", "story/root"}) {
            var advancement = advancement(helper, root);
            helper.assertTrue(
                    advancement.getParent() == null && advancement.getDisplay() != null
                            && advancement.getDisplay().getBackground() != null,
                    root + " is not a tab root with a background");
        }
        for (String path : OLD_ADVANCEMENT_IDS) {
            var advancement = advancement(helper, path);
            if (!path.equals("root")) {
                helper.assertTrue(advancement.getParent() != null,
                        path + " lost its parent and became a tab root");
            }
        }
        long total = helper.getLevel()
            .getServer()
            .getAdvancements()
            .getAllAdvancements()
            .stream()
            .filter(a -> a.getId().getNamespace().equals(BenTenMod.MOD_ID)
                    && !a.getId().getPath().startsWith("recipes/"))
            .count();
        helper.assertTrue(total == OLD_ADVANCEMENT_IDS.length + STORY_ADVANCEMENT_IDS.length,
                "expected " + (OLD_ADVANCEMENT_IDS.length + STORY_ADVANCEMENT_IDS.length)
                        + " advancements, found " + total);
        helper.succeed();
    }

    /**
     * The textures of the renderers with a {@code GlowLayer}, every alien's among them, ship a mask
     * of the same size. The mask is added to the screen whatever its alpha, so an unlit texel has
     * to be black, and the texture under a lit one has to leave room for it: black under a fully
     * lit texel.
     */
    public static void glowMasksMatchTheirTextures(GameTestHelper helper) {
        for (String name : new String[] {"diagon_colossus", "diagon_serpent", "diagon_tentacle",
                "esoterica", "forever_knight", "heart_shrine", "lucubra", "mutant_bat",
                "mutant_frog", "null_guardian", "null_void_prisoner", "plumber", "prison_warden",
                "rustbucket", "sixsix", "sixsix_missile", "techadon", "vilgax", "zs_skayr"}) {
            assertGlowMaskMatches(helper, name);
        }
        var shipped = Aliens.DATA.all()
            .keySet()
            .stream()
            .filter(id -> id.getNamespace().equals(BenTenMod.MOD_ID))
            .toList();
        helper.assertTrue(!shipped.isEmpty(), "no aliens are loaded");
        shipped.forEach(id -> assertGlowMaskMatches(helper, "alien/" + id.getPath()));
        helper.succeed();
    }

    private static void assertGlowMaskMatches(GameTestHelper helper, String name) {
        var texture = shippedEntityImage(helper, name);
        var mask = shippedEntityImage(helper, name + "_glowmask");
        helper.assertTrue(
                mask.getWidth() == texture.getWidth() && mask.getHeight() == texture.getHeight(),
                name + "'s glow mask is not the size of its texture");
        int[] under = texture.getRGB(0, 0, texture.getWidth(), texture.getHeight(), null, 0,
                texture.getWidth());
        int[] over = mask.getRGB(0, 0, mask.getWidth(), mask.getHeight(), null, 0, mask.getWidth());
        for (int i = 0; i < over.length; i++) {
            int alpha = over[i] >>> 24;
            helper.assertTrue(brightest(over[i]) <= alpha,
                    name + "'s glow mask has colour brighter than its alpha");
            helper.assertTrue(under[i] >>> 24 == 0 || brightest(under[i]) <= 255 - alpha,
                    name + "'s texture is not dark enough under its glow");
        }
    }

    /** An alien from another mod or a data pack may ship no glow mask: then there is no layer. */
    public static void aTextureWithoutAGlowMaskHasNoGlow(GameTestHelper helper) {
        var texture = new ResourceLocation("otherpack", "textures/entity/alien/plain.png");
        var mask = new ResourceLocation("otherpack", "textures/entity/alien/plain_glowmask.png");
        helper.assertTrue(GlowMasks.find(asked -> java.util.Optional.empty(), texture).isEmpty(),
                "a mask was found where no pack has one");
        var found = GlowMasks
            .find(asked -> asked.equals(mask)
                    ? java.util.Optional.of(new net.minecraft.server.packs.resources.Resource(null,
                            java.io.InputStream::nullInputStream))
                    : java.util.Optional.empty(), texture);
        helper.assertTrue(found.equals(java.util.Optional.of(mask)),
                "the mask beside the texture was not found: " + found);
        helper.succeed();
    }

    private static int brightest(int argb) {
        return Math.max(argb >> 16 & 0xFF, Math.max(argb >> 8 & 0xFF, argb & 0xFF));
    }

    private static java.awt.image.BufferedImage shippedEntityImage(GameTestHelper helper,
            String name) {
        String path = "/assets/bentenmod/textures/entity/" + name + ".png";
        try (var stream = GameTestChecks.class.getResourceAsStream(path)) {
            helper.assertTrue(stream != null, path + " is not on the classpath");
            return javax.imageio.ImageIO.read(stream);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Every advancement has a title and a description in the shipped en_us lang file. */
    public static void advancementsHaveText(GameTestHelper helper) {
        com.google.gson.JsonObject lang;
        try (var stream =
                GameTestChecks.class.getResourceAsStream("/assets/bentenmod/lang/en_us.json")) {
            helper.assertTrue(stream != null, "en_us.json is not on the classpath");
            lang = net.minecraft.util.GsonHelper.parse(
                    new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        var advancements = helper.getLevel().getServer().getAdvancements().getAllAdvancements();
        int checked = 0;
        for (var advancement : advancements) {
            if (!advancement.getId().getNamespace().equals(BenTenMod.MOD_ID)
                    || advancement.getId().getPath().startsWith("recipes/")) {
                continue;
            }
            helper.assertTrue(advancement.getDisplay() != null,
                    advancement.getId() + " has no display");
            for (var component : new net.minecraft.network.chat.Component[] {
                    advancement.getDisplay().getTitle(),
                    advancement.getDisplay().getDescription()}) {
                String key = ((net.minecraft.network.chat.contents.TranslatableContents) component
                    .getContents()).getKey();
                helper.assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(),
                        advancement.getId() + " is missing lang key " + key);
                String text = lang.get(key).getAsString();
                helper.assertTrue(!text.contains("  ") && !text.endsWith(" "),
                        key + " has stray spaces");
                if (key.endsWith(".title")) {
                    int words = text.trim().split("\\s+").length;
                    helper.assertTrue(words >= 1 && words <= 5,
                            key + " should be 2-5 words, got '" + text + "'");
                }
            }
            checked++;
        }
        helper.assertTrue(checked == OLD_ADVANCEMENT_IDS.length + STORY_ADVANCEMENT_IDS.length,
                "checked " + checked + " advancements");
        helper.succeed();
    }

    /** The Omnitrix hooks grant the story advancements they feed. */
    public static void storyAdvancementsFromOmnitrixHooks(GameTestHelper helper,
            ServerPlayer player) {
        equipWithWatch(player);
        ItemStack watch = new ItemStack(ItemInit.OMNITRIX_WATCH.get());
        player.getInventory().add(watch.copy());
        net.minecraft.advancements.CriteriaTriggers.INVENTORY_CHANGED.trigger(player,
                player.getInventory(), watch);
        assertAdvancement(helper, player, "story/get_omnitrix");

        helper.assertFalse(advancementDone(player, "story/first_transformation"),
                "first transformation was granted early");
        Wolf wolf = spawn(helper, EntityType.WOLF, new BlockPos(1, 2, 1));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        OmnitrixInteractions.scanEntity(player, wolf);
        player.setShiftKeyDown(false);
        assertAdvancement(helper, player, "story/first_scan");

        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("fourarms")),
                "Four Arms transformation failed");
        assertAdvancement(helper, player, "story/first_transformation");

        FourArmsMoves.forget(player);
        Zombie zombie = spawn(helper, EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.setNoAi(true);
        var hit = player.damageSources().playerAttack(player);
        for (int i = 0; i < 4; i++) {
            helper.assertFalse(advancementDone(player, "story/haymaker"),
                    "haymaker granted before the fourth hit");
            FourArmsMoves.onHurt(zombie, hit, 4.0F, 1000 + i * 10L);
        }
        assertAdvancement(helper, player, "story/haymaker");

        helper.assertFalse(advancementDone(player, "story/thunder_clap"),
                "thunder clap granted early");
        helper.assertTrue(OmnitrixService.useSecondaryPower(player),
                "Four Arms thunder clap was refused");
        assertAdvancement(helper, player, "story/thunder_clap");

        helper.assertFalse(advancementDone(player, "story/five_aliens"),
                "five aliens granted before they were unlocked");
        helper.assertTrue(OmnitrixService.applyMasterControl(player), "Master Control failed");
        assertAdvancement(helper, player, "story/five_aliens");
        assertAdvancement(helper, player, "story/all_aliens");
        assertAdvancement(helper, player, "story/master_control");

        helper.assertTrue(OmnitrixService.revert(player), "revert failed");
        helper.assertTrue(
                OmnitrixService.transform(player, BenTenMod.getModIdAndName("cannonbolt")),
                "Cannonbolt transformation failed");
        helper.assertFalse(advancementDone(player, "story/cannonbolt_roll"),
                "cannonbolt roll granted early");
        helper.assertTrue(OmnitrixService.usePower(player), "Cannonbolt roll was refused");
        assertAdvancement(helper, player, "story/cannonbolt_roll");
        OmnitrixPowerService.cancelOngoing(player);

        helper.assertTrue(OmnitrixService.revert(player), "revert failed");
        helper.assertTrue(OmnitrixService.transform(player, BenTenMod.getModIdAndName("heatblast")),
                "Heatblast transformation failed");
        helper.assertFalse(advancementDone(player, "story/fail_safe"), "fail-safe granted early");
        helper.assertTrue(OmnitrixService.tryFailSafe(player, player.damageSources().generic()),
                "fail-safe did not fire");
        assertAdvancement(helper, player, "story/fail_safe");
        finish(helper);
    }

    /** Kills a mob through a real player hit so the kill credit and vanilla triggers run. */
    private static void killAs(net.minecraft.world.entity.LivingEntity victim,
            ServerPlayer player) {
        victim.hurt(player.damageSources().playerAttack(player), victim.getMaxHealth() * 10.0F);
        if (victim.isAlive()) {
            victim.setLastHurtByMob(player);
            victim.die(player.damageSources().playerAttack(player));
        }
    }

    /** Boss kills, the beacon, the glider and the Null Void trip grant their advancements. */
    public static void storyAdvancementsFromWorldHooks(GameTestHelper helper, ServerPlayer player,
            boolean nullVoidDimensionLoaded) {
        var kraab = spawn(helper, EntityTypesInit.CRAB_ENTITY.get(), new BlockPos(1, 2, 1));
        helper.assertFalse(advancementDone(player, "story/defeat_kraab"),
                "Kraab kill granted early");
        killAs(kraab, player);
        assertAdvancement(helper, player, "story/defeat_kraab");

        var vilgax = spawn(helper, EntityTypesInit.VILGAX_ENTITY.get(), new BlockPos(1, 2, 1));
        killAs(vilgax, player);
        assertAdvancement(helper, player, "story/defeat_vilgax");

        var zsSkayr = spawn(helper, EntityTypesInit.ZS_SKAYR_ENTITY.get(), new BlockPos(1, 2, 1));
        killAs(zsSkayr, player);
        assertAdvancement(helper, player, "story/defeat_zs_skayr");

        // the beacon: needs solid ground in the Overworld, with room for Vilgax above it
        testFloor(helper);
        prepareArena(helper, 0, 0, 2, 2, 5);
        BlockPos ground = helper.absolutePos(new BlockPos(1, 1, 1));
        ItemStack beacon = new ItemStack(ItemInit.VILGAX_BEACON.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, beacon);
        helper.assertFalse(advancementDone(player, "story/summon_vilgax"), "summon granted early");
        var summon = ItemInit.VILGAX_BEACON.get()
            .useOn(new net.minecraft.world.item.context.UseOnContext(player,
                    net.minecraft.world.InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
        helper.assertTrue(summon.consumesAction(), "Vilgax beacon was refused: " + summon);
        assertAdvancement(helper, player, "story/summon_vilgax");
        helper.getLevel()
            .getEntitiesOfClass(VilgaxEntity.class,
                    new net.minecraft.world.phys.AABB(ground).inflate(8.0))
            .forEach(net.minecraft.world.entity.Entity::discard);

        // the glider: falling with it in hand
        ItemStack glider = new ItemStack(ItemInit.NULL_VOID_GLIDER.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, glider);
        player.setOnGround(false);
        player.setDeltaMovement(0.0, -0.5, 0.0);
        helper.assertFalse(advancementDone(player, "story/null_void_glider"),
                "glider granted early");
        glider.inventoryTick(helper.getLevel(), player, 0, true);
        assertAdvancement(helper, player, "story/null_void_glider");

        // the Null Void trip: the player has to be in the level to change dimension
        BlockPos feet = helper.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0.0F, 0.0F);
        helper.getLevel().addNewPlayer(player);
        helper.assertFalse(advancementDone(player, "story/enter_null_void"),
                "Null Void entry granted early");
        helper.assertFalse(advancementDone(player, "story/return_home"),
                "return home granted early");
        if (nullVoidDimensionLoaded) {
            helper.assertTrue(NullVoidProjectorItem.transferPlayer(player),
                    "could not enter the Null Void");
            assertAdvancement(helper, player, "story/enter_null_void");
            helper.assertTrue(NullVoidProjectorItem.transferPlayer(player),
                    "could not return from the Null Void");
        } else {
            // Fabric's GameTest server doesn't load datapack dimensions, so fire vanilla's
            // trigger the way the teleport does, and return through the no-return-point path
            // (Overworld spawn).
            net.minecraft.advancements.CriteriaTriggers.CHANGED_DIMENSION.trigger(player,
                    net.minecraft.world.level.Level.OVERWORLD, NullVoidWorldgen.DIMENSION);
            assertAdvancement(helper, player, "story/enter_null_void");
            helper.assertTrue(NullVoidProjectorItem.returnPlayer(player,
                    OmnitrixSavedData.get(helper.getLevel())), "could not return home");
        }
        assertAdvancement(helper, player, "story/return_home");
        player.discard();
        finish(helper);
    }

    /**
     * Armour tests need a real server player. Vanilla's mock player doesn't work on Forge, so each
     * loader passes its own fake player (one per test, so tests can't affect each other).
     */
    private static void reset(ServerPlayer player) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        player.removeAllEffects();
        AbilityTicker.forget(player);
    }

    private static ItemStack equipWithWatch(ServerPlayer player) {
        ItemStack watch = new ItemStack(ItemInit.OMNITRIX_WATCH.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, watch);
        ItemInit.OMNITRIX_WATCH.get()
            .use(player.level(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        return watch;
    }

    private static int guideCount(ServerPlayer player) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ItemInit.OMNITRIX_GUIDE.get())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    @SafeVarargs
    private static void equip(ServerPlayer player, RegistryObject<? extends Item>... pieces) {
        EquipmentSlot[] slots =
                {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < pieces.length; i++) {
            player.setItemSlot(slots[i], new ItemStack(pieces[i].get()));
        }
    }

    /** Far from the other tests, like the arena test's platform. */
    private static BlockPos riftTestCentre(GameTestHelper helper) {
        return helper.absolutePos(BlockPos.ZERO).offset(-600, 0, -600).atY(200);
    }

    /**
     * Runs {@code body} once the entities of the far-off arrival platform and exit gate can be
     * found: nobody is near them, so their chunks have to be asked for first.
     */
    private static void onceArrivalLoaded(GameTestHelper helper, ServerLevel level,
            BlockPos arrival, Runnable body) {
        List<BlockPos> spots = List.of(arrival, arrival.south(3));
        // generated here and now: this server does not wait between ticks, so a delay in ticks
        // is no time at all for chunks that load off the server thread
        for (BlockPos pos : spots) {
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(pos), 2, pos);
            ChunkPos.rangeClosed(new ChunkPos(pos), 3)
                .forEach(chunk -> level.getChunk(chunk.x, chunk.z));
        }
        boolean[] ran = {false};
        helper.onEachTick(() -> {
            if (!ran[0] && spots.stream()
                .allMatch(pos -> level.areEntitiesLoaded(ChunkPos.asLong(pos))
                        && level.isPositionEntityTicking(pos))) {
                ran[0] = true;
                body.run();
            }
        });
    }

    private static List<RiftPortalEntity> riftPortals(ServerLevel level, BlockPos around) {
        return level.getEntitiesOfClass(RiftPortalEntity.class,
                new net.minecraft.world.phys.AABB(around).inflate(8.0));
    }

    private static List<ItemEntity> dnaAt(ServerLevel level, BlockPos around) {
        return level.getEntitiesOfClass(ItemEntity.class,
                new net.minecraft.world.phys.AABB(around).inflate(8.0),
                item -> item.getItem().is(ItemInit.CELESTIALSAPIEN_DNA.get()));
    }

    private static int riftKeys(ServerPlayer player) {
        return player.getInventory().countItem(ItemInit.RIFT_KEY.get());
    }

    private static void standOnStone(ServerPlayer player, ServerLevel level, BlockPos feet,
            float yaw, float pitch) {
        level.setBlockAndUpdate(feet.below(), Blocks.STONE.defaultBlockState());
        clearSpace(level, feet, feet.above());
        player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, yaw, pitch);
    }

    private static void assertAt(GameTestHelper helper, ServerPlayer player, ServerLevel level,
            Vec3 spot, String what) {
        helper.assertTrue(player.serverLevel() == level,
                what + ": in " + player.serverLevel().dimension().location());
        helper.assertTrue(player.position().distanceTo(spot) < 0.01,
                what + ": at " + player.position() + ", expected " + spot);
    }

    /**
     * The Nether stands in for the world outside, so the test level can be the rift.
     */
    public static void riftReturnPointKeptUntilLeaving(GameTestHelper helper, ServerPlayer player) {
        ServerLevel arena = helper.getLevel();
        ServerLevel outside = arena.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        helper.assertTrue(outside != null, "the Nether is not loaded");
        BlockPos centre = riftTestCentre(helper);
        onceArrivalLoaded(helper, arena, RiftArena.arrival(centre),
                () -> checkReturnPoint(helper, player, arena, outside, centre));
    }

    private static void checkReturnPoint(GameTestHelper helper, ServerPlayer player,
            ServerLevel arena, ServerLevel outside, BlockPos centre) {
        RiftSavedData data = RiftSavedData.get(arena);
        int fight = data.fightId();
        RiftSavedData.State state = data.state();
        BlockPos feet = new BlockPos(8, 120, 8);
        try {
            arena.addNewPlayer(player);
            player.teleportTo(outside, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5,
                    java.util.Set.of(), 0.0F, 0.0F);
            standOnStone(player, outside, feet, 40.0F, 15.0F);
            Vec3 start = player.position();

            helper.assertTrue(RiftFight.enter(player, arena, centre), "could not enter");
            assertAt(helper, player, arena, Vec3.atBottomCenterOf(RiftArena.arrival(centre)),
                    "not on the arrival platform");
            var point = data.returnPoint(player.getUUID());
            helper.assertTrue(
                    point != null && point.dimension().equals(outside.dimension().location())
                            && new Vec3(point.x(), point.y(), point.z()).equals(start),
                    "the return point was not stored: " + point);

            player.moveTo(player.getX() + 1.0, player.getY(), player.getZ(), 90.0F, 0.0F);
            helper.assertTrue(RiftFight.enter(player, arena, centre), "could not enter twice");
            helper.assertTrue(point.equals(data.returnPoint(player.getUUID())),
                    "entering twice overwrote the return point");

            player.fallDistance = 7.0F;
            helper.assertTrue(RiftFight.leave(player), "could not leave");
            assertAt(helper, player, outside, start, "not back at the return point");
            helper.assertTrue(player.getYRot() == 40.0F && player.getXRot() == 15.0F,
                    "the rotation was not restored");
            helper.assertTrue(player.fallDistance == 0.0F, "fall distance was not reset");
            helper.assertTrue(data.returnPoint(player.getUUID()) == null,
                    "leaving did not forget the return point");
        } finally {
            data.removeReturnPoint(player.getUUID());
            data.setKeyCarrier(player.getUUID(), false);
            data.setFightId(fight);
            data.setState(state);
            player.discard();
            outside.setBlockAndUpdate(feet.below(), Blocks.AIR.defaultBlockState());
            discardArenaEntities(arena, centre);
            clearArena(arena, centre);
        }
        helper.succeed();
    }

    public static void riftLeaveFallsBackSafely(GameTestHelper helper, ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        prepareArena(helper, 0, 0, 2, 2, 3);
        BlockPos respawn = helper.absolutePos(new BlockPos(1, 2, 1));
        RiftSavedData data = RiftSavedData.get(level);
        var gone = new OmnitrixSavedData.ReturnPoint(BenTenMod.getModIdAndName("gone"), 1.0, 70.0,
                1.0, 90.0F, 10.0F);
        level.addNewPlayer(player);

        data.setReturnPoint(player.getUUID(), gone);
        player.setRespawnPosition(net.minecraft.world.level.Level.OVERWORLD, respawn, 0.0F, true,
                false);
        helper.assertTrue(RiftFight.leave(player), "could not leave with a missing dimension");
        helper.assertTrue(player.serverLevel() == level && player.blockPosition().equals(respawn),
                "not at the respawn point: " + player.position());
        helper.assertTrue(data.returnPoint(player.getUUID()) == null,
                "the dead return point was kept");

        data.setReturnPoint(player.getUUID(), gone);
        player.setRespawnPosition(net.minecraft.world.level.Level.OVERWORLD, null, 0.0F, false,
                false);
        helper.assertTrue(RiftFight.leave(player), "could not leave without a respawn point");
        ServerLevel overworld = level.getServer().overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        helper.assertTrue(
                player.serverLevel() == overworld && player.getBlockX() == spawn.getX()
                        && player.getBlockZ() == spawn.getZ(),
                "not at the world spawn: " + player.position());
        helper.assertTrue(overworld.noCollision(player), "landed inside blocks");
        player.discard();
        helper.succeed();
    }

    public static void riftFightIdsGoStale(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RiftSavedData data = RiftSavedData.get(level);
        int fight = data.fightId();
        data.setFightId(5);
        helper.assertFalse(RiftFight.isStale(level, 0), "0 means no fight and is never stale");
        helper.assertFalse(RiftFight.isStale(level, 5), "the current fight is stale");
        helper.assertTrue(RiftFight.isStale(level, 4), "an old fight is not stale");
        data.setFightId(fight);
        helper.succeed();
    }

    public static void riftUnpaidLootPaidOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = riftTestCentre(helper);
        BlockPos arrival = RiftArena.arrival(centre);
        onceArrivalLoaded(helper, level, arrival, () -> checkUnpaidLoot(helper, level, centre));
    }

    private static void checkUnpaidLoot(GameTestHelper helper, ServerLevel level, BlockPos centre) {
        BlockPos arrival = RiftArena.arrival(centre);
        RiftSavedData data = RiftSavedData.get(level);
        int fight = data.fightId();
        RiftSavedData.State state = data.state();
        int unpaid = data.unpaidLoot();
        try {
            data.setUnpaidLoot(70);
            RiftFight.startFight(level, centre);
            var loot = dnaAt(level, arrival);
            int paid = loot.stream().mapToInt(item -> item.getItem().getCount()).sum();
            helper.assertTrue(paid == 70, "paid " + paid + " of 70 DNA");
            helper.assertTrue(loot.stream().allMatch(item -> item.getAge() == -32768),
                    "the owed DNA can despawn");
            helper.assertTrue(data.unpaidLoot() == 0, "the loot is still owed");
            helper.assertFalse(data.isDirty(), "a new fight was not saved");
            helper.assertTrue(data.fightId() == fight + 1, "the fight id was not raised");
            helper.assertTrue(data.state() == RiftSavedData.State.ACTIVE, "no active fight");
            loot.forEach(ItemEntity::discard);

            RiftFight.startFight(level, centre);
            helper.assertTrue(dnaAt(level, arrival).isEmpty(), "the loot was paid twice");
            RiftFight.spawnFight(level, centre, data.fightId());
            var gates = riftPortals(level, arrival);
            helper.assertTrue(gates.size() == 1 && gates.get(0).isExitGate(),
                    "expected one exit gate, found " + gates.size());
            net.minecraft.world.phys.AABB landing = EntityType.PLAYER.getDimensions()
                .makeBoundingBox(Vec3.atBottomCenterOf(arrival));
            helper.assertFalse(gates.get(0).getBoundingBox().intersects(landing),
                    "players arrive inside the exit gate");
        } finally {
            data.setFightId(fight);
            data.setState(state);
            data.setUnpaidLoot(unpaid);
            discardArenaEntities(level, centre);
            clearArena(level, centre);
        }
        helper.succeed();
    }

    /** The debt is only let go once the loot is stored, also where nothing has loaded yet. */
    public static void riftOwedLootIsStoredFirst(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // a centre no other test goes near
        BlockPos centre = riftTestCentre(helper).offset(-600, 0, 0);
        long arrivalChunk = ChunkPos.asLong(RiftArena.arrival(centre));
        helper.assertFalse(level.areEntitiesLoaded(arrivalChunk), "the chunk had already loaded");
        RiftSavedData data = RiftSavedData.get(level);
        int fight = data.fightId();
        RiftSavedData.State state = data.state();
        int unpaid = data.unpaidLoot();
        try {
            data.setUnpaidLoot(2);
            RiftFight.startFight(level, centre);
            helper.assertTrue(data.unpaidLoot() == 0, "the loot is still owed");
            helper.assertTrue(level.areEntitiesLoaded(arrivalChunk),
                    "the loot's chunk was not waited for, so it was not saved");
        } finally {
            data.setFightId(fight);
            data.setState(state);
            data.setUnpaidLoot(unpaid);
            discardArenaEntities(level, centre);
            clearArena(level, centre);
        }
        helper.succeed();
    }

    public static void riftKeyComesBackAfterRiftDeath(GameTestHelper helper, ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        player.moveTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
        BlockPos centre = player.blockPosition();
        RiftSavedData data = RiftSavedData.get(level);
        var inRift = java.util.Optional
            .of(net.minecraft.core.GlobalPos.of(RiftWorldgen.DIMENSION, RiftArena.CENTRE));
        var elsewhere = java.util.Optional.of(net.minecraft.core.GlobalPos
            .of(net.minecraft.world.level.Level.OVERWORLD, BlockPos.ZERO));
        ItemStack key = new ItemStack(ItemInit.RIFT_KEY.get());

        RiftFight.tick(player, level, centre);
        player.setLastDeathLocation(inRift);
        OmnitrixService.onRespawn(player, false);
        helper.assertTrue(riftKeys(player) == 0, "a key for somebody who never carried one");

        player.getInventory().add(key.copy());
        RiftFight.tick(player, level, centre);
        player.getInventory().clearContent();
        OmnitrixService.onRespawn(player, true);
        helper.assertTrue(riftKeys(player) == 0, "a key on a return from the End");
        OmnitrixService.onRespawn(player, false);
        helper.assertTrue(riftKeys(player) == 1, "the key did not come back");
        OmnitrixService.onRespawn(player, false);
        helper.assertTrue(riftKeys(player) == 1, "one death gave two keys");

        // keepInventory: the key is still there
        RiftFight.tick(player, level, centre);
        OmnitrixService.onRespawn(player, false);
        helper.assertTrue(riftKeys(player) == 1, "keepInventory duplicated the key");

        var home = new OmnitrixSavedData.ReturnPoint(level.dimension().location(), 1.0, 70.0, 1.0,
                0.0F, 0.0F);
        data.setReturnPoint(player.getUUID(), home);
        RiftFight.tick(player, level, centre);
        player.getInventory().clearContent();
        player.setLastDeathLocation(elsewhere);
        OmnitrixService.onRespawn(player, false);
        helper.assertTrue(riftKeys(player) == 0, "a key for a death outside the rift");
        helper.assertTrue(home.equals(data.returnPoint(player.getUUID())),
                "a death outside the rift forgot the return point");
        player.setLastDeathLocation(inRift);
        data.setKeyCarrier(player.getUUID(), false);
        OmnitrixService.onRespawn(player, false);
        helper.assertTrue(data.returnPoint(player.getUUID()) == null,
                "a death in the rift kept the return point");

        ItemStack renamed = key.copy();
        renamed.setHoverName(net.minecraft.network.chat.Component.literal("Way in"));
        java.util.Map<String, Runnable> places = java.util.Map.of("renamed",
                () -> player.getInventory().add(renamed.copy()), "in the crafting grid",
                () -> player.inventoryMenu.getCraftSlots().setItem(3, key.copy()), "on the cursor",
                () -> player.containerMenu.setCarried(key.copy()));
        places.forEach((where, place) -> {
            place.run();
            RiftFight.tick(player, level, centre);
            player.getInventory().clearContent();
            player.inventoryMenu.getCraftSlots().clearContent();
            player.containerMenu.setCarried(ItemStack.EMPTY);
            OmnitrixService.onRespawn(player, false);
            helper.assertTrue(riftKeys(player) == 1, "a key " + where + " was not given back");
            player.getInventory().clearContent();
        });
        data.setKeyCarrier(player.getUUID(), false);
        helper.succeed();
    }

    public static void riftKeyOpensOnePortal(GameTestHelper helper, ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        prepareArena(helper, -1, -1, 3, 6, 4);
        Vec3 start = helper.absoluteVec(new Vec3(1.5, 2.0, 0.5));
        player.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
        level.addNewPlayer(player);
        ItemStack key = new ItemStack(ItemInit.RIFT_KEY.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        var item = ItemInit.RIFT_KEY.get();

        helper.assertTrue(
                item.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "the key opened nothing");
        var portals = riftPortals(level, player.blockPosition());
        helper.assertTrue(portals.size() == 1 && portals.get(0).isOpenFor(player.getUUID()),
                "expected one portal, found " + portals.size());
        double ahead = portals.get(0).getZ() - player.getZ();
        helper.assertTrue(ahead >= 2.0 && ahead <= 3.0, "the portal is " + ahead + " blocks ahead");
        helper.assertTrue(key.getCount() == 1, "the key was consumed");
        helper.assertTrue(player.getCooldowns().isOnCooldown(item), "no cooldown");

        player.getCooldowns().removeCooldown(item);
        helper.assertFalse(
                item.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "a second portal opened while the first was still open");
        portals.get(0).discard();

        for (int x = 0; x <= 2; x++) {
            for (int y = 2; y <= 5; y++) {
                helper.setBlock(new BlockPos(x, y, 1), Blocks.STONE);
            }
        }
        helper.assertFalse(
                item.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "a portal opened through a wall");
        helper.assertTrue(riftPortals(level, player.blockPosition()).isEmpty(),
                "a portal appeared with no room");
        player.discard();
        helper.succeed();
    }

    /** A plain server player: unlike the loaders' fake players, it can be ticked. */
    static ServerPlayer tickablePlayer(GameTestHelper helper, String name, List<Packet<?>> sent) {
        return tickablePlayer(helper, new GameProfile(UUID.randomUUID(), name), sent);
    }

    /** A given profile, as a player has again once he respawns. */
    static ServerPlayer tickablePlayer(GameTestHelper helper, GameProfile profile,
            List<Packet<?>> sent) {
        var server = helper.getLevel().getServer();
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), profile);
        // a kick goes straight to the connection, past the listener
        var connection = new net.minecraft.network.Connection(
                net.minecraft.network.protocol.PacketFlow.CLIENTBOUND) {
            @Override
            public void send(Packet<?> packet, net.minecraft.network.PacketSendListener listener) {
                sent.add(packet);
            }
        };
        new net.minecraft.server.network.ServerGamePacketListenerImpl(server, connection, player) {
            // chat goes this way, and send(Packet) ends up here too
            @Override
            public void send(Packet<?> packet, net.minecraft.network.PacketSendListener listener) {
                sent.add(packet);
            }
        };
        // the tests put it in the level, where a failed one would leave it
        atEnd(helper, () -> {
            OmnitrixPowerService.forget(player);
            if (!player.isRemoved()) {
                helper.getLevel()
                    .removePlayerImmediately(player,
                            net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
        });
        return player;
    }

    /**
     * Runs when the test ends, passed or failed. A failed test never reaches its own clean up, and
     * what it leaves behind fails the tests after it.
     */
    static void atEnd(GameTestHelper helper, Runnable cleanUp) {
        testInfo(helper).addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {}

            @Override
            public void testPassed(GameTestInfo info) {
                cleanUp.run();
            }

            @Override
            public void testFailed(GameTestInfo info) {
                cleanUp.run();
            }
        });
    }

    /** The helper keeps it to itself, in a field each loader names differently. */
    private static GameTestInfo testInfo(GameTestHelper helper) {
        for (Field field : GameTestHelper.class.getDeclaredFields()) {
            if (field.getType() == GameTestInfo.class) {
                try {
                    field.setAccessible(true);
                    return (GameTestInfo) field.get(helper);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        throw new IllegalStateException("a test helper with no test");
    }

    /** Test players are not ticked by the server, so their portal delay would never run down. */
    private static void tickInPlace(ServerPlayer player, Vec3 spot) {
        player.doTick();
        player.moveTo(spot.x, spot.y, spot.z);
        player.setDeltaMovement(Vec3.ZERO);
    }

    public static void riftPortalTakesPlayersNotMobs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        prepareArena(helper, 0, 0, 7, 4, 4);
        List<UUID> travelled = new ArrayList<>();
        // records the trip instead of making it: Fabric's test server has no rift to send to
        RiftPortalEntity portal = new RiftPortalEntity(EntityTypesInit.RIFT_PORTAL.get(), level) {
            @Override
            protected void travel(ServerPlayer traveller) {
                travelled.add(traveller.getUUID());
            }
        };
        ServerPlayer owner = tickablePlayer(helper, "riftOwner", new ArrayList<>());
        ServerPlayer second = tickablePlayer(helper, "riftSecond", new ArrayList<>());
        portal.open(owner.getUUID());
        portal.setPos(helper.absoluteVec(new Vec3(2.5, 2.0, 2.5)));
        level.addFreshEntity(portal);
        Vec3 inside = portal.position();
        Vec3 outside = helper.absoluteVec(new Vec3(6.5, 2.0, 2.5));
        Vec3[] ownerSpot = {inside};
        for (ServerPlayer player : List.of(owner, second)) {
            player.moveTo(inside);
            level.addNewPlayer(player);
        }
        helper.onEachTick(() -> {
            tickInPlace(owner, ownerSpot[0]);
            tickInPlace(second, inside);
        });
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        zombie.setNoAi(true);
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(
                    travelled.size() == 2 && travelled.contains(owner.getUUID())
                            && travelled.contains(second.getUUID()),
                    "both players should travel once each, standing still: " + travelled);
            helper.assertTrue(!zombie.isRemoved() && !zombie.isOnPortalCooldown(),
                    "the portal took a mob");
            ownerSpot[0] = outside;
        });
        helper.runAtTickTime(125, () -> ownerSpot[0] = inside);
        helper.runAtTickTime(135, () -> {
            helper.assertTrue(
                    java.util.Collections.frequency(travelled, owner.getUUID()) == 2
                            && travelled.size() == 3,
                    "stepping out and back in should travel again: " + travelled + ", health "
                            + owner.getHealth() + ", at " + owner.position() + ", portal at "
                            + portal.position() + " removed=" + portal.isRemoved() + ", cooldown="
                            + owner.isOnPortalCooldown());
            zombie.discard();
            portal.discard();
            owner.discard();
            second.discard();
            helper.succeed();
        });
    }

    public static void riftPortalCloses(GameTestHelper helper) {
        RiftPortalEntity portal =
                helper.spawn(EntityTypesInit.RIFT_PORTAL.get(), new BlockPos(2, 2, 2));
        portal.open(UUID.randomUUID());
        helper.runAtTickTime(190,
                () -> helper.assertFalse(portal.isRemoved(), "the portal closed early"));
        helper.runAtTickTime(205, () -> {
            helper.assertTrue(portal.isRemoved(), "the portal was still open after 10 seconds");
            helper.succeed();
        });
    }

    public static void riftOldExitGateRemovesItself(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RiftSavedData data = RiftSavedData.get(level);
        int fight = data.fightId();
        data.setFightId(7);
        RiftPortalEntity old =
                helper.spawn(EntityTypesInit.RIFT_PORTAL.get(), new BlockPos(1, 2, 1));
        old.makeExitGate(6);
        RiftPortalEntity current =
                helper.spawn(EntityTypesInit.RIFT_PORTAL.get(), new BlockPos(5, 2, 1));
        current.makeExitGate(7);
        helper.runAtTickTime(5, () -> {
            helper.assertTrue(old.isRemoved(), "the old exit gate is still there");
            helper.assertFalse(current.isRemoved(), "the current exit gate removed itself");
            data.setFightId(8);
        });
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(current.isRemoved(), "the exit gate outlived its fight");
            data.setFightId(fight);
            helper.succeed();
        });
    }

    /** Forge only: needs the rift dimension. */
    public static void riftTravelRoundTrip(GameTestHelper helper, ServerPlayer player,
            ServerPlayer second) {
        ServerLevel overworld = helper.getLevel();
        ServerLevel rift = overworld.getServer().getLevel(RiftWorldgen.DIMENSION);
        helper.assertTrue(rift != null, "the Diagon rift is not loaded");
        RiftSavedData data = RiftSavedData.get(overworld);
        RiftSavedData.State state = data.state();
        // clear of the ids of fights other tests left in the rift
        int fight = data.fightId() + 100;
        data.setFightId(fight);
        // the boss is real here: the players must outlast him
        player.setInvulnerable(true);
        second.setInvulnerable(true);
        BlockPos arrival = RiftArena.arrival(RiftArena.CENTRE);
        Vec3 landing = Vec3.atBottomCenterOf(arrival);
        BlockPos marker = RiftArena.CENTRE.offset(10, -1, 0);
        var item = ItemInit.RIFT_KEY.get();

        prepareArena(helper, -1, -1, 3, 6, 4);
        // the arrival spot and the exit gate by it, far from anyone until the player lands there
        awaitTicking(helper, rift, arrival, arrival.south(3));
        BlockPos feet = helper.absolutePos(new BlockPos(1, 2, 0));
        standOnStone(player, overworld, feet, 0.0F, 10.0F);
        player.setGameMode(GameType.SURVIVAL);
        overworld.addNewPlayer(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        helper.assertTrue(
                item.use(overworld, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "the key opened nothing");
        RiftPortalEntity way = riftPortals(overworld, feet).get(0);
        player.moveTo(way.getX(), way.getY(), way.getZ(), 35.0F, 10.0F);
        Vec3 origin = player.position();
        boolean[] standing = {false};
        helper.onEachTick(() -> {
            if (standing[0]) {
                tickInPlace(player, origin);
            }
        });

        helper.runAfterDelay(20, () -> {
            assertAt(helper, player, rift, landing, "the portal did not lead to the rift");
            helper.assertTrue(data.fightId() == fight + 1, "an empty rift did not start a fight");
            helper.assertTrue(data.state() == RiftSavedData.State.ACTIVE, "no active fight");
            helper.assertTrue(
                    rift.getBlockState(arrival.below())
                        .isFaceSturdy(rift, arrival.below(), Direction.UP),
                    "the arrival platform was not built");
            assertAdvancement(helper, player, "story/enter_diagon_rift");

            rift.setBlockAndUpdate(marker, Blocks.AIR.defaultBlockState());
            second.moveTo(origin);
            overworld.addNewPlayer(second);
            helper.assertTrue(RiftFight.enter(second), "the second player could not enter");
            helper.assertTrue(data.fightId() == fight + 1, "joining raised the fight id");
            helper.assertTrue(rift.getBlockState(marker).isAir(), "joining rebuilt the arena");
            second.discard();
        });

        helper.runAfterDelay(40, () -> {
            var gates = riftPortals(rift, arrival);
            helper.assertTrue(gates.size() == 1 && gates.get(0).isExitGate(),
                    "expected one exit gate, found " + gates.size());
            // shrines in chunks that aren't ticking yet can't be counted here, nor can leftovers
            int bosses = rift
                .getEntities(EntityTypesInit.DIAGON.get(),
                        boss -> boss.getFightId() == data.fightId())
                .size();
            helper.assertTrue(bosses == 1, "the rift has " + bosses + " of Diagon");
            player.setPortalCooldown(0);
            player.moveTo(gates.get(0).position());
        });

        helper.runAfterDelay(50, () -> {
            helper.assertTrue(player.level() == rift, "the gate took a player who did not sneak");
            player.setShiftKeyDown(true);
        });

        helper.runAfterDelay(60, () -> {
            player.setShiftKeyDown(false);
            assertAt(helper, player, overworld, origin, "the exit gate did not lead home");
            helper.assertTrue(player.getYRot() == 35.0F && player.getXRot() == 10.0F,
                    "the rotation was not restored");
            helper.assertTrue(data.returnPoint(player.getUUID()) == null,
                    "the return point was kept");
            // the way in is still open around the player, who now stands in it
            standing[0] = true;
        });

        helper.runAfterDelay(115, () -> {
            standing[0] = false;
            helper.assertFalse(way.isRemoved(), "the way in closed too soon to test a bounce");
            assertAt(helper, player, overworld, origin,
                    "travelled again without stepping out of the portal");
            way.discard();

            helper.assertTrue(RiftFight.enter(player), "could not enter again");
            helper.assertTrue(data.fightId() == fight + 2, "an empty rift did not start afresh");
            helper.assertFalse(rift.getBlockState(marker).isAir(), "the arena was not restored");

            float health = player.getHealth();
            player.moveTo(landing.x, 39.0, landing.z - 10.0);
            player.fallDistance = 30.0F;
            RiftFight.tick(player);
            assertAt(helper, player, rift, landing, "not rescued from under the arena");
            helper.assertTrue(player.fallDistance == 0.0F && player.getHealth() == health,
                    "the rescue hurt the player");
            helper.assertTrue(player.isOnPortalCooldown(), "the rescue set no portal delay");
            player.moveTo(RiftArena.CENTRE.getX() + 90.0, 90.0, RiftArena.CENTRE.getZ());
            RiftFight.tick(player);
            assertAt(helper, player, rift, landing, "not rescued from outside the arena");
            player.setGameMode(GameType.CREATIVE);
            player.moveTo(landing.x, 39.0, landing.z);
            RiftFight.tick(player);
            assertAt(helper, player, rift, landing, "a creative player was not rescued");
            player.setGameMode(GameType.SPECTATOR);
            player.moveTo(landing.x, 39.0, landing.z);
            RiftFight.tick(player);
            helper.assertTrue(player.getY() == 39.0, "a spectator was moved");
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(landing.x, landing.y, landing.z, 180.0F, 0.0F);

            player.getCooldowns().removeCooldown(item);
            player.setPortalCooldown(0);
            helper.assertTrue(
                    item.use(rift, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                    "the key opened no way home");
            var home = riftPortals(rift, arrival).stream()
                .filter(portal -> portal.isOpenFor(player.getUUID()))
                .findFirst()
                .orElse(null);
            helper.assertTrue(home != null, "no portal in the rift");
            player.moveTo(home.position());
        });

        helper.runAfterDelay(135, () -> {
            assertAt(helper, player, overworld, origin, "the key's portal did not lead home");
            player.discard();
            data.removeReturnPoint(second.getUUID());
            data.setKeyCarrier(player.getUUID(), false);
            data.setKeyCarrier(second.getUUID(), false);
            data.setFightId(fight);
            data.setState(state);
            discardArenaEntities(rift, RiftArena.CENTRE);
            helper.succeed();
        });
    }

    /** Forge only: needs the rift dimension. */
    public static void riftRefusesOutsideTravelAndHunters(GameTestHelper helper,
            ServerPlayer player) {
        ServerLevel overworld = helper.getLevel();
        ServerLevel rift = overworld.getServer().getLevel(RiftWorldgen.DIMENSION);
        helper.assertTrue(rift != null, "the Diagon rift is not loaded");
        BlockPos feet = new BlockPos(400, 100, 400);
        overworld.addNewPlayer(player);
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(rift, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5,
                java.util.Set.of(), 0.0F, 0.0F);
        standOnStone(player, rift, feet, 0.0F, 0.0F);
        var omnitrix = OmnitrixSavedData.get(rift);

        ItemStack projector = new ItemStack(ItemInit.NULL_VOID_PROJECTOR.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, projector);
        helper.assertFalse(ItemInit.NULL_VOID_PROJECTOR.get()
            .use(rift, player, InteractionHand.MAIN_HAND)
            .getResult()
            .consumesAction(), "the projector worked in the rift");
        helper.assertTrue(projector.getDamageValue() == 0, "a refused projector wore down");
        helper
            .assertTrue(
                    rift.getEntitiesOfClass(NullVoidPortalEntity.class,
                            player.getBoundingBox().inflate(8.0))
                        .isEmpty(),
                    "a Null Void portal opened in the rift");
        helper.assertFalse(NullVoidProjectorItem.transferPlayer(player),
                "a player left the rift for the Null Void");
        helper.assertTrue(omnitrix.returnPoint(player.getUUID()) == null,
                "the Null Void return point was overwritten");

        ItemStack beacon = new ItemStack(ItemInit.VILGAX_BEACON.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, beacon);
        helper.assertFalse(ItemInit.VILGAX_BEACON.get()
            .useOn(new net.minecraft.world.item.context.UseOnContext(player,
                    InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(feet.below()), Direction.UP, feet.below(),
                            false)))
            .consumesAction(), "the beacon worked in the rift");
        helper.assertTrue(beacon.getCount() == 1, "a refused beacon was used up");

        // room for the Kraab hunter to arrive, so that only the guard keeps it away
        var floor = BlockPos.betweenClosed(feet.offset(-33, -1, -33), feet.offset(33, -1, 33));
        floor.forEach(pos -> rift.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        GameRules.BooleanValue spawning = rift.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        boolean spawned = spawning.get();
        long now = overworld.getGameTime();
        try {
            spawning.set(true, rift.getServer());
            helper.assertTrue(BountyHunt.isFairGame(player, overworld),
                    "the player should be fair game outside the rift");
            helper.assertFalse(BountyHunt.isFairGame(player, rift), "hunters chase into the rift");
            omnitrix.getOrCreate(player).equip();
            omnitrix.scheduleBountyHunt(player.getUUID(), now);
            BountyHunt.tick(player);
            omnitrix.scheduleHunterSpawn(player.getUUID(), now);
            OmnitrixService.tickHunterSpawn(player);
            var around = player.getBoundingBox().inflate(64.0);
            helper.assertTrue(rift.getEntitiesOfClass(SixSixEntity.class, around).isEmpty(),
                    "SixSix came into the rift");
            helper.assertTrue(rift.getEntitiesOfClass(CrabEntity.class, around).isEmpty(),
                    "Kraab came into the rift");
            helper.assertTrue(omnitrix.hunterSpawnAt(player.getUUID()) > now,
                    "the Kraab hunt was not put off");
        } finally {
            spawning.set(spawned, rift.getServer());
            floor = BlockPos.betweenClosed(feet.offset(-33, -1, -33), feet.offset(33, -1, 33));
            floor.forEach(pos -> rift.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
        }

        player.discard();
        helper.succeed();
    }

    public static void riftUpkeepsGateAndArrival(GameTestHelper helper, ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = riftTestCentre(helper);
        BlockPos arrival = RiftArena.arrival(centre);
        onceArrivalLoaded(helper, level, arrival,
                () -> checkGateAndArrival(helper, player, level, centre));
    }

    private static void checkGateAndArrival(GameTestHelper helper, ServerPlayer player,
            ServerLevel level, BlockPos centre) {
        BlockPos arrival = RiftArena.arrival(centre);
        Vec3 landing = Vec3.atBottomCenterOf(arrival);
        RiftSavedData data = RiftSavedData.get(level);
        int fight = data.fightId();
        RiftSavedData.State state = data.state();
        try {
            RiftFight.startFight(level, centre);
            var gates = riftPortals(level, arrival);
            helper.assertTrue(gates.size() == 1, "no exit gate");
            net.minecraft.world.phys.AABB gate = gates.get(0).getBoundingBox();
            float wayBig =
                    Aliens.DATA.get(BenTenMod.getModIdAndName("waybig")).orElseThrow().width();
            helper.assertTrue(wayBig >= 2.4F, "Way Big is " + wayBig + " wide");
            helper.assertFalse(
                    gate.intersects(
                            net.minecraft.world.entity.EntityDimensions.scalable(wayBig, 8.0F)
                                .makeBoundingBox(landing)),
                    "Way Big touches the exit gate from the arrival spot");
            BlockPos
                .betweenClosedStream(new net.minecraft.world.phys.AABB(gate.minX, gate.minY - 0.5,
                        gate.minZ, gate.maxX - 1.0E-4, gate.minY - 0.5, gate.maxZ - 1.0E-4))
                .forEach(floor -> helper.assertTrue(
                        level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP),
                        "the exit gate hangs over the edge at " + floor));

            player.moveTo(landing);
            gates.get(0).discard();
            RiftFight.tick(player, level, centre);
            helper.assertTrue(riftPortals(level, arrival).size() == 1,
                    "the missing exit gate was not put back");
            RiftPortalEntity extra = EntityTypesInit.RIFT_PORTAL.get().create(level);
            extra.makeExitGate(data.fightId());
            extra.setPos(RiftFight.exitGateSpot(centre));
            level.addFreshEntity(extra);
            RiftFight.tick(player, level, centre);
            RiftFight.tick(player, level, centre);
            helper.assertTrue(riftPortals(level, arrival).size() == 1,
                    "there are " + riftPortals(level, arrival).size() + " exit gates");

            // a wall round the player, and blocks on the arrival spot itself
            BlockPos wall = centre.offset(5, 1, 5);
            level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(arrival, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(arrival.above(), Blocks.STONE.defaultBlockState());
            player.setPortalCooldown(0);
            player.moveTo(wall.getX() + 0.5, wall.getY() - 1.0, wall.getZ() + 0.5);
            helper.assertTrue(player.isInWall(), "the player is not stuck");
            RiftFight.tick(player, level, centre);
            assertAt(helper, player, level, landing, "a stuck player stayed in the wall");
            helper.assertTrue(
                    level.getBlockState(arrival).isAir()
                            && level.getBlockState(arrival.above()).isAir(),
                    "the arrival spot was left blocked");
            helper.assertTrue(player.isOnPortalCooldown(), "the rescue set no portal delay");
        } finally {
            data.setKeyCarrier(player.getUUID(), false);
            data.setFightId(fight);
            data.setState(state);
            discardArenaEntities(level, centre);
            clearArena(level, centre);
        }
        helper.succeed();
    }

    public static void riftReturnsToWhereThePlayerWas(GameTestHelper helper, ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        ServerLevel nether = level.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        RiftSavedData data = RiftSavedData.get(level);
        level.addNewPlayer(player);
        prepareArena(helper, 0, 0, 2, 2, 8);
        for (int x = 0; x <= 2; x++) {
            for (int z = 0; z <= 2; z++) {
                helper.setBlock(new BlockPos(x, 8, z), Blocks.STONE);
            }
        }
        // under a roof, so that searching upwards would end on top of it
        assertReturnsTo(helper, player, level, helper.absoluteVec(new Vec3(1.5, 3.25, 1.5)),
                "mid-jump");
        helper.setBlock(new BlockPos(1, 4, 1), Blocks.STONE_SLAB);
        assertReturnsTo(helper, player, level, helper.absoluteVec(new Vec3(1.5, 4.5, 1.5)),
                "on a slab over a drop");

        BlockPos ground = new BlockPos(40, 100, 40);
        var column = BlockPos.betweenClosed(ground.offset(-1, 0, -1), ground.offset(1, 27, 1));
        try {
            clearSpace(nether, ground.offset(-1, 0, -1), ground.offset(1, 27, 1));
            column.forEach(pos -> {
                if (pos.getY() == 100 || pos.getY() == 127) {
                    nether.setBlockAndUpdate(pos,
                            (pos.getY() == 100 ? Blocks.STONE : Blocks.BEDROCK)
                                .defaultBlockState());
                }
            });
            assertReturnsTo(helper, player, nether, new Vec3(40.5, 102.25, 40.5),
                    "mid-jump in the Nether");
            data.setReturnPoint(player.getUUID(), new OmnitrixSavedData.ReturnPoint(
                    nether.dimension().location(), 40.5, 115.0, 40.5, 0.0F, 0.0F));
            helper.assertTrue(RiftFight.leave(player), "could not leave");
            assertAt(helper, player, nether, new Vec3(40.5, 101.0, 40.5),
                    "flying under the Nether roof should land below, not on the bedrock");
        } finally {
            column = BlockPos.betweenClosed(ground.offset(-1, 0, -1), ground.offset(1, 27, 1));
            column.forEach(pos -> nether.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            data.removeReturnPoint(player.getUUID());
            player.discard();
        }
        helper.succeed();
    }

    private static void assertReturnsTo(GameTestHelper helper, ServerPlayer player,
            ServerLevel level, Vec3 spot, String what) {
        RiftSavedData.get(level)
            .setReturnPoint(player.getUUID(), new OmnitrixSavedData.ReturnPoint(
                    level.dimension().location(), spot.x, spot.y, spot.z, 0.0F, 0.0F));
        helper.assertTrue(RiftFight.leave(player), "could not leave");
        assertAt(helper, player, level, spot, "not returned " + what);
    }

    /** The client gets a new player in each dimension, so it has to be told again. */
    public static void dimensionChangeResendsAbilitiesAndEffects(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevel nether = level.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        List<Packet<?>> sent = new ArrayList<>();
        ServerPlayer player = tickablePlayer(helper, "riftResync", sent);
        level.addNewPlayer(player);
        player.getAbilities().mayfly = true;
        player.addEffect(
                new net.minecraft.world.effect.MobEffectInstance(MobEffects.NIGHT_VISION, 600));
        sent.clear();
        player.teleportTo(nether, 8.5, 120.0, 8.5, java.util.Set.of(), 0.0F, 0.0F);
        helper.assertTrue(sent.stream()
            .anyMatch(packet -> packet instanceof ClientboundPlayerAbilitiesPacket abilities
                    && abilities.canFly()),
                "the abilities were not sent again");
        helper.assertTrue(
                sent.stream()
                    .anyMatch(packet -> packet instanceof ClientboundUpdateMobEffectPacket effect
                            && effect.getEffect() == MobEffects.NIGHT_VISION),
                "the effects were not sent again");
        player.discard();
        helper.succeed();
    }

    /**
     * Forge only: needs the rift dimension, and a way to cancel travel as another mod would.
     * {@code blockTravel} cancels the player's trips until the returned task is run.
     */
    public static void riftCancelledTravelKeepsReturnPoint(GameTestHelper helper,
            ServerPlayer player, java.util.function.Supplier<Runnable> blockTravel) {
        ServerLevel overworld = helper.getLevel();
        ServerLevel rift = overworld.getServer().getLevel(RiftWorldgen.DIMENSION);
        RiftSavedData data = RiftSavedData.get(overworld);
        OmnitrixSavedData omnitrix = OmnitrixSavedData.get(overworld);
        int fight = data.fightId();
        RiftSavedData.State state = data.state();
        prepareArena(helper, 0, 0, 2, 2, 3);
        standOnStone(player, overworld, helper.absolutePos(new BlockPos(1, 2, 1)), 0.0F, 0.0F);
        overworld.addNewPlayer(player);
        Vec3 start = player.position();

        Runnable allow = blockTravel.get();
        try {
            helper.assertFalse(RiftFight.enter(player), "a cancelled entry reported success");
            assertAt(helper, player, overworld, start, "a cancelled entry moved the player");
            helper.assertTrue(data.returnPoint(player.getUUID()) == null,
                    "a cancelled entry stored a return point");
            helper.assertFalse(NullVoidProjectorItem.enterNullVoid(player, omnitrix),
                    "a cancelled Null Void trip reported success");
            helper.assertTrue(omnitrix.returnPoint(player.getUUID()) == null,
                    "a cancelled Null Void trip stored a return point");
        } finally {
            allow.run();
        }

        helper.assertTrue(RiftFight.enter(player), "could not enter");
        var point = data.returnPoint(player.getUUID());
        Vec3 landing = player.position();
        allow = blockTravel.get();
        try {
            helper.assertFalse(RiftFight.leave(player), "a cancelled exit reported success");
            assertAt(helper, player, rift, landing, "a cancelled exit moved the player");
            helper.assertTrue(point != null && point.equals(data.returnPoint(player.getUUID())),
                    "a cancelled exit forgot the return point");
        } finally {
            allow.run();
        }
        helper.assertTrue(RiftFight.leave(player), "could not leave");

        helper.assertTrue(NullVoidProjectorItem.enterNullVoid(player, omnitrix),
                "could not enter the Null Void");
        allow = blockTravel.get();
        try {
            helper.assertFalse(NullVoidProjectorItem.returnPlayer(player, omnitrix),
                    "a cancelled return from the Null Void reported success");
        } finally {
            allow.run();
        }
        helper.assertTrue(NullVoidProjectorItem.returnPlayer(player, omnitrix),
                "could not return from the Null Void");

        player.discard();
        data.setKeyCarrier(player.getUUID(), false);
        data.setFightId(fight);
        data.setState(state);
        riftPortals(rift, RiftArena.arrival(RiftArena.CENTRE)).forEach(RiftPortalEntity::discard);
        helper.succeed();
    }

    // ------------------------------------------------------------------ the fight in the rift
    // (#122)

    /** Runs {@code check} this many ticks after the step before it. */
    private record FightStep(int after, Runnable check) {
    }

    /**
     * Plays out a fight round {@code centre}, far from the other tests: {@code start} at once,
     * while nothing there has loaded, then the steps in turn once the whole arena has. However it
     * ends, the players and everything in the arena are taken away again.
     */
    private static void inFightArena(GameTestHelper helper, BlockPos centre,
            List<ServerPlayer> players, Runnable start, Runnable everyTick, FightStep... steps) {
        ServerLevel level = helper.getLevel();
        RiftSavedData data = RiftSavedData.get(level);
        RiftSavedData.State state = data.state();
        int unpaid = data.unpaidLoot();
        boolean putOff = data.putOff();
        Difficulty difficulty = level.getDifficulty();
        // clear of the ids of fights other tests left behind
        data.setFightId(data.fightId() + 100);
        Runnable cleanUp = () -> {
            for (ServerPlayer player : players) {
                data.setKeyCarrier(player.getUUID(), false);
                removeFromLevel(level, player);
            }
            data.setState(state);
            data.setUnpaidLoot(unpaid);
            data.setPutOff(putOff);
            level.getServer().setDifficulty(difficulty, true);
            discardArenaEntities(level, centre);
            clearArena(level, centre);
        };
        start.run();
        ChunkPos middle = new ChunkPos(centre);
        ChunkPos.rangeClosed(middle, 3).forEach(chunk -> level.getChunk(chunk.x, chunk.z));
        boolean[] loaded = {false};
        boolean[] done = {false};
        int[] next = {0};
        int[] waited = {0};
        helper.onEachTick(() -> {
            if (done[0]) {
                return;
            }
            // wide enough for the whole arena to tick
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, middle, 5, centre);
            loaded[0] = loaded[0] || ChunkPos.rangeClosed(middle, 2)
                .allMatch(chunk -> level.areEntitiesLoaded(chunk.toLong()) && level
                    .isPositionEntityTicking(chunk.getMiddleBlockPosition(centre.getY())));
            if (!loaded[0]) {
                return;
            }
            try {
                everyTick.run();
                if (waited[0]++ < steps[next[0]].after()) {
                    return;
                }
                steps[next[0]].check().run();
                waited[0] = 0;
                if (++next[0] == steps.length) {
                    done[0] = true;
                    cleanUp.run();
                    helper.succeed();
                }
            } catch (RuntimeException failure) {
                done[0] = true;
                cleanUp.run();
                throw failure;
            }
        });
    }

    private static void removeFromLevel(ServerLevel level, ServerPlayer player) {
        if (level.players().contains(player)) {
            level.removePlayerImmediately(player,
                    net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
    }

    private static <T extends net.minecraft.world.entity.Entity> List<T> inArena(ServerLevel level,
            BlockPos centre, Class<T> type) {
        return level.getEntitiesOfClass(type, AABB.of(RiftArena.volume(centre)));
    }

    private static void discardArenaEntities(ServerLevel level, BlockPos centre) {
        inArena(level, centre, net.minecraft.world.entity.Entity.class).stream()
            .filter(entity -> !(entity instanceof net.minecraft.world.entity.player.Player))
            .forEach(net.minecraft.world.entity.Entity::discard);
    }

    private static DiagonEntity onlyBoss(GameTestHelper helper, ServerLevel level,
            BlockPos centre) {
        List<DiagonEntity> bosses = inArena(level, centre, DiagonEntity.class);
        helper.assertTrue(bosses.size() == 1, "there are " + bosses.size() + " of Diagon");
        int fight = RiftSavedData.get(level).fightId();
        helper.assertTrue(bosses.get(0).getFightId() == fight,
                "Diagon is of fight " + bosses.get(0).getFightId() + ", not " + fight);
        return bosses.get(0);
    }

    private static DiagonEntity assertFreshFight(GameTestHelper helper, ServerLevel level,
            BlockPos centre) {
        DiagonEntity boss = onlyBoss(helper, level, centre);
        helper.assertTrue(boss.getHealth() == boss.getMaxHealth() && boss.getPhase() == 1,
                "Diagon did not start whole: " + boss.getHealth());
        helper.assertTrue(boss.getArenaCentre().equals(centre),
                "Diagon is rooted at " + boss.getArenaCentre());
        List<HeartShrineEntity> shrines = inArena(level, centre, HeartShrineEntity.class);
        helper.assertTrue(shrines.size() == 4, "there are " + shrines.size() + " shrines");
        for (BlockPos spot : RiftArena.shrineSpots(centre)) {
            helper.assertTrue(
                    shrines.stream()
                        .anyMatch(shrine -> shrine.blockPosition().equals(spot)
                                && shrine.isBeating() && shrine.getFightId() == boss.getFightId()),
                    "no living shrine of this fight at " + spot);
        }
        return boss;
    }

    private static void assertDna(GameTestHelper helper, ServerLevel level, BlockPos around,
            int expected, String what) {
        var dna = dnaAt(level, around);
        helper.assertTrue(dna.size() == expected,
                what + ": " + dna.size() + " DNA, expected " + expected);
        helper.assertTrue(
                dna.stream()
                    .allMatch(item -> item.getItem().getCount() == 1 && item.getAge() == -32768
                            && item.fireImmune() && item.isInvulnerable()),
                what + ": the DNA can despawn, burn or be destroyed");
    }

    private static CompoundTag saved(net.minecraft.world.entity.Entity entity) {
        CompoundTag tag = new CompoundTag();
        entity.saveWithoutId(tag);
        return tag;
    }

    /** A copy of a saved Diagon, as his chunk loading again would bring back. */
    private static DiagonEntity loadBoss(GameTestHelper helper, CompoundTag tag) {
        ServerLevel level = helper.getLevel();
        DiagonEntity boss = EntityTypesInit.DIAGON.get().create(level);
        boss.load(tag);
        helper.assertTrue(level.addFreshEntity(boss), "he could not be loaded back");
        return boss;
    }

    public static void riftFightSpawnsBossAndShrines(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = riftTestCentre(helper);
        RiftSavedData data = RiftSavedData.get(level);
        DiagonEntity[] boss = new DiagonEntity[1];
        CompoundTag[] old = new CompoundTag[1];
        inFightArena(helper, centre, List.of(), () -> RiftFight.startFight(level, centre), () -> {
        }, new FightStep(2, () -> {
            helper.assertTrue(data.state() == RiftSavedData.State.ACTIVE, "no active fight");
            boss[0] = assertFreshFight(helper, level, centre);
            helper.assertTrue(RiftFight.spawnFight(level, centre, data.fightId()),
                    "no Diagon the second time");
            helper.assertTrue(boss[0].isRemoved(), "the first Diagon stayed");
            boss[0] = assertFreshFight(helper, level, centre);
        }), new FightStep(3, () -> boss[0].setHealth(boss[0].getMaxHealth() / 2.0F)),
                new FightStep(3, () -> {
                    helper.assertTrue(boss[0].isTransitioning(), "he did not begin to change");
                    helper.assertTrue(
                            inArena(level, centre, HeartShrineEntity.class).stream()
                                .noneMatch(HeartShrineEntity::isBeating),
                            "a shrine outlived the colossus");
                }), new FightStep(40, () -> {
                    helper.assertTrue(inArena(level, centre, HeartShrineEntity.class).isEmpty(),
                            "a dead shrine is still there");
                    helper.assertTrue(inArena(level, centre, ItemEntity.class).isEmpty(),
                            "a shrine dropped something");
                    old[0] = saved(boss[0]);
                    // what entering an empty rift does to an abandoned fight
                    RiftFight.startFight(level, centre);
                    helper.assertTrue(boss[0].isRemoved(), "the abandoned Diagon stayed");
                }), new FightStep(2, () -> {
                    assertFreshFight(helper, level, centre);
                    boss[0] = loadBoss(helper, old[0]);
                }), new FightStep(2, () -> {
                    helper.assertTrue(boss[0].isRemoved(), "a Diagon of an old fight loaded");
                    assertFreshFight(helper, level, centre);
                }));
    }

    public static void riftWatchdogReplacesAMissingBoss(GameTestHelper helper,
            ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = riftTestCentre(helper);
        RiftSavedData data = RiftSavedData.get(level);
        int[] fight = new int[1];
        DiagonEntity[] boss = new DiagonEntity[1];
        inFightArena(helper, centre, List.of(player), () -> {
            RiftFight.startFight(level, centre);
            player.moveTo(Vec3.atBottomCenterOf(centre.east(5)));
        }, () -> RiftFight.tick(player, level, centre), new FightStep(2, () -> {
            fight[0] = data.fightId();
            onlyBoss(helper, level, centre).discard();
        }), new FightStep(RiftFight.BOSS_MISSING_TICKS - 20,
                () -> helper.assertTrue(data.fightId() == fight[0], "the watch fired early")),
                new FightStep(30, () -> {
                    helper.assertTrue(data.fightId() == fight[0] + 1,
                            "the missing Diagon was not replaced once");
                    boss[0] = assertFreshFight(helper, level, centre);
                }), new FightStep(2, () -> boss[0].kill()),
                new FightStep(DiagonEntity.DEATH_TICKS - 10, () -> {
                    helper.assertTrue(data.fightId() == fight[0] + 1,
                            "a dying Diagon was replaced");
                    helper.assertTrue(boss[0].isDeadOrDying() && !boss[0].isRemoved(),
                            "he is not still dying");
                    helper.assertTrue(data.state() == RiftSavedData.State.ACTIVE,
                            "won before the death ended");
                    assertDna(helper, level, centre, 0, "while he dies");
                }), new FightStep(20, () -> {
                    helper.assertTrue(data.state() == RiftSavedData.State.WON, "not won");
                    assertDna(helper, level, centre, 1, "with nobody there");
                }), new FightStep(RiftFight.BOSS_MISSING_TICKS + 20, () -> {
                    helper.assertTrue(data.fightId() == fight[0] + 1, "a won fight started again");
                    helper.assertTrue(inArena(level, centre, DiagonEntity.class).isEmpty(),
                            "Diagon is back");
                }));
    }

    public static void riftWinPaysOnePerPlayer(GameTestHelper helper, ServerPlayer first,
            ServerPlayer dead, ServerPlayer watcher, ServerPlayer joiner) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = riftTestCentre(helper);
        BlockPos gateSpot = BlockPos.containing(RiftFight.centreGateSpot(centre));
        RiftSavedData data = RiftSavedData.get(level);
        DiagonEntity[] boss = new DiagonEntity[1];
        List<net.minecraft.world.entity.Mob> minions = new ArrayList<>();
        int[] fight = new int[1];
        inFightArena(helper, centre, List.of(first, dead, watcher, joiner),
                () -> RiftFight.startFight(level, centre), () -> {
                    if (level.players().contains(first)) {
                        RiftFight.tick(first, level, centre);
                    }
                }, new FightStep(2, () -> {
                    // creative and spectator: he leaves them alone, and only one kind is paid
                    first.setGameMode(GameType.CREATIVE);
                    dead.setGameMode(GameType.CREATIVE);
                    watcher.setGameMode(GameType.SPECTATOR);
                    int x = -6;
                    for (ServerPlayer player : List.of(first, dead, watcher)) {
                        player.moveTo(Vec3.atBottomCenterOf(centre.offset(x, 0, -12)));
                        level.addNewPlayer(player);
                        x += 6;
                    }
                    dead.setHealth(0.0F);
                    fight[0] = data.fightId();
                    boss[0] = onlyBoss(helper, level, centre);
                    for (var type : List.of(EntityTypesInit.LUCUBRA.get(),
                            EntityTypesInit.DIAGON_TENTACLE.get())) {
                        var minion = type.create(level);
                        ((RiftMob) minion).setFightId(fight[0]);
                        minion.moveTo(Vec3.atBottomCenterOf(centre.offset(10, 0, 10)));
                        level.addFreshEntity(minion);
                        minions.add(minion);
                    }
                }), new FightStep(3, () -> {
                    helper.assertTrue(minions.stream().allMatch(mob -> mob.isAlive()),
                            "the fight's minions are gone too soon");
                    boss[0].kill();
                    assertAdvancement(helper, first, "story/defeat_diagon");
                    assertAdvancement(helper, dead, "story/defeat_diagon");
                    helper.assertFalse(advancementDone(watcher, "story/defeat_diagon"),
                            "a spectator was given the story step");
                    helper.assertTrue(data.unpaidLoot() == 2,
                            "owed " + data.unpaidLoot() + " while he dies");
                    assertDna(helper, level, centre, 0, "while he dies");
                    removeFromLevel(level, dead);
                }), new FightStep(DiagonEntity.DEATH_TICKS + 5, () -> {
                    helper.assertTrue(
                            data.state() == RiftSavedData.State.WON && boss[0].isRemoved(),
                            "not won");
                    assertDna(helper, level, centre, 2, "at the win");
                    helper.assertTrue(data.unpaidLoot() == 0, "the loot is still owed");
                    var dna = dnaAt(level, centre);
                    helper.assertTrue(dna.get(0).distanceTo(dna.get(1)) > 0.5F,
                            "the DNA landed in one heap");
                    helper.assertTrue(minions.stream().allMatch(mob -> mob.isRemoved()),
                            "a minion or a tentacle outlived him");
                    helper.assertTrue(inArena(level, centre, HeartShrineEntity.class).isEmpty(),
                            "a shrine outlived him");
                    helper.assertTrue(riftPortals(level, gateSpot).isEmpty(),
                            "the gate near the centre opened at once");
                    RiftFight.onBossDeath(level, boss[0]);
                    assertDna(helper, level, centre, 2, "after a second death");
                }), new FightStep(RiftFight.CENTRE_GATE_DELAY_TICKS, () -> {
                    var gates = riftPortals(level, gateSpot);
                    helper.assertTrue(
                            gates.size() == 1 && gates.get(0).isExitGate()
                                    && gates.get(0).fightId() == fight[0],
                            "expected one gate near the centre, found " + gates.size());
                    helper.assertTrue(riftPortals(level, RiftArena.arrival(centre)).size() == 1,
                            "the arrival platform lost its gate");

                    helper.assertTrue(RiftFight.enter(joiner, level, centre), "could not enter");
                    helper.assertTrue(
                            data.fightId() == fight[0] && data.state() == RiftSavedData.State.WON,
                            "the fight started again around the winners");
                    List.of(first, dead, watcher).forEach(player -> removeFromLevel(level, player));
                    helper.assertTrue(RiftFight.enter(joiner, level, centre), "could not enter");
                    helper.assertTrue(
                            data.fightId() == fight[0] + 1
                                    && data.state() == RiftSavedData.State.ACTIVE,
                            "an empty rift did not start a new fight");
                }), new FightStep(2, () -> assertFreshFight(helper, level, centre)));
    }

    /** Every moment a server can stop at between the last blow and the loot. */
    public static void riftLootSurvivesStopsAndAbandonment(GameTestHelper helper,
            ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = riftTestCentre(helper);
        BlockPos arrival = RiftArena.arrival(centre);
        RiftSavedData data = RiftSavedData.get(level);
        DiagonEntity[] boss = new DiagonEntity[1];
        CompoundTag[] dying = new CompoundTag[1];
        int[] fight = new int[1];
        inFightArena(helper, centre, List.of(player), () -> {
            RiftFight.startFight(level, centre);
            player.moveTo(Vec3.atBottomCenterOf(centre.east(5)));
        }, () -> {
        }, new FightStep(2, () -> {
            DiagonEntity egg = EntityTypesInit.DIAGON.get().create(level);
            egg.moveTo(Vec3.atBottomCenterOf(centre.north(12)));
            level.addFreshEntity(egg);
            boss[0] = egg;
        }), new FightStep(2, () -> boss[0].kill()),
                new FightStep(DiagonEntity.DEATH_TICKS + 5, () -> {
                    helper.assertTrue(boss[0].isRemoved(), "the summoned one is still dying");
                    assertDna(helper, level, centre, 0, "for a summoned Diagon");
                    helper.assertTrue(
                            data.state() == RiftSavedData.State.ACTIVE && data.unpaidLoot() == 0,
                            "a summoned Diagon changed the fight");

                    // stopped after the win was written and before the drop
                    boss[0] = onlyBoss(helper, level, centre);
                    CompoundTag alive = saved(boss[0]);
                    boss[0].discard();
                    data.setState(RiftSavedData.State.WON);
                    data.setUnpaidLoot(2);
                    data.setWonAt(level.getGameTime());
                    RiftSavedData reloaded = RiftSavedData.load(data.save(new CompoundTag()));
                    helper.assertTrue(reloaded.state() == RiftSavedData.State.WON
                            && reloaded.unpaidLoot() == 2, "the debt is not saved");
                    // the middle mined out to the arena's underside
                    BlockPos.betweenClosed(centre.offset(-1, -8, -1), centre.offset(1, -1, 1))
                        .forEach(pos -> level.setBlockAndUpdate(pos,
                                Blocks.AIR.defaultBlockState()));
                    RiftFight.tick(player, level, centre);
                    RiftFight.tick(player, level, centre);
                    assertDna(helper, level, centre, 2, "owed after a stop");
                    BlockPos.betweenClosed(centre.offset(-1, -1, -1), centre.offset(1, -1, 1))
                        .forEach(pos -> helper.assertFalse(level.getBlockState(pos).isAir(),
                                "nothing under the loot at " + pos));
                    helper.assertTrue(data.unpaidLoot() == 0, "the loot is still owed");
                    // and his chunk was older than the win: a won rift stays calm
                    boss[0] = loadBoss(helper, alive);
                }), new FightStep(2, () -> {
                    helper.assertTrue(boss[0].isRemoved(), "he came back to a won rift");
                    dnaAt(level, centre).forEach(ItemEntity::discard);
                    RiftFight.startFight(level, centre);
                }), new FightStep(2, () -> {
                    // abandoned while he dies
                    boss[0] = assertFreshFight(helper, level, centre);
                    boss[0].kill();
                    RiftFight.startFight(level, centre);
                    assertDna(helper, level, arrival, 1, "for an abandoned death");
                    helper.assertTrue(data.unpaidLoot() == 0, "the loot is still owed");
                }), new FightStep(DiagonEntity.DEATH_TICKS + 5, () -> {
                    assertDna(helper, level, arrival, 1, "later");
                    assertDna(helper, level, centre, 0, "from the abandoned death");
                    boss[0] = assertFreshFight(helper, level, centre);
                    fight[0] = data.fightId();
                    boss[0].kill();
                }), new FightStep(10, () -> {
                    // stopped while he dies: he finishes after loading again
                    dying[0] = saved(boss[0]);
                    boss[0].discard();
                    boss[0] = loadBoss(helper, dying[0]);
                }), new FightStep(DiagonEntity.DEATH_TICKS + 5, () -> {
                    helper.assertTrue(
                            data.state() == RiftSavedData.State.WON && data.fightId() == fight[0],
                            "the loaded death did not win");
                    assertDna(helper, level, centre, 1, "after loading mid-death");
                    // and stopped after the loot, with his dying body still on disk
                    boss[0] = loadBoss(helper, dying[0]);
                }), new FightStep(DiagonEntity.DEATH_TICKS + 5, () -> {
                    helper.assertTrue(boss[0].isRemoved(), "the old body stayed");
                    assertDna(helper, level, centre, 1, "after the loot");
                }));
    }

    public static void riftDiagonWaitsOutPeaceful(GameTestHelper helper, ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = riftTestCentre(helper);
        RiftSavedData data = RiftSavedData.get(level);
        int[] fight = new int[1];
        DiagonEntity[] boss = new DiagonEntity[1];
        inFightArena(helper, centre, List.of(player), () -> {
            level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
            RiftFight.startFight(level, centre);
            fight[0] = data.fightId();
            player.moveTo(Vec3.atBottomCenterOf(centre.east(5)));
        }, () -> RiftFight.tick(player, level, centre), new FightStep(2, () -> {
            helper.assertTrue(data.state() == RiftSavedData.State.IDLE,
                    "a fight on Peaceful is " + data.state());
            helper.assertTrue(
                    inArena(level, centre, DiagonEntity.class).isEmpty()
                            && inArena(level, centre, HeartShrineEntity.class).isEmpty(),
                    "Diagon woke on Peaceful");
            helper.assertTrue(riftPortals(level, RiftArena.arrival(centre)).size() == 1,
                    "no exit gate");
        }), new FightStep(RiftFight.BOSS_MISSING_TICKS + 20, () -> {
            helper.assertTrue(
                    data.fightId() == fight[0]
                            && inArena(level, centre, DiagonEntity.class).isEmpty(),
                    "the fight was tried again on Peaceful");
            level.getServer().setDifficulty(Difficulty.NORMAL, true);
        }), new FightStep(RiftFight.BOSS_MISSING_TICKS - 20,
                () -> helper.assertTrue(data.fightId() == fight[0], "the fight started early")),
                new FightStep(30, () -> {
                    helper.assertTrue(
                            data.fightId() == fight[0] + 1
                                    && data.state() == RiftSavedData.State.ACTIVE,
                            "the fight did not start when the difficulty went up");
                    boss[0] = assertFreshFight(helper, level, centre);
                    level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
                }), new FightStep(5, () -> {
                    helper.assertTrue(boss[0].isAlive(), "he despawned on Peaceful");
                    var blow = boss[0].damageSources().generic();
                    helper.assertFalse(boss[0].hurt(blow, 20.0F), "hurt on Peaceful");
                    helper.assertTrue(boss[0].getHealth() == boss[0].getMaxHealth(),
                            "he lost health");
                    level.getServer().setDifficulty(Difficulty.NORMAL, true);
                    helper.assertTrue(boss[0].hurt(blow, 20.0F), "still refused on Normal");
                }));
    }

    /** Forge only: needs a way to refuse an entity joining the level. */
    public static void riftWithoutABossIsNotActive(GameTestHelper helper,
            java.util.function.Supplier<Runnable> refuseDiagon) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = riftTestCentre(helper);
        RiftSavedData data = RiftSavedData.get(level);
        inFightArena(helper, centre, List.of(), () -> {
            Runnable allow = refuseDiagon.get();
            try {
                RiftFight.startFight(level, centre);
            } finally {
                allow.run();
            }
        }, () -> {
        }, new FightStep(2, () -> {
            helper.assertTrue(data.state() == RiftSavedData.State.IDLE,
                    "a fight with no Diagon is " + data.state());
            helper.assertTrue(
                    inArena(level, centre, DiagonEntity.class).isEmpty()
                            && inArena(level, centre, HeartShrineEntity.class).isEmpty(),
                    "something of the fight was left");
            RiftFight.startFight(level, centre);
        }), new FightStep(2, () -> assertFreshFight(helper, level, centre)));
    }
}
