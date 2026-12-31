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

import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FarmBlock;
import java.util.UUID;
import java.util.Map;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import io.github.realyusufismail.bentenmod.entity.VilgaxDroneEntity;
import io.github.realyusufismail.bentenmod.entity.DittoCloneEntity;
import io.github.realyusufismail.bentenmod.core.blocks.CrystalWallBlock;
import io.github.realyusufismail.bentenmod.core.init.BlockInit;
import static io.github.realyusufismail.bentenmod.gametest.GameTestChecks.finish;
import static io.github.realyusufismail.bentenmod.gametest.GameTestChecks.lookAtCentreOf;
import static io.github.realyusufismail.bentenmod.gametest.GameTestChecks.overworldTime;
import static io.github.realyusufismail.bentenmod.gametest.GameTestChecks.pet;
import static io.github.realyusufismail.bentenmod.gametest.GameTestChecks.standAt;
import static io.github.realyusufismail.bentenmod.gametest.GameTestChecks.still;
import static io.github.realyusufismail.bentenmod.gametest.GameTestChecks.turnInto;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.realyusufismail.bentenmod.alien.Aliens;
import io.github.realyusufismail.bentenmod.alien.power.AlienPower;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.TagsInit;
import io.github.realyusufismail.bentenmod.entity.CrabEntity;
import io.github.realyusufismail.bentenmod.omnitrix.BodyPowers;
import io.github.realyusufismail.bentenmod.omnitrix.DamageHooks;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSnapshot;
import io.github.realyusufismail.bentenmod.omnitrix.WallClimbing;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixInteractions;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixPowerService;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixService;
import io.github.realyusufismail.bentenmod.omnitrix.PowerTargets;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/**
 * GameTests for the second powers of issue #164. Each runs in a batch of its own, high above the
 * test grid: several reach further than the space between two tests. Offsets are from the block the
 * player stands in, and the player looks towards +Z.
 */
public final class SecondPowerTestChecks {
    private static final int ARENA_Y = 280;

    private SecondPowerTestChecks() {}

    static BlockPos arena(GameTestHelper helper, int side, int back, int front, int height) {
        BlockPos feet = new BlockPos(1, ARENA_Y + 1, 1);
        GameTestChecks.awaitTicking(helper, helper.getLevel(),
                helper.absolutePos(feet.offset(-side, 0, -back)),
                helper.absolutePos(feet.offset(side, 0, front)));
        for (int x = -side; x <= side; x++) {
            for (int z = -back; z <= front; z++) {
                helper.setBlock(feet.offset(x, -1, z), Blocks.STONE);
            }
        }
        GameTestChecks.clearSpace(helper, feet.offset(-side, 0, -back),
                feet.offset(side, height - 1, front));
        return feet;
    }

    private static void become(GameTestHelper helper, ServerPlayer player, BlockPos feet,
            String alien) {
        standAt(helper, player, feet);
        helper.assertTrue(turnInto(player, alien), alien + " transformation failed");
        player.setOnGround(true);
    }

    private static Husk husk(GameTestHelper helper, BlockPos pos) {
        // a husk doesn't burn in daylight
        return still(helper, EntityType.HUSK, pos);
    }

    private static void wall(GameTestHelper helper, BlockPos from, BlockPos to) {
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
    }

    private static void ticks(ServerPlayer player, int count) {
        long now = overworldTime(player);
        for (int i = 1; i <= count; i++) {
            OmnitrixPowerService.tick(player, now + i);
        }
    }

    private static boolean unharmed(net.minecraft.world.entity.LivingEntity mob) {
        return mob.getHealth() == mob.getMaxHealth();
    }

    private static void useSecond(GameTestHelper helper, ServerPlayer player, String power) {
        helper.assertTrue(OmnitrixService.useSecondaryPower(player), power + " was refused");
        long now = overworldTime(player);
        helper.assertTrue(OmnitrixPowerService.secondaryCooldownUntil(player) > now,
                power + " started no cooldown");
        helper.assertTrue(OmnitrixPowerService.cooldownUntil(player) <= now,
                power + " used the first power's cooldown");
        helper.assertFalse(OmnitrixService.useSecondaryPower(player),
                power + " ignored its cooldown");
    }

    private static void assertNoCooldown(GameTestHelper helper, ServerPlayer player, String why) {
        helper.assertTrue(OmnitrixPowerService.secondaryCooldownUntil(player) == 0,
                why + " started the cooldown");
    }

    public static void flameJetBurnsWhatIsAhead(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 5, 5, 12, 4);
        become(helper, player, feet, "heatblast");
        BlockPos planks = feet.offset(0, -1, 3);
        helper.setBlock(planks, Blocks.OAK_PLANKS);
        wall(helper, feet.offset(1, 0, 4), feet.offset(2, 2, 4));
        Husk front = husk(helper, feet.offset(0, 0, 4));
        Husk behind = husk(helper, feet.offset(0, 0, -3));
        Husk beyond = husk(helper, feet.offset(0, 0, 10));
        Husk walled = husk(helper, feet.offset(2, 0, 6));
        Wolf wolf = pet(helper, player, feet.offset(-1, 0, 4));
        useSecond(helper, player, "Flame Jet");
        float[] last = {front.getHealth()};
        int[] hits = {0};
        long[] now = {overworldTime(player)};
        // from the next tick, so the mobs tick as often between two hits as they do in play
        helper.startSequence().thenIdle(1).thenExecuteFor(45, () -> {
            OmnitrixPowerService.tick(player, ++now[0]);
            // the burning itself takes one point at a time
            if (last[0] - front.getHealth() > 1.5F) {
                hits[0]++;
            }
            last[0] = front.getHealth();
        }).thenExecute(() -> {
            helper.assertTrue(hits[0] == 3, "Flame Jet hit " + hits[0] + " times, not 3");
            helper.assertTrue(front.isOnFire(), "Flame Jet set nothing on fire");
            helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                    "Flame Jet never ended");
            helper.assertTrue(unharmed(behind), "Flame Jet hit behind");
            helper.assertTrue(unharmed(beyond), "Flame Jet reached too far");
            helper.assertTrue(unharmed(walled), "Flame Jet went through a wall");
            helper.assertTrue(unharmed(wolf) && !wolf.isOnFire(), "Flame Jet burnt a tamed pet");
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-5, 0, -5),
                    feet.offset(5, 3, 12))) {
                helper.assertFalse(helper.getBlockState(pos).getBlock() instanceof BaseFireBlock,
                        "Flame Jet lit a block");
            }
            helper.assertTrue(helper.getBlockState(planks).is(Blocks.OAK_PLANKS),
                    "the planks changed");
            finish(helper);
        }).thenSucceed();
    }

    public static void flameJetEndsWithTheFormAndInWater(GameTestHelper helper,
            ServerPlayer player) {
        BlockPos feet = arena(helper, 3, 3, 8, 4);
        become(helper, player, feet, "heatblast");
        Husk front = husk(helper, feet.offset(0, 0, 4));
        ServerLevel level = helper.getLevel();
        BlockPos eyes = BlockPos.containing(player.getEyePosition().subtract(0, 1.0 / 9, 0));
        level.setBlock(eyes, Blocks.WATER.defaultBlockState(), 2);
        helper.assertFalse(OmnitrixService.useSecondaryPower(player),
                "Flame Jet fired under water");
        assertNoCooldown(helper, player, "a refusal under water");
        level.setBlock(eyes, Blocks.AIR.defaultBlockState(), 2);

        useSecond(helper, player, "Flame Jet");
        ticks(player, 4);
        helper.assertFalse(unharmed(front), "Flame Jet did no damage");
        level.setBlock(eyes, Blocks.WATER.defaultBlockState(), 2);
        ticks(player, 1);
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "Flame Jet burnt on under water");
        level.setBlock(eyes, Blocks.AIR.defaultBlockState(), 2);

        OmnitrixPowerService.forget(player);
        front.setHealth(front.getMaxHealth());
        front.invulnerableTime = 0;
        useSecond(helper, player, "Flame Jet");
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "Flame Jet outlived the form");
        ticks(player, 40);
        helper.assertTrue(unharmed(front), "a reverted player still breathed fire");
        finish(helper);
    }

    public static void tailSweepHitsAllRound(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 7, 4, 4, 6);
        become(helper, player, feet, "ripjaws");
        wall(helper, feet.offset(-1, 0, 0), feet.offset(-1, 2, 0));
        Husk front = husk(helper, feet.offset(0, 0, 2));
        Husk behind = husk(helper, feet.offset(0, 0, -2));
        Husk walled = husk(helper, feet.offset(-2, 0, 0));
        Husk swimmer = husk(helper, feet.offset(4, 0, 0));
        Husk above = husk(helper, feet.offset(0, 3, 0));
        Husk outside = husk(helper, feet.offset(7, 0, 0));
        Wolf wolf = pet(helper, player, feet.offset(2, 0, 0));
        useSecond(helper, player, "Tail Sweep");
        helper.assertTrue(unharmed(front), "the tail hit before it came round");
        ticks(player, 5);
        helper.assertTrue(!unharmed(front) && front.getDeltaMovement().z > 0.5,
                "the mob in front was not knocked away: " + front.getDeltaMovement());
        helper.assertTrue(!unharmed(behind) && behind.getDeltaMovement().z < -0.5,
                "the mob behind was not knocked away: " + behind.getDeltaMovement());
        helper.assertTrue(unharmed(walled), "the tail went through a wall");
        helper.assertTrue(unharmed(swimmer) && unharmed(above), "the tail reached too far on land");
        helper.assertTrue(unharmed(wolf), "the tail hit a tamed pet");

        OmnitrixPowerService.forget(player);
        helper.getLevel().setBlock(helper.absolutePos(feet), Blocks.WATER.defaultBlockState(), 2);
        useSecond(helper, player, "Tail Sweep");
        ticks(player, 5);
        helper.assertFalse(unharmed(swimmer), "the tail did not reach 4 blocks in water");
        helper.assertTrue(!unharmed(above) && above.getDeltaMovement().y > 0.5,
                "the tail did not reach upwards in water: " + above.getDeltaMovement());
        helper.assertTrue(unharmed(outside), "the tail reached too far in water");
        helper.getLevel().setBlock(helper.absolutePos(feet), Blocks.AIR.defaultBlockState(), 2);
        finish(helper);
    }

    public static void stompThrowsWhatStandsNear(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 12, 12, 13, 12);
        become(helper, player, feet, "waybig");
        Husk near = husk(helper, feet.offset(0, 0, 5));
        Husk behind = husk(helper, feet.offset(0, 0, -6));
        Husk edge = husk(helper, feet.offset(9, 0, 0));
        Husk walled = husk(helper, feet.offset(-7, 0, 0));
        wall(helper, feet.offset(-5, 0, 0), feet.offset(-5, 3, 0));
        helper.setBlock(feet.offset(5, 1, 5), Blocks.STONE);
        Husk perched = husk(helper, feet.offset(5, 2, 5));
        helper.setBlock(feet.offset(-5, 5, 5), Blocks.STONE);
        Husk tooHigh = husk(helper, feet.offset(-5, 6, 5));
        Husk flying = husk(helper, feet.offset(4, 2, -4));
        Husk outside = husk(helper, feet.offset(0, 0, 12));
        Wolf wolf = pet(helper, player, feet.offset(3, 0, 3));
        IronGolem golem = still(helper, EntityType.IRON_GOLEM, feet.offset(-4, 0, 6));

        player.setOnGround(false);
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "Stomp fired in mid-air");
        assertNoCooldown(helper, player, "a stomp in mid-air");
        player.setOnGround(true);
        useSecond(helper, player, "Stomp");
        helper.assertTrue(unharmed(near), "the shock came before the foot landed");
        ticks(player, 12);
        for (Husk hit : List.of(near, behind, edge, walled, perched)) {
            helper.assertTrue(!unharmed(hit) && hit.getDeltaMovement().y > 0.3,
                    "Stomp did not throw a mob at " + hit.blockPosition());
        }
        helper.assertTrue(unharmed(tooHigh), "Stomp reached too high");
        helper.assertTrue(unharmed(flying), "Stomp hit a mob that was not on the ground");
        helper.assertTrue(unharmed(outside), "Stomp reached too far");
        helper.assertTrue(unharmed(wolf), "Stomp hit a tamed pet");
        helper.assertTrue(!unharmed(golem) && golem.getDeltaMovement().lengthSqr() < 1.0e-6,
                "an unshakable mob should only take damage: " + golem.getDeltaMovement());
        finish(helper);
    }

    public static void iceBeamFreezesAndPutsOutFire(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 8, 6, 24, 4);
        become(helper, player, feet, "eyeguy");
        Husk burning = husk(helper, feet.offset(0, 0, 8));
        Husk past = husk(helper, feet.offset(0, 0, 10));
        Husk behind = husk(helper, feet.offset(0, 0, -4));
        burning.setSecondsOnFire(10);
        lookAtCentreOf(player, burning);
        useSecond(helper, player, "Ice Beam");
        ticks(player, 5);
        helper.assertFalse(unharmed(burning), "Ice Beam did no damage");
        helper.assertFalse(burning.isOnFire(), "Ice Beam left the fire burning");
        var slow = burning.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        helper.assertTrue(slow != null && slow.getAmplifier() >= 3, "Ice Beam did not slow");
        helper.assertTrue(burning.getTicksFrozen() >= burning.getTicksRequiredToFreeze(),
                "Ice Beam did not freeze");
        helper.assertTrue(unharmed(past), "Ice Beam went on past its target");
        helper.assertTrue(unharmed(behind), "Ice Beam hit behind");

        Husk far = husk(helper, feet.offset(6, 0, 22));
        Husk walled = husk(helper, feet.offset(-4, 0, 8));
        wall(helper, feet.offset(-3, 0, 4), feet.offset(-1, 3, 4));
        Wolf wolf = pet(helper, player, feet.offset(4, 0, 4));
        for (var target : List.of(far, walled, wolf)) {
            OmnitrixPowerService.forget(player);
            lookAtCentreOf(player, target);
            useSecond(helper, player, "Ice Beam");
            ticks(player, 5);
            helper.assertTrue(unharmed(target) && target.getTicksFrozen() == 0,
                    "Ice Beam reached a mob it should not, at " + target.blockPosition());
        }
        helper.assertTrue(helper.getBlockState(feet.offset(-2, 1, 4)).is(Blocks.STONE),
                "Ice Beam changed the wall");
        finish(helper);
    }

    private static List<Snowball> seeds(GameTestHelper helper, BlockPos feet) {
        return helper.getLevel()
            .getEntitiesOfClass(Snowball.class,
                    new AABB(helper.absolutePos(feet)).inflate(12, 30, 12));
    }

    public static void seedBombsBurstWithoutBreaking(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 4, 5, 9, 7);
        become(helper, player, feet, "wildvine");
        BlockPos wallFrom = feet.offset(-3, 0, 6);
        BlockPos wallTo = feet.offset(3, 4, 6);
        wall(helper, wallFrom, wallTo);
        Husk front = husk(helper, feet.offset(0, 0, 5));
        Husk hidden = husk(helper, feet.offset(0, 0, 7));
        Husk behind = husk(helper, feet.offset(0, 0, -3));
        Wolf wolf = pet(helper, player, feet.offset(1, 0, 5));
        Vec3 aim = Vec3.atBottomCenterOf(helper.absolutePos(feet.offset(0, 1, 5)));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, aim);
        useSecond(helper, player, "Seed Bombs");
        ticks(player, 6);
        List<Snowball> thrown = seeds(helper, feet);
        helper.assertTrue(thrown.size() == 3, "expected 3 seeds, got " + thrown.size());
        helper.assertTrue(thrown.stream().noneMatch(Snowball::shouldBeSaved),
                "a seed would be saved, and come back as a plain snowball");
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(seeds(helper, feet).isEmpty(), "a seed did not burst");
            helper.assertFalse(unharmed(front), "the seeds did no damage");
            helper.assertTrue(unharmed(wolf), "the seeds hurt a tamed pet");
            helper.assertTrue(unharmed(hidden), "a burst went through a wall");
            helper.assertTrue(unharmed(behind), "a burst reached too far");
            for (BlockPos pos : BlockPos.betweenClosed(wallFrom, wallTo)) {
                helper.assertTrue(helper.getBlockState(pos).is(Blocks.STONE),
                        "the seeds broke the wall");
            }
            finish(helper);
        });
    }

    public static void seedBombsThatNeverLandVanish(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 3, 3, 5, 6);
        become(helper, player, feet, "wildvine");
        useSecond(helper, player, "Seed Bombs");
        ticks(player, 6);
        List<Snowball> thrown = seeds(helper, feet);
        helper.assertTrue(thrown.size() == 3, "expected 3 seeds, got " + thrown.size());
        thrown.forEach(seed -> {
            seed.setNoGravity(true);
            seed.setDeltaMovement(Vec3.ZERO);
        });
        helper.startSequence()
            .thenExecuteAfter(80,
                    () -> helper.assertTrue(thrown.stream().allMatch(Snowball::isAlive),
                            "a seed vanished early"))
            .thenExecuteAfter(30, () -> {
                helper.assertTrue(thrown.stream().allMatch(Snowball::isRemoved),
                        "a seed outlived 100 ticks");
                finish(helper);
            })
            .thenSucceed();
    }

    public static void tornadoSpinSweepsAndThrows(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 7, 7, 10, 5);
        become(helper, player, feet, "xlr8");
        wall(helper, feet.offset(2, 0, 0), feet.offset(2, 3, 0));
        Husk front = husk(helper, feet.offset(0, 0, 3));
        Husk side = husk(helper, feet.offset(-3, 0, 0));
        Husk walled = husk(helper, feet.offset(3, 0, 0));
        Husk outside = husk(helper, feet.offset(0, 0, 7));
        Wolf wolf = pet(helper, player, feet.offset(0, 0, -3));
        IronGolem golem = still(helper, EntityType.IRON_GOLEM, feet.offset(3, 0, 3));
        useSecond(helper, player, "Tornado Spin");
        helper.assertTrue(!unharmed(front) && !unharmed(side), "Tornado Spin did no damage");
        helper.assertTrue(front.getDeltaMovement().x < -0.3,
                "the mob was not swept round: " + front.getDeltaMovement());
        helper.assertTrue(!unharmed(golem) && golem.getDeltaMovement().lengthSqr() < 1.0e-6,
                "an unshakable mob should only take damage: " + golem.getDeltaMovement());
        float[] last = {front.getHealth()};
        int[] hits = {1};
        long[] now = {overworldTime(player)};
        // from the next tick, so the mobs tick as often between two hits as they do in play
        helper.startSequence().thenIdle(1).thenExecuteFor(45, () -> {
            OmnitrixPowerService.tick(player, ++now[0]);
            if (front.getHealth() < last[0]) {
                hits[0]++;
            }
            last[0] = front.getHealth();
        }).thenExecute(() -> {
            helper.assertTrue(hits[0] == 4, "Tornado Spin hit " + hits[0] + " times, not 4");
            helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                    "Tornado Spin never ended");
            helper.assertTrue(front.getDeltaMovement().z > 0.8,
                    "the mob was not thrown out: " + front.getDeltaMovement());
            helper.assertTrue(unharmed(walled), "Tornado Spin went through a wall");
            helper.assertTrue(unharmed(outside), "Tornado Spin reached too far");
            helper.assertTrue(unharmed(wolf) && wolf.getDeltaMovement().lengthSqr() < 1.0e-6,
                    "Tornado Spin caught a tamed pet");
            front.setDeltaMovement(Vec3.ZERO);
            OmnitrixPowerService.cancelOngoing(player);
            ticks(player, 5);
            helper.assertTrue(front.getDeltaMovement().lengthSqr() < 1.0e-6,
                    "Tornado Spin ended twice: " + front.getDeltaMovement());
            finish(helper);
        }).thenSucceed();
    }

    public static void tornadoSpinLeavesNothingBehind(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 5, 5, 8, 5);
        become(helper, player, feet, "xlr8");
        Husk mob = husk(helper, feet.offset(0, 0, 3));

        useSecond(helper, player, "Tornado Spin");
        mob.setDeltaMovement(Vec3.ZERO);
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        assertEnded(helper, player, mob, true, "a revert");

        startSpin(helper, player, mob);
        OmnitrixService.onDimensionChange(player);
        // the test stays in one level, so the mob is still there to be let go
        assertEnded(helper, player, mob, true, "a dimension change");

        startSpin(helper, player, mob);
        helper.assertTrue(turnInto(player, "heatblast"), "could not switch form");
        ticks(player, 1);
        assertEnded(helper, player, mob, true, "another form");

        startSpin(helper, player, mob);
        OmnitrixService.forgetTransient(player);
        assertEnded(helper, player, mob, false, "a logout");

        startSpin(helper, player, mob);
        player.setHealth(0.0F);
        OmnitrixPowerService.cancelOngoing(player);
        assertEnded(helper, player, mob, false, "death");
        player.setHealth(player.getMaxHealth());
        finish(helper);
    }

    private static void startSpin(GameTestHelper helper, ServerPlayer player, Husk mob) {
        OmnitrixPowerService.forget(player);
        helper.assertTrue(turnInto(player, "xlr8"), "could not transform");
        mob.invulnerableTime = 0;
        mob.setHealth(mob.getMaxHealth());
        useSecond(helper, player, "Tornado Spin");
        helper.assertFalse(unharmed(mob), "Tornado Spin did not catch the mob");
        mob.setDeltaMovement(Vec3.ZERO);
    }

    /** Ended, thrown or left alone as asked, and nothing moves the mob afterwards. */
    private static void assertEnded(GameTestHelper helper, ServerPlayer player, Husk mob,
            boolean thrown, String after) {
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "Tornado Spin outlived " + after);
        helper.assertTrue(mob.getDeltaMovement().z > 0.8 == thrown,
                (thrown ? "no throw after " : "a throw after ") + after);
        mob.setDeltaMovement(Vec3.ZERO);
        OmnitrixPowerService.cancelOngoing(player);
        ticks(player, 10);
        helper.assertTrue(mob.getDeltaMovement().lengthSqr() < 1.0e-6,
                "something stayed behind after " + after);
    }

    public static void unshakableMobsOnlyTakeDamage(GameTestHelper helper, ServerPlayer player) {
        var listed = Stream.of(EntityTypesInit.VILGAX_ENTITY.get(), EntityTypesInit.SIXSIX.get(),
                EntityTypesInit.ZS_SKAYR_ENTITY.get(), EntityTypesInit.PRISON_WARDEN.get(),
                EntityTypesInit.DIAGON.get(), EntityTypesInit.DIAGON_TENTACLE.get(),
                EntityTypesInit.HEART_SHRINE.get(), EntityTypesInit.CRAB_ENTITY.get(),
                EntityType.WITHER, EntityType.ENDER_DRAGON, EntityType.WARDEN);
        listed.forEach(type -> helper.assertTrue(type.is(TagsInit.EntityTypes.UNSHAKABLE),
                type.toShortString() + " is not tagged unshakable"));

        BlockPos feet = arena(helper, 5, 4, 10, 5);
        become(helper, player, feet, "ripjaws");
        // the Kraab resists only part of a push, so it is the tag that holds it
        CrabEntity crab = still(helper, EntityTypesInit.CRAB_ENTITY.get(), feet.offset(0, 0, 3));
        IronGolem golem = still(helper, EntityType.IRON_GOLEM, feet.offset(-2, 0, 0));
        helper.assertTrue(PowerTargets.unshakable(golem), "full knockback resistance moved");
        useSecond(helper, player, "Tail Sweep");
        ticks(player, 5);
        for (var mob : List.of(crab, golem)) {
            helper.assertTrue(!unharmed(mob) && mob.getDeltaMovement().lengthSqr() < 1.0e-6,
                    mob.getType().toShortString() + " should only take damage: "
                            + mob.getDeltaMovement());
        }

        OmnitrixPowerService.forget(player);
        crab.invulnerableTime = 0;
        crab.setHealth(crab.getMaxHealth());
        become(helper, player, feet, "eyeguy");
        lookAtCentreOf(player, crab);
        useSecond(helper, player, "Ice Beam");
        ticks(player, 5);
        helper.assertTrue(!unharmed(crab) && crab.getDeltaMovement().lengthSqr() < 1.0e-6,
                "Ice Beam should only damage the Kraab");
        helper.assertTrue(
                !crab.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && crab.getTicksFrozen() == 0,
                "Ice Beam froze an unshakable mob");

        become(helper, player, feet, "wildvine");
        lookAtCentreOf(player, crab);
        helper.assertFalse(OmnitrixService.usePower(player), "Vine Grab pulled the Kraab");
        finish(helper);
    }

    public static void scanningDoesNotAgeAPower(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 3, 3, 8, 4);
        become(helper, player, feet, "ripjaws");
        Husk front = husk(helper, feet.offset(0, 0, 2));
        Wolf wolf = pet(helper, player, feet.offset(2, 0, 6));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        useSecond(helper, player, "Tail Sweep");
        player.setShiftKeyDown(true);
        for (int i = 0; i < 10; i++) {
            helper.assertTrue(
                    OmnitrixInteractions.scanEntity(player, wolf) == InteractionResult.PASS,
                    "a transformed player's scan did something");
        }
        player.setShiftKeyDown(false);
        ticks(player, 4);
        helper.assertTrue(unharmed(front), "scanning aged the running power");
        ticks(player, 1);
        helper.assertFalse(unharmed(front), "the tail never came round");
        finish(helper);
    }

    public static void heavyMobsKeepTheirOwnMotion(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 3, 3, 8, 4);
        become(helper, player, feet, "ripjaws");
        Husk heavy = husk(helper, feet.offset(0, 0, 2));
        heavy.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.9);
        useSecond(helper, player, "Tail Sweep");
        heavy.setDeltaMovement(0, 0, 2);
        ticks(player, 5);
        helper.assertTrue(!unharmed(heavy) && heavy.getDeltaMovement().z > 0.8,
                "a heavy mob was stopped in its tracks: " + heavy.getDeltaMovement());
        finish(helper);
    }

    /** A husk whose hurting back ends the attacker's power within the hit, as a fail-safe does. */
    private static Husk endsThePower(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        Husk husk = new Husk(EntityType.HUSK, helper.getLevel()) {
            @Override
            public boolean hurt(DamageSource source, float amount) {
                boolean hurt = super.hurt(source, amount);
                OmnitrixPowerService.cancelOngoing(player);
                return hurt;
            }
        };
        husk.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(pos)));
        husk.setNoAi(true);
        helper.assertTrue(helper.getLevel().addFreshEntity(husk), "could not add a husk");
        return husk;
    }

    public static void aHitThatEndsAPowerStopsIt(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 5, 5, 8, 12);
        become(helper, player, feet, "heatblast");
        List<Husk> mobs = Stream.of(-1, 0, 1)
            .map(x -> endsThePower(helper, player, feet.offset(x, 0, 2)))
            .toList();
        var powers = List.of(new String[] {"heatblast", "4"}, new String[] {"ripjaws", "5"},
                new String[] {"xlr8", "0"}, new String[] {"waybig", "12"});
        for (String[] power : powers) {
            OmnitrixPowerService.forget(player);
            become(helper, player, feet, power[0]);
            mobs.forEach(mob -> {
                mob.invulnerableTime = 0;
                mob.setHealth(mob.getMaxHealth());
                mob.clearFire();
                mob.setDeltaMovement(Vec3.ZERO);
            });
            useSecond(helper, player, power[0]);
            ticks(player, Integer.parseInt(power[1]));
            long hit = mobs.stream().filter(mob -> !unharmed(mob)).count();
            helper.assertTrue(hit == 1,
                    power[0] + ": the power went on after it had ended, hitting " + hit);
            helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                    power[0] + " is still running");
        }
        mobs.forEach(Husk::discard);
        finish(helper);
    }

    public static void wideMobsAreReachedByTheirEdge(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 6, 4, 17, 14);
        become(helper, player, feet, "ripjaws");
        Slime slime = still(helper, EntityType.SLIME, feet.offset(0, 0, 6));
        // a little over six blocks across, so its side is three blocks nearer than its middle
        slime.setSize(12, true);
        var powers = List.of(new int[] {6, 5}, new int[] {12, 12}, new int[] {7, 0});
        var forms = List.of("ripjaws", "waybig", "xlr8");
        for (int i = 0; i < forms.size(); i++) {
            OmnitrixPowerService.forget(player);
            become(helper, player, feet, forms.get(i));
            slime.moveTo(
                    Vec3.atBottomCenterOf(helper.absolutePos(feet.offset(0, 0, powers.get(i)[0]))));
            slime.invulnerableTime = 0;
            slime.setHealth(slime.getMaxHealth());
            useSecond(helper, player, forms.get(i));
            ticks(player, powers.get(i)[1]);
            helper.assertFalse(unharmed(slime), forms.get(i) + " missed the side of a wide mob");
        }
        OmnitrixPowerService.cancelOngoing(player);
        finish(helper);
    }

    public static void failSafeEndsARunningPower(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 5, 5, 8, 5);
        become(helper, player, feet, "xlr8");
        Husk mob = husk(helper, feet.offset(0, 0, 3));
        startSpin(helper, player, mob);

        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        helper.assertFalse(OmnitrixService.tryFailSafe(player, player.damageSources().generic()),
                "the fail-safe ran over a held totem");
        helper.assertTrue(OmnitrixPowerService.isSecondPowerRunning(player),
                "the totem ended the power");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

        mob.setDeltaMovement(Vec3.ZERO);
        helper.assertTrue(OmnitrixService.tryFailSafe(player, player.damageSources().generic()),
                "the fail-safe did not run");
        helper.assertTrue(OmnitrixService.snapshot(player).currentAlien() == null,
                "the player is still an alien");
        helper.assertTrue(player.getHealth() == OmnitrixService.FAIL_SAFE_HEALTH,
                "wrong fail-safe health: " + player.getHealth());
        assertEnded(helper, player, mob, true, "the fail-safe");
        finish(helper);
    }

    public static void everySecondPowerIsWired(GameTestHelper helper, ServerPlayer player) {
        JsonObject lang = english(helper);
        BlockPos feet = arena(helper, 4, 4, 8, 12);
        helper.assertTrue(Aliens.DATA.all().size() >= 18,
                "only " + Aliens.DATA.all().size() + " aliens loaded");
        var aliens = Aliens.DATA.all().keySet().stream().sorted().toList();
        List<Entity> bait = new ArrayList<>();
        for (ResourceLocation alien : aliens) {
            var second = Aliens.DATA.get(alien).orElseThrow().secondaryPower();
            helper.assertTrue(second.isPresent(), alien + " has no second power");
            AlienPower power = second.orElseThrow();
            String name = power.type().getPath();
            OmnitrixPowerService.forget(player);
            become(helper, player, feet, alien.getPath());
            // the dive is only for the air, and some want something to work on
            player.setOnGround(!name.equals("dive"));
            switch (name) {
                case "magnetic_pull" -> bait
                    .add(drop(helper, feet.offset(0, 0, 3), Items.IRON_INGOT));
                case "scent_track", "scare" -> bait.add(husk(helper, feet.offset(0, 0, 2)));
                case "take_over" -> {
                    IronGolem golem = still(helper, EntityType.IRON_GOLEM, feet.offset(0, 0, 3));
                    lookAtCentreOf(player, golem);
                    bait.add(golem);
                }
                case "recall_clones" -> {
                    DittoCloneEntity clone =
                            still(helper, EntityTypesInit.DITTO_CLONE.get(), feet.offset(0, 0, 2));
                    clone.setOwner(player.getUUID());
                    bait.add(clone);
                }
                default -> {
                }
            }
            useSecond(helper, player, name);
            helper.assertTrue(
                    OmnitrixPowerService.secondaryCooldownUntil(player)
                            - overworldTime(player) == power.cooldownTicks(),
                    name + " has the wrong cooldown");
            helper.assertTrue(OmnitrixPowerService.actionFor(power.type()) != null,
                    name + " has no clip action");
            helper.assertTrue(lang.has("power.bentenmod." + name), name + " has no name");
            helper.assertTrue(OmnitrixService.revert(player), "could not revert");
            bait.forEach(Entity::discard);
        }
        for (String message : List.of("flame_jet_wet", "stomp_airborne", "leap_airborne",
                "dive_grounded", "crystal_wall_no_room", "scent_track", "scent_track_none",
                "take_over_refused", "take_over_furnace")) {
            helper.assertTrue(lang.has("message.bentenmod." + message), message + " has no text");
        }
        helper.assertTrue(lang.has("block.bentenmod.crystal_wall"), "the wall has no name");
        helper.assertTrue(lang.has("hud.bentenmod.active"), "the HUD line has no text");
        OmnitrixPowerService.forget(player);
        seeds(helper, feet).forEach(Snowball::discard);
        finish(helper);
    }

    public static void leapLandsOnce(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 6, 5, 13, 8);
        become(helper, player, feet, "blitzwolfer");
        player.setOnGround(false);
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "leapt from the air");
        assertNoCooldown(helper, player, "a refused leap");
        player.setOnGround(true);
        Husk behind = husk(helper, feet.offset(0, 0, -2));
        Husk near = husk(helper, feet.offset(0, 0, 8));
        Husk far = husk(helper, feet.offset(0, 0, 12));
        Wolf wolf = pet(helper, player, feet.offset(-2, 0, 6));
        useSecond(helper, player, "Leap");
        ticks(player, 4);
        Vec3 leaving = player.getDeltaMovement();
        helper.assertTrue(leaving.z > 1.5 && leaving.y > 0.5, "Leap threw him " + leaving);

        // the server's own jump is off the ground before the client has moved at all
        player.setOnGround(false);
        ticks(player, 8);
        player.setOnGround(true);
        ticks(player, 8);
        helper.assertTrue(OmnitrixPowerService.isSecondPowerRunning(player) && unharmed(behind),
                "Leap landed where it took off");

        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(feet.offset(0, 2, 3))));
        ticks(player, 1);
        helper.assertTrue(unharmed(near), "Leap hit in the air");
        helper.assertFalse(DamageHooks.allowsDamage(player, player.damageSources().fall()),
                "a fall hurts in mid-leap");
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(feet.offset(0, 0, 6))));
        ticks(player, 1);
        float lost = near.getMaxHealth() - near.getHealth();
        helper.assertTrue(lost > 7.0F && lost <= 8.0F, "the landing did " + lost + " damage");
        helper.assertTrue(near.getDeltaMovement().z > 0, "the landing pushed nothing");
        helper.assertTrue(unharmed(behind) && unharmed(far), "the landing reached too far");
        helper.assertTrue(unharmed(wolf), "the landing hit a tamed pet");
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "Leap went on after landing");
        helper.assertTrue(DamageHooks.allowsDamage(player, player.damageSources().fall()),
                "falls stay harmless after the landing");
        near.invulnerableTime = 0;
        float after = near.getHealth();
        ticks(player, 5);
        helper.assertTrue(near.getHealth() == after, "the landing hit twice");
        OmnitrixService.revert(player);
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    public static void leapEndsCleanly(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 4, 4, 6, 8);
        become(helper, player, feet, "blitzwolfer");
        Vec3 ground = player.position();
        Husk near = husk(helper, feet.offset(0, 0, 2));
        // a jump that goes nowhere slams where he is, once a slow client has had time to report it
        useSecond(helper, player, "Leap");
        ticks(player, 32);
        helper.assertTrue(OmnitrixPowerService.isSecondPowerRunning(player) && unharmed(near),
                "a blocked leap gave up too soon");
        ticks(player, 33);
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "a blocked leap never landed");
        helper.assertFalse(unharmed(near), "a blocked leap did not hit");
        near.setHealth(near.getMaxHealth());
        near.invulnerableTime = 0;

        OmnitrixPowerService.forget(player);
        useSecond(helper, player, "Leap");
        ticks(player, 5);
        player.moveTo(ground.add(0, 5, 0));
        ticks(player, 70);
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "Leap never gave up on landing");
        helper.assertFalse(DamageHooks.allowsDamage(player, player.damageSources().fall()),
                "a fall hurts when the leap runs out in the air");
        player.moveTo(ground);
        ticks(player, 1);
        helper.assertTrue(DamageHooks.allowsDamage(player, player.damageSources().fall()),
                "falls stay harmless once he is down");
        helper.assertTrue(unharmed(near), "a leap that never landed hit");

        OmnitrixPowerService.forget(player);
        useSecond(helper, player, "Leap");
        ticks(player, 5);
        player.moveTo(ground.add(0, 5, 0));
        ticks(player, 201);
        helper.assertTrue(DamageHooks.allowsDamage(player, player.damageSources().fall()),
                "a leap protects from falls for ever");
        player.moveTo(ground);

        OmnitrixPowerService.forget(player);
        useSecond(helper, player, "Leap");
        ticks(player, 5);
        helper.setBlock(feet, Blocks.WATER);
        ticks(player, 1);
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "Leap went on in water");
        helper.assertTrue(unharmed(near), "landing in water hit");
        helper.setBlock(feet, Blocks.AIR);

        OmnitrixPowerService.forget(player);
        player.setOnGround(true);
        useSecond(helper, player, "Leap");
        ticks(player, 5);
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "Leap survived reverting");
        helper.assertTrue(DamageHooks.allowsDamage(player, player.damageSources().fall()),
                "the leap's fall protection survived reverting");
        ticks(player, 40);
        helper.assertTrue(unharmed(near), "a reverted leap still hit");
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    public static void diveBurstsOnWhatItMeets(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 5, 4, 14, 8);
        BlockPos up = feet.offset(0, 3, 0);
        become(helper, player, up, "stinkfly");
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "dived from the ground");
        assertNoCooldown(helper, player, "a refused dive");
        player.setOnGround(false);
        helper.setBlock(up, Blocks.WATER);
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "dived from water");
        helper.setBlock(up, Blocks.AIR);
        assertNoCooldown(helper, player, "a dive from water");

        Husk met = husk(helper, up.offset(0, 0, 6));
        IronGolem golem = still(helper, EntityType.IRON_GOLEM, up.offset(2, 0, 6));
        Husk far = husk(helper, up.offset(0, 0, 12));
        Wolf wolf = pet(helper, player, up.offset(-1, 0, 6));
        player.getAbilities().mayfly = true;
        useSecond(helper, player, "Dive");
        fly(player);
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "Dive flew on through what it met");
        float lost = met.getMaxHealth() - met.getHealth();
        helper.assertTrue(lost > 11.0F && lost <= 12.0F, "the dive did " + lost + " damage");
        helper.assertTrue(met.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the dive slowed nothing");
        helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "the burst missed the golem");
        helper.assertFalse(golem.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "the dive slowed an unshakable mob");
        helper.assertTrue(unharmed(far), "the burst reached too far");
        helper.assertTrue(unharmed(wolf), "the dive hit a tamed pet");
        helper.assertTrue(player.getAbilities().flying, "he did not come out hovering");
        helper.assertTrue(player.getDeltaMovement().horizontalDistanceSqr() == 0,
                "he did not stop");
        met.invulnerableTime = 0;
        float after = met.getHealth();
        ticks(player, 5);
        helper.assertTrue(met.getHealth() == after, "the burst hit twice");
        player.getAbilities().flying = false;
        OmnitrixService.revert(player);
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    public static void diveStopsAtWallsAndRunsOut(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 5, 4, 10, 8);
        BlockPos up = feet.offset(0, 3, 0);
        become(helper, player, up, "stinkfly");
        wall(helper, up.offset(-2, -1, 6), up.offset(2, 2, 6));
        player.setOnGround(false);
        useSecond(helper, player, "Dive");
        fly(player);
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "Dive did not end at a wall");
        double wallAt = helper.absolutePos(up.offset(0, 0, 6)).getZ();
        helper.assertTrue(player.getBoundingBox().maxZ <= wallAt, "he ended up in the wall");
        helper.assertTrue(player.getZ() > wallAt - 3, "Dive ended far short of the wall");

        BlockPos.betweenClosed(up.offset(-2, -1, 6), up.offset(2, 2, 6))
            .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        OmnitrixPowerService.forget(player);
        standAt(helper, player, up);
        player.setOnGround(false);
        // upwards, clear of anything an earlier test left up here
        player.setXRot(-40);
        useSecond(helper, player, "Dive");
        int flown = fly(player);
        helper.assertTrue(flown == 25, "Dive lasted " + flown + " ticks, not 25");

        OmnitrixPowerService.forget(player);
        standAt(helper, player, up);
        player.setOnGround(false);
        useSecond(helper, player, "Dive");
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "Dive survived reverting");
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    public static void shellGuardTakesLittleAndThrowsBack(GameTestHelper helper) {
        BlockPos feet = arena(helper, 4, 4, 6, 6);
        ServerPlayer player = survivor(helper, "shellPlayer", new ArrayList<>());
        become(helper, player, feet, "cannonbolt");
        Husk attacker = husk(helper, feet.offset(0, 0, 2));
        Wolf wolf = pet(helper, player, feet.offset(1, 0, 1));
        DamageSource melee = player.damageSources().mobAttack(attacker);
        float open = loss(helper, player, melee, 10.0F);
        float magic = loss(helper, player, player.damageSources().magic(), 10.0F);
        attacker.setDeltaMovement(Vec3.ZERO);

        useSecond(helper, player, "Shell Guard");
        float shut = loss(helper, player, melee, 10.0F);
        helper.assertTrue(Math.abs(shut - open * 0.2F) < 0.01F,
                "the shell let " + shut + " of " + open + " through");
        Vec3 thrown = attacker.getDeltaMovement();
        helper.assertTrue(thrown.z > 1.0 && thrown.y > 0.3, "the attacker moved " + thrown);
        attacker.setDeltaMovement(Vec3.ZERO);
        helper.assertFalse(player.hurt(melee, 10.0F), "a second hit landed at once");
        helper.assertTrue(attacker.getDeltaMovement().equals(Vec3.ZERO), "thrown back twice");
        helper.assertTrue(unharmed(attacker), "the shell hurt the attacker");
        float bypass = loss(helper, player, player.damageSources().magic(), 10.0F);
        helper.assertTrue(Math.abs(bypass - magic) < 0.01F, "the shell stopped magic");
        loss(helper, player, player.damageSources().mobAttack(wolf), 4.0F);
        helper.assertTrue(wolf.getDeltaMovement().horizontalDistanceSqr() < 1.0e-4,
                "the shell threw a tamed pet");

        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(
                speed.getModifier(BodyPowers.SHELL_SPEED_ID) != null && speed.getValue() == 0,
                "he can still walk");
        helper.assertFalse(player.getAttributes().save().toString().contains("Shell guard"),
                "the shell's modifier would be saved");
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        helper.assertTrue(speed.getModifier(BodyPowers.SHELL_SPEED_ID) == null,
                "the modifier survived reverting");
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "the shell survived reverting");
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    public static void shellGuardOpensAndRolls(GameTestHelper helper) {
        BlockPos feet = arena(helper, 4, 4, 6, 6);
        List<Packet<?>> sent = new ArrayList<>();
        ServerPlayer player = survivor(helper, "shellOpener", sent);
        become(helper, player, feet, "cannonbolt");
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        useSecond(helper, player, "Shell Guard");
        long cooldown = OmnitrixPowerService.secondaryCooldownUntil(player);
        // a key still held asks again every two ticks
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            OmnitrixService.useSecondaryPower(player);
        }).thenIdle(2).thenExecute(() -> {
            OmnitrixService.useSecondaryPower(player);
            helper.assertTrue(OmnitrixPowerService.isSecondPowerRunning(player),
                    "a held key opened the shell");
        }).thenIdle(10).thenExecute(() -> {
            sent.clear();
            helper.assertFalse(OmnitrixService.useSecondaryPower(player),
                    "opening the shell counted as a use");
            helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                    "a second press did not open the shell");
            helper.assertTrue(OmnitrixPowerService.secondaryCooldownUntil(player) == cooldown,
                    "opening the shell changed the cooldown");
            helper.assertTrue(speed.getModifier(BodyPowers.SHELL_SPEED_ID) == null,
                    "the modifier survived opening");
        }).thenIdle(2).thenExecute(() -> {
            OmnitrixService.useSecondaryPower(player);
        }).thenIdle(2).thenExecute(() -> {
            OmnitrixService.useSecondaryPower(player);
        }).thenIdle(2).thenExecute(() -> {
            OmnitrixService.useSecondaryPower(player);
            helper.assertFalse(
                    sent.stream().anyMatch(packet -> packet instanceof ClientboundSystemChatPacket),
                    "the press that opened the shell said something");
        }).thenIdle(10).thenExecute(() -> {
            OmnitrixService.useSecondaryPower(player);
            helper.assertTrue(
                    sent.stream().anyMatch(packet -> packet instanceof ClientboundSystemChatPacket),
                    "the next press did not say when it is ready");

            OmnitrixPowerService.forget(player);
            useSecond(helper, player, "Shell Guard");
            helper.assertTrue(OmnitrixService.usePower(player), "could not roll from the shell");
            helper.assertTrue(OmnitrixPowerService.isRolling(player), "Cannon Roll did not roll");
            helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                    "rolled with the shell still shut");
            helper.assertTrue(speed.getModifier(BodyPowers.SHELL_SPEED_ID) == null,
                    "the modifier survived the roll");
            OmnitrixService.revert(player);
            OmnitrixPowerService.forget(player);
            finish(helper);
        });
    }

    public static void climbAndHideLosesMobs(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 4, 4, 6, 6);
        become(helper, player, feet, "greymatter");
        Husk hunter = husk(helper, feet.offset(0, 0, 3));
        useSecond(helper, player, "Climb and Hide");
        helper.assertFalse(player.hasEffect(MobEffects.INVISIBILITY), "hidden without sneaking");
        hunter.setTarget(player);
        player.setShiftKeyDown(true);
        ticks(player, 1);
        helper.assertTrue(player.hasEffect(MobEffects.INVISIBILITY), "sneaking did not hide him");
        helper.assertTrue(hunter.getTarget() == null, "the mob kept its target");
        player.setShiftKeyDown(false);
        ticks(player, 1);
        helper.assertFalse(player.hasEffect(MobEffects.INVISIBILITY), "stayed hidden standing up");

        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 600));
        player.setShiftKeyDown(true);
        ticks(player, 1);
        player.setShiftKeyDown(false);
        ticks(player, 1);
        var potion = player.getEffect(MobEffects.INVISIBILITY);
        helper.assertTrue(potion != null && potion.getDuration() == 600, "his potion was cut");
        player.removeEffect(MobEffects.INVISIBILITY);

        climbs(helper, player, feet);
        player.setShiftKeyDown(true);
        ticks(player, 1);
        // neither thorns nor something shot earlier is a hit he deals now
        Arrow earlier = new Arrow(EntityType.ARROW, helper.getLevel());
        // in the air since before he began to cling
        earlier.tickCount = 100;
        helper.assertTrue(hunter.hurt(player.damageSources().thorns(player), 1.0F),
                "thorns did not land");
        hunter.invulnerableTime = 0;
        helper.assertTrue(hunter.hurt(player.damageSources().arrow(earlier, player), 1.0F),
                "the arrow's hit did not land");
        helper.assertTrue(OmnitrixPowerService.isSecondPowerRunning(player),
                "thorns or an arrow ended Climb and Hide");
        hunter.invulnerableTime = 0;
        helper.assertTrue(hunter.hurt(player.damageSources().playerAttack(player), 2.0F),
                "the hit did not land");
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "a hit did not end Climb and Hide");
        helper.assertFalse(player.hasEffect(MobEffects.INVISIBILITY), "he stayed hidden");

        OmnitrixPowerService.forget(player);
        useSecond(helper, player, "Climb and Hide");
        helper.assertFalse(DamageHooks.allowsDamage(player, player.damageSources().fall()),
                "a fall hurts while clinging");
        ticks(player, 1);
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                "Climb and Hide survived reverting");
        helper.assertFalse(player.hasEffect(MobEffects.INVISIBILITY), "hidden after reverting");
        player.setShiftKeyDown(false);
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    /** The movement the client makes, against a wall put in front of the player. */
    private static void climbs(GameTestHelper helper, ServerPlayer player, BlockPos feet) {
        player.setShiftKeyDown(false);
        player.setDeltaMovement(Vec3.ZERO);
        // what the world border gives: stopped, with no block there
        player.horizontalCollision = true;
        helper.assertFalse(WallClimbing.climb(player), "climbed with no block in the way");
        player.horizontalCollision = false;
        wall(helper, feet.offset(0, 0, 1), feet.offset(0, 4, 1));
        Vec3 before = player.position();
        BlockPos face = helper.absolutePos(feet.offset(0, 0, 1));
        player.setPos(before.x, before.y + 2, face.getZ() - player.getBbWidth() / 2);
        player.horizontalCollision = true;
        helper.assertTrue(WallClimbing.climb(player) && player.getDeltaMovement().y > 0,
                "walking into a wall did not climb it");
        player.horizontalCollision = false;
        player.setOnGround(false);
        player.setShiftKeyDown(true);
        player.setDeltaMovement(0, -0.5, 0);
        helper.assertTrue(WallClimbing.climb(player) && player.getDeltaMovement().y == 0,
                "sneaking did not hold on to the wall");
        player.setShiftKeyDown(false);
        player.setPos(before);
        player.setOnGround(true);
        player.setDeltaMovement(Vec3.ZERO);
    }

    public static void slipPastLetsHitsThrough(GameTestHelper helper) {
        BlockPos feet = arena(helper, 4, 4, 10, 6);
        ServerPlayer player = survivor(helper, "slipPlayer", new ArrayList<>());
        become(helper, player, feet, "snareoh");
        ServerLevel level = helper.getLevel();
        level.addNewPlayer(player);
        // a husk is the zombie that doesn't burn up here and set him alight
        Husk zombie = husk(helper, feet.offset(0, 0, 1));
        helper.assertTrue(zombie.doHurtTarget(player), "the zombie cannot hurt him anyway");
        player.invulnerableTime = 0;
        player.hurtTime = 0;
        player.setHealth(player.getMaxHealth());
        player.setDeltaMovement(Vec3.ZERO);

        useSecond(helper, player, "Slip Past");
        helper.assertFalse(zombie.doHurtTarget(player), "a zombie's blow landed");
        helper.assertTrue(
                player.getHealth() == player.getMaxHealth() && player.hurtTime == 0
                        && player.getDeltaMovement().equals(Vec3.ZERO),
                "the blow still moved or hurt him");
        zombie.discard();
        loss(helper, player, player.damageSources().explosion(null, null), 4.0F);
        loss(helper, player, player.damageSources().magic(), 4.0F);
        helper.assertTrue(OmnitrixPowerService.isSecondPowerRunning(player),
                "being hurt ended Slip Past");
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        Arrow through = shootAt(helper, player, feet);
        List<Arrow> fast = new ArrayList<>();
        helper.startSequence().thenIdle(10).thenExecute(() -> {
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "an arrow hurt him");
            helper.assertTrue(through.isAlive() && through.getZ() < player.getZ() - 1,
                    "the arrow did not fly on");
            through.discard();
            // one block thick, right behind him
            wall(helper, feet.offset(-1, 0, -1), feet.offset(1, 3, -1));
            fast.add(fastArrow(helper, feet, -0.1, 0));
            fast.add(fastArrow(helper, feet, 0.1, 2));
        }).thenIdle(5).thenExecute(() -> {
            double face = helper.absolutePos(feet).getZ();
            for (Arrow arrow : fast) {
                helper.assertTrue(Math.abs(arrow.getZ() - face) < 0.25,
                        "a fast arrow ended " + (arrow.getZ() - face) + " from the wall's face");
                arrow.discard();
            }
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "a fast arrow hurt him");
            BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 3, -1))
                .forEach(pos -> helper.setBlock(pos, Blocks.AIR));

            Husk husk = husk(helper, feet.offset(0, 0, 2));
            helper.assertTrue(husk.hurt(player.damageSources().playerAttack(player), 2.0F),
                    "the hit did not land");
            helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                    "a hit of his own did not end Slip Past");

            OmnitrixPowerService.forget(player);
            useSecond(helper, player, "Slip Past");
            lookAtCentreOf(player, husk);
            helper.assertTrue(OmnitrixService.usePower(player), "Bandage Grab caught nothing");
            helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                    "Bandage Grab did not end Slip Past");

            OmnitrixPowerService.forget(player);
            useSecond(helper, player, "Slip Past");
            helper.assertTrue(OmnitrixService.revert(player), "could not revert");
            helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                    "Slip Past survived reverting");
            husk.discard();
            player.invulnerableTime = 0;
            player.setYRot(0);
            player.setXRot(0);
            shootAt(helper, player, feet);
        }).thenIdle(10).thenExecute(() -> {
            helper.assertTrue(player.getHealth() < player.getMaxHealth(),
                    "arrows still miss him afterwards");
            OmnitrixPowerService.forget(player);
            level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            finish(helper);
        });
    }

    /** An arrow from four blocks in front, flying at the player's chest. */
    private static Arrow shootAt(GameTestHelper helper, ServerPlayer player, BlockPos feet) {
        ServerLevel level = helper.getLevel();
        BlockPos from = helper.absolutePos(feet.offset(0, 0, 4));
        Arrow arrow = new Arrow(level, from.getX() + 0.5, from.getY() + 1.0, from.getZ() + 0.5);
        arrow.shoot(0, 0.02, -1, 1.5F, 0);
        level.addFreshEntity(arrow);
        return arrow;
    }

    /** Four blocks a tick from just in front of him: more than he and the wall behind are deep. */
    private static Arrow fastArrow(GameTestHelper helper, BlockPos feet, double aside, int pierce) {
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(feet)).add(aside, 1.0, 1.5);
        Arrow arrow = new Arrow(helper.getLevel(), at.x, at.y, at.z);
        arrow.setPierceLevel((byte) pierce);
        arrow.shoot(0, 0, -1, 4.0F, 0);
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    public static void magneticPullBringsMetal(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 8, 4, 14, 6);
        become(helper, player, feet, "frankenstrike");
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "pulled with nothing there");
        assertNoCooldown(helper, player, "a pull with nothing to move");

        ServerLevel level = helper.getLevel();
        Husk plain = husk(helper, feet.offset(-4, 0, 4));
        Husk armoured = husk(helper, feet.offset(0, 0, 8));
        armoured.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        IronGolem golem = still(helper, EntityType.IRON_GOLEM, feet.offset(4, 0, 6));
        Wolf wolf = pet(helper, player, feet.offset(-2, 0, 6));
        wolf.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        CrabEntity crab = still(helper, EntityTypesInit.CRAB_ENTITY.get(), feet.offset(7, 0, 4));
        crab.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        Husk beyond = husk(helper, feet.offset(0, 0, 14));
        beyond.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        ItemEntity bread = drop(helper, feet.offset(2, 0, 3), Items.BREAD);
        ExperienceOrb orb = new ExperienceOrb(level, 0, 0, 0, 5);
        orb.setPos(Vec3.atCenterOf(helper.absolutePos(feet.offset(-1, 0, 3))));
        orb.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(orb);
        Arrow theirs = arrow(helper, feet.offset(1, 3, 5));
        Arrow own = arrow(helper, feet.offset(-1, 3, 5));
        own.setOwner(player);

        useSecond(helper, player, "Magnetic Pull");
        helper.assertTrue(armoured.getDeltaMovement().z < -0.3, "the armoured mob stayed put");
        helper.assertTrue(golem.getDeltaMovement().z < -0.3, "the iron golem stayed put");
        helper.assertTrue(bread.getDeltaMovement().z < -0.1, "the dropped item stayed put");
        helper.assertTrue(orb.getDeltaMovement().z < -0.1, "the experience stayed put");
        Vec3 dropped = theirs.getDeltaMovement();
        helper.assertTrue(dropped.z == 0 && dropped.y < 0, "the arrow flies on: " + dropped);
        helper.assertTrue(own.getDeltaMovement().z < -0.5, "his own arrow was stopped");
        helper.assertTrue(plain.getDeltaMovement().equals(Vec3.ZERO), "pulled a mob with no metal");
        helper.assertTrue(wolf.getDeltaMovement().equals(Vec3.ZERO), "pulled a tamed pet");
        helper.assertTrue(crab.getDeltaMovement().equals(Vec3.ZERO), "pulled an unshakable mob");
        helper.assertTrue(beyond.getDeltaMovement().equals(Vec3.ZERO), "pulled past 12 blocks");
        helper.assertTrue(unharmed(armoured) && unharmed(golem), "the pull did damage");
        List.of(bread, orb, theirs, own).forEach(Entity::discard);
        OmnitrixService.revert(player);
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    /**
     * @param roundTrip the loader's own snapshot packet, written to a buffer and read back
     */
    public static void runningPowerReachesTheClient(GameTestHelper helper, ServerPlayer player,
            UnaryOperator<OmnitrixSnapshot> roundTrip) {
        BlockPos feet = arena(helper, 3, 3, 4, 5);
        become(helper, player, feet, "cannonbolt");
        helper.assertTrue(OmnitrixService.snapshot(player).secondPowerUntil() == 0,
                "a power runs before the key");
        useSecond(helper, player, "Shell Guard");
        long until = overworldTime(player) + 60;
        OmnitrixSnapshot full = OmnitrixService.snapshot(player);
        OmnitrixSnapshot seen = OmnitrixService.trackingSnapshot(player);
        helper.assertTrue(full.secondPowerUntil() == until && seen.secondPowerUntil() == until,
                "the client is not told when the shell opens");
        helper.assertTrue(roundTrip.apply(full).equals(full), "the packet lost part of it");
        helper.assertTrue(roundTrip.apply(seen).equals(seen), "the tracking packet lost it");
        ticks(player, 60);
        helper.assertTrue(OmnitrixService.snapshot(player).secondPowerUntil() == 0,
                "the client still thinks the shell is shut");
        OmnitrixService.revert(player);
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    /** A real survival player: the fake ones cannot be hurt. */
    private static ServerPlayer survivor(GameTestHelper helper, String name, List<Packet<?>> sent) {
        ServerPlayer player = GameTestChecks.tickablePlayer(helper, name, sent);
        player.setGameMode(GameType.SURVIVAL);
        GameTestChecks.skipSpawnProtection(player);
        return player;
    }

    /** Health taken by one hit on a player at full health. */
    private static float loss(GameTestHelper helper, ServerPlayer player, DamageSource source,
            float amount) {
        player.invulnerableTime = 0;
        player.setHealth(player.getMaxHealth());
        helper.assertTrue(player.hurt(source, amount), source.getMsgId() + " did not land");
        return player.getMaxHealth() - player.getHealth();
    }

    /** Moves the player as its client would while the dive lasts, returning how many ticks. */
    private static int fly(ServerPlayer player) {
        int ticks = 0;
        while (ticks < 40 && OmnitrixPowerService.isSecondPowerRunning(player)) {
            ticks(player, 1);
            player.move(MoverType.SELF, player.getDeltaMovement());
            ticks++;
        }
        return ticks;
    }

    private static ItemEntity drop(GameTestHelper helper, BlockPos pos, Item item) {
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(pos));
        ItemEntity entity =
                new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(item), 0, 0, 0);
        helper.getLevel().addFreshEntity(entity);
        return entity;
    }

    /** An arrow in flight towards -Z, hanging where it is until the next tick. */
    private static Arrow arrow(GameTestHelper helper, BlockPos pos) {
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(pos));
        Arrow arrow = new Arrow(helper.getLevel(), at.x, at.y, at.z);
        arrow.setDeltaMovement(0, 0, -1);
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    public static void crystalWallStandsAndCrumbles(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 5, 4, 8, 7);
        become(helper, player, feet, "diamondhead");
        ServerLevel level = helper.getLevel();
        // the wall runs from x = 2 to x = -2, three blocks ahead
        BlockPos drop = feet.offset(2, -1, 3);
        helper.setBlock(drop, Blocks.AIR);
        helper.setBlock(drop.below(), Blocks.STONE);
        BlockPos water = feet.offset(1, 0, 3);
        helper.setBlock(water, Blocks.WATER);
        BlockPos step = feet.offset(0, 0, 3);
        helper.setBlock(step, Blocks.DIRT);
        helper.setBlock(step.above(), Blocks.GRASS);
        BlockPos chest = feet.offset(-1, 0, 3);
        helper.setBlock(chest, Blocks.CHEST);
        Husk standing = husk(helper, feet.offset(-2, 0, 3));
        Block crystal = BlockInit.CRYSTAL_WALL.get();

        useSecond(helper, player, "Crystal Wall");
        helper.assertTrue(countBlocks(helper, feet, crystal) == 0, "the wall rose with no wind-up");
        ticks(player, 7);
        List<BlockPos> placed = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            // down with the ground, up on the dirt and on the chest
            placed.add(drop.above(y));
            placed.add(step.above(y + 1));
            placed.add(chest.above(y + 1));
        }
        placed.forEach(pos -> helper.assertBlockPresent(crystal, pos));
        helper.assertTrue(countBlocks(helper, feet, crystal) == placed.size(),
                "the wall has " + countBlocks(helper, feet, crystal) + " blocks");
        helper.assertBlockPresent(Blocks.DIRT, step);
        helper.assertBlockPresent(Blocks.CHEST, chest);
        helper.assertBlockPresent(Blocks.WATER, water);
        helper.assertTrue(unharmed(standing), "the wall hurt the mob it met");

        BlockPos sample = helper.absolutePos(step.above());
        BlockState state = level.getBlockState(sample);
        helper.assertTrue(state.getPistonPushReaction() == PushReaction.BLOCK, "pistons move it");
        helper.assertTrue(state.getDestroySpeed(level, sample) == 5.0F, "wrong hardness");
        helper.assertTrue(crystal.getExplosionResistance() == 6.0F, "wrong blast resistance");
        helper.assertTrue(crystal.asItem() == Items.AIR, "it has an item");
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        helper.assertTrue(Block.getDrops(state, level, sample, null, player, silk).isEmpty(),
                "silk touch kept it");
        long saved = ChunkSerializer.write(level, level.getChunkAt(sample))
            .getList("block_ticks", Tag.TAG_COMPOUND)
            .stream()
            .map(CompoundTag.class::cast)
            .filter(tick -> tick.getString("i").equals("bentenmod:crystal_wall"))
            .filter(tick -> tick.getInt("x") == sample.getX() && tick.getInt("y") == sample.getY()
                    && tick.getInt("z") == sample.getZ())
            .count();
        helper.assertTrue(saved == 1, "the chunk does not save the wall's tick");

        // a random tick leaves one that still has its tick, and takes one that has lost it
        BlockPos lost = helper.absolutePos(drop);
        level.getBlockState(lost).randomTick(level, lost, level.random);
        helper.assertBlockPresent(crystal, drop);
        level.getBlockTicks().clearArea(new BoundingBox(lost));
        level.getBlockState(lost).randomTick(level, lost, level.random);
        helper.assertBlockPresent(Blocks.AIR, drop);

        helper.startSequence().thenIdle(CrystalWallBlock.LIFETIME_TICKS - 10).thenExecute(() -> {
            helper.assertBlockPresent(crystal, step.above());
        }).thenIdle(20).thenExecute(() -> {
            helper.assertTrue(countBlocks(helper, feet, crystal) == 0, "the wall did not crumble");
            helper.assertTrue(level
                .getEntitiesOfClass(ItemEntity.class, new AABB(sample).inflate(5),
                        item -> item.getItem().is(Items.AIR))
                .isEmpty(), "crumbling dropped something");
            helper.setBlock(water, Blocks.AIR);
            OmnitrixService.revert(player);
            OmnitrixPowerService.forget(player);
            finish(helper);
        }).thenSucceed();
    }

    private static int countBlocks(GameTestHelper helper, BlockPos feet, Block block) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-5, -2, -4), feet.offset(5, 6, 8))) {
            if (helper.getBlockState(pos).is(block)) {
                count++;
            }
        }
        return count;
    }

    public static void crystalWallSparesSoil(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 4, 4, 6, 7);
        become(helper, player, feet, "diamondhead");
        Block crystal = BlockInit.CRYSTAL_WALL.get();
        helper.setBlock(feet.offset(-2, -1, 3),
                Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        helper.setBlock(feet.offset(-1, -1, 3), Blocks.DIRT_PATH);
        helper.setBlock(feet.offset(3, -2, 3), Blocks.STONE);
        helper.setBlock(feet.offset(3, -1, 3), Blocks.SAND);
        helper.setBlock(feet.offset(3, 0, 3), Blocks.CACTUS);
        helper.setBlock(feet.offset(0, 0, 3), Blocks.SNOW);
        useSecond(helper, player, "Crystal Wall");
        helper.startSequence()
            .thenIdle(1)
            .thenExecuteFor(10, () -> ticks(player, 1))
            .thenExecute(() -> {
                helper.assertBlockPresent(crystal, feet.offset(0, 0, 3));
                helper.assertBlockPresent(crystal, feet.offset(1, 0, 3));
                for (int x : new int[] {-2, -1, 2}) {
                    helper.assertBlockNotPresent(crystal, feet.offset(x, 0, 3));
                }
                helper.assertBlockPresent(Blocks.FARMLAND, feet.offset(-2, -1, 3));
                helper.assertBlockPresent(Blocks.DIRT_PATH, feet.offset(-1, -1, 3));
                helper.assertBlockPresent(Blocks.CACTUS, feet.offset(3, 0, 3));
                OmnitrixService.revert(player);
                OmnitrixPowerService.forget(player);
                finish(helper);
            })
            .thenSucceed();
    }

    public static void takeOverDropsAnOldGrudge(GameTestHelper helper) {
        BlockPos feet = arena(helper, 7, 6, 10, 6);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = survivor(helper, "grudgeTaker", new ArrayList<>());
        become(helper, player, feet, "upgrade");
        level.addNewPlayer(player);
        // tall grass across his look, which must not keep him from the golem
        helper.setBlock(feet.offset(0, -1, 1), Blocks.DIRT);
        BlockState grass = Blocks.TALL_GRASS.defaultBlockState();
        helper.setBlock(feet.offset(0, 0, 1),
                grass.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(feet.offset(0, 1, 1),
                grass.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        // and a husk shut where neither of them can see it
        wall(helper, feet.offset(-7, 0, -6), feet.offset(-5, 3, -4));
        helper.setBlock(feet.offset(-6, 0, -5), Blocks.AIR);
        helper.setBlock(feet.offset(-6, 1, -5), Blocks.AIR);
        Husk shut = husk(helper, feet.offset(-6, 0, -5));
        IronGolem golem = GameTestChecks.spawn(helper, EntityType.IRON_GOLEM, feet.offset(0, 0, 6));
        helper.startSequence()
            // a mob hit on the tick it appears does not remember it
            .thenIdle(5)
            .thenExecute(() -> golem.hurt(player.damageSources().playerAttack(player), 1.0F))
            .thenWaitUntil(() -> helper.assertTrue(golem.getTarget() == player,
                    "the golem never turned on him"))
            .thenExecute(() -> {
                lookAtCentreOf(player, golem);
                BlockHitResult seen = level.clip(
                        new ClipContext(player.getEyePosition(), golem.getBoundingBox().getCenter(),
                                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
                helper.assertTrue(level.getBlockState(seen.getBlockPos()).is(Blocks.TALL_GRASS),
                        "the grass is not in the way");
                useSecond(helper, player, "Take Over");
            })
            // looked at before the power's tick, which would hide what the golem chose itself
            .thenExecuteFor(40, () -> {
                helper.assertTrue(golem.getTarget() != player, "the taken golem went back to him");
                helper.assertTrue(golem.getTarget() != shut, "it went for a husk nobody can see");
                ticks(player, 1);
            })
            .thenExecute(
                    () -> helper.assertTrue(OmnitrixService.revert(player), "could not revert"))
            .thenExecuteFor(40,
                    () -> helper.assertTrue(golem.getTarget() != player,
                            "the freed golem turned on him"))
            .thenExecute(() -> finish(helper))
            .thenSucceed();
    }

    public static void scareKeepsNoGrudge(GameTestHelper helper) {
        BlockPos feet = arena(helper, 10, 10, 10, 5);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = survivor(helper, "oldFoe", new ArrayList<>());
        become(helper, player, feet, "ghostfreak");
        level.addNewPlayer(player);
        Husk husk = GameTestChecks.spawn(helper, EntityType.HUSK, feet.offset(0, 0, 6));
        Cow free = GameTestChecks.spawn(helper, EntityType.COW, feet.offset(3, 0, 0));
        Cow tied = GameTestChecks.spawn(helper, EntityType.COW, feet.offset(-3, 0, 0));
        tied.setLeashedTo(
                GameTestChecks.spawn(helper, EntityType.ARMOR_STAND, feet.offset(-3, 0, -1)),
                false);
        Wolf sitting = GameTestChecks.spawn(helper, EntityType.WOLF, feet.offset(0, 0, -3));
        sitting.setTame(true);
        sitting.setOwnerUUID(UUID.randomUUID());
        sitting.setOrderedToSit(true);
        sitting.setInSittingPose(true);
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> husk.hurt(player.damageSources().playerAttack(player), 1.0F))
            .thenWaitUntil(() -> helper.assertTrue(husk.getTarget() == player && free.onGround()
                    && tied.onGround() && sitting.onGround(), "they are not ready to be scared"))
            .thenExecute(() -> {
                List.of(free, tied, sitting).forEach(mob -> mob.getNavigation().stop());
                useSecond(helper, player, "Scare");
                // only the power runs between these, so any path is one it gave. It looks for one
                // every 10 ticks, and now and then none of the spots it draws has ground
                for (int i = 0; i < 50; i++) {
                    ticks(player, 1);
                    helper.assertTrue(tied.getNavigation().isDone(),
                            "the leashed cow was sent off");
                    helper.assertTrue(sitting.getNavigation().isDone(),
                            "the sitting wolf was moved");
                }
                helper.assertFalse(free.getNavigation().isDone(), "the loose cow stayed");
            })
            .thenExecuteFor(40, () -> {
                helper.assertTrue(husk.getTarget() != player, "the husk he hit took him up again");
                ticks(player, 1);
            })
            .thenExecute(() -> finish(helper))
            .thenSucceed();
    }

    public static void powersTakeBackOnlyTheirOwn(GameTestHelper helper) {
        BlockPos feet = arena(helper, 6, 4, 8, 5);
        ServerLevel level = helper.getLevel();
        ServerPlayer first = survivor(helper, "firstFright", new ArrayList<>());
        ServerPlayer second = survivor(helper, "secondFright", new ArrayList<>());
        ServerPlayer victim = survivor(helper, "frightened", new ArrayList<>());
        become(helper, first, feet, "ghostfreak");
        become(helper, second, feet.offset(2, 0, 0), "ghostfreak");
        standAt(helper, victim, feet.offset(0, 0, 3));
        List.of(first, second, victim).forEach(level::addNewPlayer);
        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 0));
        var server = level.getServer();
        boolean pvp = server.isPvpAllowed();
        // the test server has it off, and a scare only takes players he may harm
        server.setPvpAllowed(true);
        useSecond(helper, first, "Scare");
        useSecond(helper, second, "Scare");
        server.setPvpAllowed(pvp);

        helper.assertTrue(OmnitrixService.revert(first), "could not revert");
        helper.assertTrue(victim.hasEffect(MobEffects.DARKNESS), "the other scare's went too");
        helper.assertTrue(OmnitrixService.revert(second), "could not revert");
        helper.assertFalse(victim.hasEffect(MobEffects.DARKNESS), "the darkness stayed");
        MobEffectInstance slow = victim.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        helper.assertTrue(slow != null && slow.getAmplifier() == 0 && slow.getDuration() > 500
                && !slow.isAmbient(), "his earlier slowness is now " + slow);

        OmnitrixPowerService.forget(first);
        become(helper, first, feet, "wildmutt");
        Husk marked = husk(helper, feet.offset(3, 0, 3));
        marked.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100));
        useSecond(helper, first, "Scent Track");
        helper.assertTrue(marked.getEffect(MobEffects.GLOWING).getDuration() > 100,
                "it was not marked");
        helper.assertTrue(OmnitrixService.revert(first), "could not revert");
        MobEffectInstance glow = marked.getEffect(MobEffects.GLOWING);
        helper.assertTrue(
                glow != null && !glow.isAmbient() && glow.isVisible() && glow.getDuration() <= 100,
                "its earlier glow is now " + glow);
        finish(helper);
    }

    public static void crystalWallNeedsRoom(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 4, 4, 6, 7);
        become(helper, player, feet, "diamondhead");
        Block crystal = BlockInit.CRYSTAL_WALL.get();
        useSecond(helper, player, "Crystal Wall");
        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        ticks(player, 10);
        helper.assertTrue(countBlocks(helper, feet, crystal) == 0,
                "the wall rose after he reverted");

        OmnitrixPowerService.forget(player);
        become(helper, player, feet, "diamondhead");
        wall(helper, feet.offset(-2, -1, 3), feet.offset(2, 4, 3));
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "raised a wall in stone");
        assertNoCooldown(helper, player, "a wall with no room");
        BlockPos.betweenClosed(feet.offset(-2, 0, 3), feet.offset(2, 4, 3))
            .forEach(pos -> helper.setBlock(pos, Blocks.AIR));

        player.getAbilities().mayBuild = false;
        helper.assertFalse(OmnitrixService.useSecondaryPower(player),
                "raised a wall without leave to build");
        player.getAbilities().mayBuild = true;
        OmnitrixService.revert(player);
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    public static void scentTrackShowsWhatIsNear(GameTestHelper helper) {
        BlockPos feet = arena(helper, 4, 4, 37, 6);
        List<Packet<?>> sent = new ArrayList<>();
        ServerPlayer player = survivor(helper, "scentPlayer", sent);
        become(helper, player, feet, "wildmutt");
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "smelt nothing");
        assertNoCooldown(helper, player, "a track with nothing there");

        wall(helper, feet.offset(-4, 0, 6), feet.offset(4, 4, 6));
        Husk near = husk(helper, feet.offset(0, 0, 3));
        Husk walled = husk(helper, feet.offset(0, 0, 9));
        Husk far = husk(helper, feet.offset(0, 0, 30));
        Husk beyond = husk(helper, feet.offset(0, 0, 36));
        Husk marked = husk(helper, feet.offset(2, 0, 3));
        marked.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600));
        Wolf wolf = pet(helper, player, feet.offset(-2, 0, 3));
        sent.clear();
        useSecond(helper, player, "Scent Track");
        for (Husk husk : List.of(near, walled, far)) {
            var glow = husk.getEffect(MobEffects.GLOWING);
            helper.assertTrue(glow != null && glow.getDuration() == 160, "a mob does not glow");
        }
        helper.assertFalse(beyond.hasEffect(MobEffects.GLOWING), "smelt past 32 blocks");
        helper.assertFalse(wolf.hasEffect(MobEffects.GLOWING), "his own pet glows");
        helper.assertTrue(
                sent.stream().anyMatch(packet -> says(packet, "message.bentenmod.scent_track", 4)),
                "the count was not 4");

        helper.assertTrue(OmnitrixService.revert(player), "could not revert");
        helper.assertFalse(near.hasEffect(MobEffects.GLOWING), "the glow survived reverting");
        helper.assertTrue(marked.getEffect(MobEffects.GLOWING).getDuration() == 600,
                "reverting took another glow off");
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    private static boolean says(Packet<?> packet, String key, Object argument) {
        return packet instanceof ClientboundSystemChatPacket chat && chat.overlay()
                && chat.content().getContents() instanceof TranslatableContents text
                && text.getKey().equals(key) && text.getArgs()[0].equals(argument);
    }

    public static void scareSendsMobsRunning(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 16, 16, 16, 5);
        // mobs pick where to flee up to 7 blocks above or below, and over a thin floor nearly every
        // pick is mid air; with ground under it, as on land, they set off in good time
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-16, -8, -16),
                feet.offset(16, -2, 16))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        become(helper, player, feet, "ghostfreak");
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "scared nobody");
        assertNoCooldown(helper, player, "a scare with nobody there");

        Husk husk = helper.spawn(EntityType.HUSK, feet.offset(0, 0, 3));
        Cow cow = helper.spawn(EntityType.COW, feet.offset(3, 0, 0));
        Villager villager = helper.spawn(EntityType.VILLAGER, feet.offset(-3, 0, 0));
        Creeper creeper = helper.spawn(EntityType.CREEPER, feet.offset(0, 0, -3));
        Husk distant = husk(helper, feet.offset(0, 0, 11));
        wall(helper, feet.offset(4, 0, 4), feet.offset(4, 3, 6));
        wall(helper, feet.offset(5, 0, 4), feet.offset(6, 3, 4));
        Husk hidden = husk(helper, feet.offset(5, 0, 5));
        CrabEntity boss = still(helper, EntityTypesInit.CRAB_ENTITY.get(), feet.offset(-5, 0, 5));
        Wolf wolf = pet(helper, player, feet.offset(-2, 0, -2));
        List<LivingEntity> scared = List.of(husk, cow, villager, creeper);
        List<Double> before =
                scared.stream().map(mob -> mob.position().distanceTo(player.position())).toList();
        List<Mob> calm = List.of(distant, hidden, boss, wolf);
        calm.forEach(mob -> mob.setTarget(player));
        husk.setTarget(player);
        creeper.setTarget(player);
        creeper.setSwellDir(1);

        useSecond(helper, player, "Scare");
        helper.assertTrue(husk.getTarget() == null, "the husk kept its target");
        helper.assertTrue(creeper.getSwellDir() < 0, "the creeper is still primed");
        calm.forEach(mob -> helper.assertTrue(mob.getTarget() == player,
                mob.getType().toShortString() + " should not have been scared"));
        helper.startSequence()
            .thenIdle(1)
            .thenExecuteFor(60, () -> ticks(player, 1))
            .thenExecute(() -> {
                for (int i = 0; i < scared.size(); i++) {
                    LivingEntity mob = scared.get(i);
                    double now = mob.position().distanceTo(player.position());
                    helper.assertTrue(now > before.get(i) + 2, mob.getType().toShortString()
                            + " only got from " + before.get(i) + " to " + now);
                }
                helper.assertTrue(husk.getTarget() == null, "the husk took him up again");
                helper.assertTrue(creeper.isAlive() && creeper.getSwellDir() < 0,
                        "the creeper swelled");
                helper.assertTrue(
                        player.getHealth() == player.getMaxHealth()
                                && scared.stream().allMatch(SecondPowerTestChecks::unharmed),
                        "the scare did damage");

                helper.assertTrue(OmnitrixService.revert(player), "could not revert");
                helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                        "Scare survived reverting");
                husk.setTarget(player);
                ticks(player, 5);
                helper.assertTrue(husk.getTarget() == player, "still scared after reverting");
                OmnitrixPowerService.forget(player);
                // these think for themselves, and would go after other tests' players
                scared.forEach(Entity::discard);
                finish(helper);
            })
            .thenSucceed();
    }

    public static void scareDarkensOtherPlayers(GameTestHelper helper) {
        BlockPos feet = arena(helper, 4, 4, 6, 5);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = survivor(helper, "scarer", new ArrayList<>());
        ServerPlayer other = survivor(helper, "scared", new ArrayList<>());
        become(helper, player, feet, "ghostfreak");
        standAt(helper, other, feet.offset(0, 0, 3));
        level.addNewPlayer(player);
        level.addNewPlayer(other);
        var server = level.getServer();
        boolean pvp = server.isPvpAllowed();
        server.setPvpAllowed(false);
        helper.assertFalse(OmnitrixService.useSecondaryPower(player),
                "scared a player he may not harm");
        assertNoCooldown(helper, player, "a scare with only a friend there");
        server.setPvpAllowed(true);
        useSecond(helper, player, "Scare");
        server.setPvpAllowed(pvp);
        for (var effect : List.of(MobEffects.DARKNESS, MobEffects.MOVEMENT_SLOWDOWN)) {
            var given = other.getEffect(effect);
            helper.assertTrue(given != null && given.getDuration() == 60,
                    "the other player has no " + effect.getDescriptionId());
        }
        helper.assertFalse(player.hasEffect(MobEffects.DARKNESS), "he scared himself");
        helper.assertTrue(other.getHealth() == other.getMaxHealth(), "the scare did damage");
        OmnitrixService.revert(player);
        helper.assertTrue(
                !other.hasEffect(MobEffects.DARKNESS)
                        && !other.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "leaving the form did not end the scare on the other player");
        OmnitrixPowerService.forget(player);
        level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        level.removePlayerImmediately(other, Entity.RemovalReason.DISCARDED);
        finish(helper);
    }

    public static void takeOverTurnsADrone(GameTestHelper helper) {
        BlockPos feet = arena(helper, 8, 6, 12, 7);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = survivor(helper, "droneTaker", new ArrayList<>());
        become(helper, player, feet, "upgrade");
        level.addNewPlayer(player);
        VilgaxDroneEntity drone =
                helper.spawn(EntityTypesInit.VILGAX_DRONE_ENTITY.get(), feet.offset(0, 1, 3));
        VilgaxDroneEntity spare =
                still(helper, EntityTypesInit.VILGAX_DRONE_ENTITY.get(), feet.offset(6, 1, -4));
        Husk zombie = husk(helper, feet.offset(0, 0, 8));
        Husk picked = husk(helper, feet.offset(-7, 0, 10));
        lookAtCentreOf(player, drone);
        useSecond(helper, player, "Take Over");
        helper.assertTrue(OmnitrixService.snapshot(player).secondPowerUntil() > 0,
                "the client is not told");
        helper.assertTrue(OmnitrixPowerService.protects(player, drone), "his powers still hit it");
        helper.assertTrue(drone.getTarget() == spare || drone.getTarget() == zombie,
                "it did not pick the nearest hostile");
        spare.discard();
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        helper.assertFalse(drone.doHurtTarget(player), "the drone can still hurt him");
        helper.startSequence().thenIdle(1).thenExecuteFor(100, () -> {
            ticks(player, 1);
            helper.assertTrue(drone.getTarget() == zombie, "it turned from the zombie");
        }).thenExecute(() -> {
            helper.assertFalse(unharmed(zombie), "the drone never hit the zombie");
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "it hurt him");

            picked.hurt(player.damageSources().playerAttack(player), 1.0F);
            ticks(player, 1);
            helper.assertTrue(drone.getTarget() == picked, "it ignores what he hits");
            picked.discard();
            zombie.discard();
            ticks(player, 10);
            helper.assertTrue(drone.getTarget() == null, "it kept a target with nothing there");

            helper.assertTrue(OmnitrixService.revert(player), "could not revert");
            assertFree(helper, player, drone);
            player.invulnerableTime = 0;
            helper.assertTrue(drone.doHurtTarget(player), "it is still harmless to him");

            OmnitrixPowerService.forget(player);
            become(helper, player, feet, "upgrade");
            drone.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(feet.offset(0, 1, 3))));
            lookAtCentreOf(player, drone);
            useSecond(helper, player, "Take Over");
            ticks(player, 399);
            helper.assertTrue(OmnitrixPowerService.isSecondPowerRunning(player), "ended early");
            ticks(player, 1);
            assertFree(helper, player, drone);
            drone.discard();
            OmnitrixPowerService.forget(player);
            level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            finish(helper);
        }).thenSucceed();
    }

    private static void assertFree(GameTestHelper helper, ServerPlayer player, Mob machine) {
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player), "still running");
        helper.assertFalse(OmnitrixPowerService.protects(player, machine), "still his");
        helper.assertTrue(machine.getTarget() == null, "it kept the target he gave it");
    }

    public static void takeOverTurnsAGolem(GameTestHelper helper) {
        BlockPos feet = arena(helper, 7, 6, 10, 6);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = survivor(helper, "golemTaker", new ArrayList<>());
        become(helper, player, feet, "upgrade");
        level.addNewPlayer(player);
        IronGolem golem = helper.spawn(EntityType.IRON_GOLEM, feet.offset(0, 0, 3));
        golem.setPlayerCreated(true);
        Cow cow = still(helper, EntityType.COW, feet.offset(0, 0, 7));
        IronGolem second = still(helper, EntityType.IRON_GOLEM, feet.offset(5, 0, -3));
        Wolf wolf = pet(helper, player, feet.offset(-5, 0, 0));
        anger(golem, player);
        lookAtCentreOf(player, golem);
        useSecond(helper, player, "Take Over");
        helper.assertTrue(golem.getPersistentAngerTarget() == null && golem.getTarget() == null,
                "it is still angry with him");
        helper.assertFalse(golem.doHurtTarget(player), "the golem can still hurt him");
        helper.assertFalse(golem.doHurtTarget(wolf), "the golem can hurt his pet");
        cow.hurt(player.damageSources().playerAttack(player), 1.0F);
        cow.invulnerableTime = 0;
        float struck = cow.getHealth();
        helper.startSequence()
            .thenIdle(1)
            .thenExecuteFor(80, () -> ticks(player, 1))
            .thenExecute(() -> {
                helper.assertTrue(cow.getHealth() < struck, "it never turned on what he picked");
                helper.assertTrue(player.getHealth() == player.getMaxHealth(), "it hurt him");

                // past the cooldown, with the power still running
                ticks(player, 300);
                lookAtCentreOf(player, second);
                useSecond(helper, player, "Take Over");
                helper.assertFalse(OmnitrixPowerService.protects(player, golem),
                        "the first was not freed");
                helper.assertTrue(golem.getTarget() == null, "the first kept its target");
                helper.assertTrue(OmnitrixPowerService.protects(player, second),
                        "the second is not his");

                anger(second, player);
                OmnitrixPowerService.forget(player);
                assertFree(helper, player, second);
                helper.assertTrue(
                        second.getPersistentAngerTarget() == null
                                && second.getRemainingPersistentAngerTime() == 0,
                        "its anger outlasted the power");
                List.of(golem, second).forEach(Entity::discard);
                OmnitrixService.revert(player);
                level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
                finish(helper);
            })
            .thenSucceed();
    }

    private static void anger(IronGolem golem, ServerPlayer player) {
        golem.setPersistentAngerTarget(player.getUUID());
        golem.setRemainingPersistentAngerTime(400);
        golem.setTarget(player);
    }

    public static void takeOverRefusesOtherThings(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 4, 4, 8, 5);
        become(helper, player, feet, "upgrade");
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "took over thin air");
        for (EntityType<? extends Mob> type : List.of(EntityTypesInit.TECHADON.get(),
                EntityTypesInit.VILGAX_ENTITY.get(), EntityType.COW)) {
            Mob mob = still(helper, type, feet.offset(0, 0, 4));
            lookAtCentreOf(player, mob);
            helper.assertFalse(OmnitrixService.useSecondaryPower(player),
                    "took over a " + type.toShortString());
            assertNoCooldown(helper, player, "a refused " + type.toShortString());
            mob.discard();
        }
        IronGolem far = still(helper, EntityType.IRON_GOLEM, feet.offset(0, 0, 4));
        wall(helper, feet.offset(-1, 0, 2), feet.offset(1, 4, 2));
        lookAtCentreOf(player, far);
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "took over through a wall");
        assertNoCooldown(helper, player, "a golem behind a wall");
        OmnitrixService.revert(player);
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    public static void takeOverFinishesAFurnace(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 4, 4, 6, 5);
        become(helper, player, feet, "upgrade");
        BlockPos spot = feet.offset(0, 1, 3);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(helper.absolutePos(spot)));
        // a furnace that is replaced pays out what it owes, and the orbs outlive the test
        GameTestChecks.atEnd(helper,
                () -> helper.getLevel()
                    .getEntitiesOfClass(ExperienceOrb.class,
                            new AABB(helper.absolutePos(spot)).inflate(8.0))
                    .forEach(Entity::discard));

        AbstractFurnaceBlockEntity furnace = furnace(helper, spot, Blocks.FURNACE, Items.RAW_IRON);
        useSecond(helper, player, "Take Over");
        assertStacks(helper, furnace, Items.RAW_IRON, 4, Items.IRON_INGOT, 1);
        var saved = furnace.saveWithoutMetadata();
        helper.assertTrue(saved.getCompound("RecipesUsed").getAllKeys().size() == 1,
                "no experience is owed");
        helper.assertTrue(saved.getShort("BurnTime") == 0, "the furnace was left burning");
        helper.assertFalse(helper.getBlockState(spot).getValue(AbstractFurnaceBlock.LIT),
                "the furnace looks lit");

        OmnitrixPowerService.forget(player);
        furnace.setItem(2, new ItemStack(Items.IRON_INGOT, 64));
        assertRefused(helper, player, furnace, "with the output full");
        assertStacks(helper, furnace, Items.RAW_IRON, 4, Items.IRON_INGOT, 64);
        furnace = furnace(helper, spot, Blocks.FURNACE, Items.STICK);
        assertRefused(helper, player, furnace, "with nothing to smelt");
        furnace = furnace(helper, spot, Blocks.FURNACE, Items.AIR);
        assertRefused(helper, player, furnace, "empty");
        furnace = furnace(helper, spot, Blocks.SMOKER, Items.RAW_IRON);
        assertRefused(helper, player, furnace, "smoking iron");

        for (var machine : List.of(Map.of(Blocks.SMOKER, Items.BEEF),
                Map.of(Blocks.BLAST_FURNACE, Items.RAW_IRON))) {
            var entry = machine.entrySet().iterator().next();
            furnace = furnace(helper, spot, entry.getKey(), entry.getValue());
            OmnitrixPowerService.forget(player);
            useSecond(helper, player, "Take Over");
            helper.assertTrue(
                    furnace.getItem(2).getCount() == 1 && furnace.getItem(0).getCount() == 4,
                    "nothing came out of it");
        }

        // a furnace already burning keeps its fire and its fuel
        furnace = furnace(helper, spot, Blocks.FURNACE, Items.RAW_IRON);
        furnace.setItem(1, new ItemStack(Items.COAL, 3));
        BlockPos at = helper.absolutePos(spot);
        AbstractFurnaceBlockEntity.serverTick(helper.getLevel(), at,
                helper.getLevel().getBlockState(at), furnace);
        int burning = furnace.saveWithoutMetadata().getShort("BurnTime");
        OmnitrixPowerService.forget(player);
        useSecond(helper, player, "Take Over");
        assertStacks(helper, furnace, Items.RAW_IRON, 4, Items.IRON_INGOT, 1);
        helper.assertTrue(furnace.getItem(1).getCount() == 2, "it used more fuel");
        helper.assertTrue(furnace.saveWithoutMetadata().getShort("BurnTime") == burning,
                "its fire changed");

        furnace = furnace(helper, spot, Blocks.FURNACE, Items.RAW_IRON);
        var locked = furnace.saveWithoutMetadata();
        locked.putString("Lock", "key");
        furnace.load(locked);
        assertRefused(helper, player, furnace, "when locked");
        assertStacks(helper, furnace, Items.RAW_IRON, 5, Items.AIR, 0);

        helper.setBlock(spot, Blocks.AIR);
        OmnitrixService.revert(player);
        OmnitrixPowerService.forget(player);
        finish(helper);
    }

    /** A new furnace with five of {@code input} and no fuel. */
    private static AbstractFurnaceBlockEntity furnace(GameTestHelper helper, BlockPos spot,
            Block block, Item input) {
        helper.setBlock(spot, Blocks.AIR);
        helper.setBlock(spot, block);
        var furnace = (AbstractFurnaceBlockEntity) helper.getBlockEntity(spot);
        furnace.setItem(0, input == Items.AIR ? ItemStack.EMPTY : new ItemStack(input, 5));
        return furnace;
    }

    private static void assertRefused(GameTestHelper helper, ServerPlayer player,
            AbstractFurnaceBlockEntity furnace, String when) {
        OmnitrixPowerService.forget(player);
        int input = furnace.getItem(0).getCount();
        int output = furnace.getItem(2).getCount();
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "finished a furnace " + when);
        assertNoCooldown(helper, player, "a furnace " + when);
        helper.assertTrue(
                furnace.getItem(0).getCount() == input && furnace.getItem(2).getCount() == output,
                "a furnace changed " + when);
    }

    private static void assertStacks(GameTestHelper helper, AbstractFurnaceBlockEntity furnace,
            Item input, int inputs, Item output, int outputs) {
        ItemStack in = furnace.getItem(0);
        ItemStack out = furnace.getItem(2);
        helper.assertTrue(
                in.is(input) && in.getCount() == inputs
                        && (outputs == 0 ? out.isEmpty()
                                : out.is(output) && out.getCount() == outputs),
                "the furnace holds " + in + " and " + out);
    }

    public static void recallTakesTheClonesBack(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 5, 5, 8, 5);
        become(helper, player, feet, "ditto");
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "recalled nobody");
        assertNoCooldown(helper, player, "a recall with no clones");

        helper.assertTrue(OmnitrixService.usePower(player), "Split failed");
        ServerLevel level = helper.getLevel();
        var clones =
                level.getEntitiesOfClass(DittoCloneEntity.class, player.getBoundingBox().inflate(8),
                        clone -> player.getUUID().equals(clone.getOwnerUUID()));
        helper.assertTrue(clones.size() == 2, "Split made " + clones.size());
        clones.get(0).setHealth(clones.get(0).getMaxHealth() / 2);
        DittoCloneEntity other =
                still(helper, EntityTypesInit.DITTO_CLONE.get(), feet.offset(3, 0, 3));
        other.setOwner(UUID.randomUUID());
        DittoCloneEntity distant =
                still(helper, EntityTypesInit.DITTO_CLONE.get(), feet.offset(0, 70, 0));
        distant.setOwner(player.getUUID());
        player.setHealth(2.0F);
        // recall has a cooldown of its own, not the split's
        OmnitrixPowerService.cancelOngoing(player);
        helper.assertTrue(OmnitrixService.useSecondaryPower(player), "Recall was refused");
        helper.assertTrue(Math.abs(player.getHealth() - 6.5F) < 0.01F,
                "he has " + player.getHealth() + " health, not 6.5");
        helper.assertTrue(clones.stream().allMatch(Entity::isRemoved), "a clone stayed out");
        helper.assertTrue(other.isAlive(), "took another's clone");
        helper.assertTrue(distant.isAlive(), "recalled from past 64 blocks");
        helper.assertTrue(
                OmnitrixPowerService.secondaryCooldownUntil(player) > overworldTime(player),
                "no cooldown");
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "ignored its cooldown");

        OmnitrixPowerService.forget(player);
        player.setHealth(player.getMaxHealth());
        DittoCloneEntity whole =
                still(helper, EntityTypesInit.DITTO_CLONE.get(), feet.offset(0, 0, 3));
        whole.setOwner(player.getUUID());
        useSecond(helper, player, "Recall");
        helper.assertTrue(player.getHealth() == player.getMaxHealth(), "healed past his maximum");
        OmnitrixService.revert(player);
        OmnitrixPowerService.forget(player);
        List.of(other, distant).forEach(Entity::discard);
        finish(helper);
    }

    public static void aShotWhileHiddenGivesHimAway(GameTestHelper helper, ServerPlayer player) {
        BlockPos feet = arena(helper, 3, 3, 14, 5);
        become(helper, player, feet, "greymatter");
        Husk target = husk(helper, feet.offset(0, 0, 12));
        ServerLevel level = helper.getLevel();
        looseArrow(helper, player, feet);
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            helper.assertTrue(unharmed(target), "the arrow landed too soon to prove anything");
            useSecond(helper, player, "Climb and Hide");
        }).thenExecuteFor(20, () -> ticks(player, 1)).thenExecute(() -> {
            helper.assertFalse(unharmed(target), "the first arrow missed");
            helper.assertTrue(OmnitrixPowerService.isSecondPowerRunning(player),
                    "an arrow already flying ended Climb and Hide");
            target.setHealth(target.getMaxHealth());
            target.invulnerableTime = 0;
            looseArrow(helper, player, feet);
        }).thenExecuteFor(20, () -> ticks(player, 1)).thenExecute(() -> {
            helper.assertFalse(unharmed(target), "the second arrow missed");
            helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                    "an arrow of his did not end Climb and Hide");

            OmnitrixPowerService.forget(player);
            become(helper, player, feet, "snareoh");
            target.invulnerableTime = 0;
            useSecond(helper, player, "Slip Past");
            Snowball ball = new Snowball(level, player);
            Vec3 at = target.position().add(0, 1, -2);
            ball.setPos(at.x, at.y, at.z);
            ball.shoot(0, 0, 1, 1.0F, 0);
            level.addFreshEntity(ball);
        }).thenExecuteFor(10, () -> ticks(player, 1)).thenExecute(() -> {
            helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(player),
                    "a snowball of his did not end Slip Past");
            OmnitrixService.revert(player);
            OmnitrixPowerService.forget(player);
            finish(helper);
        }).thenSucceed();
    }

    /** An arrow of the player's, flying level towards +Z from in front of him. */
    private static void looseArrow(GameTestHelper helper, ServerPlayer player, BlockPos feet) {
        Arrow arrow = new Arrow(helper.getLevel(), player);
        Vec3 from = Vec3.atBottomCenterOf(helper.absolutePos(feet)).add(0, 1, 1);
        arrow.setPos(from.x, from.y, from.z);
        arrow.setNoGravity(true);
        arrow.shoot(0, 0, 1, 1.0F, 0);
        helper.getLevel().addFreshEntity(arrow);
    }

    /** Read from the jar: a dedicated server does not load a mod's translations on both loaders. */
    private static JsonObject english(GameTestHelper helper) {
        try (InputStream in = SecondPowerTestChecks.class.getClassLoader()
            .getResourceAsStream("assets/bentenmod/lang/en_us.json")) {
            helper.assertTrue(in != null, "en_us.json is missing");
            Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8);
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
