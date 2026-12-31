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

import software.bernie.geckolib.core.animation.RawAnimation;
import net.minecraft.util.GsonHelper;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.nio.charset.StandardCharsets;
import java.io.InputStreamReader;
import java.io.IOException;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketStance;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.google.gson.JsonArray;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.Difficulty;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixService;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSavedData;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixPowerService;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketSeats;
import io.github.realyusufismail.bentenmod.alien.Aliens;
import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketDrive;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketBoxes;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketPartEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Cow;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import net.minecraft.Util;
import net.minecraft.network.protocol.game.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
import static io.github.realyusufismail.bentenmod.gametest.GameTestChecks.turnInto;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests for the parked, ridden and driven Rustbucket (#124), on land, water and lava. Each runs
 * in a batch of its own, on a floor high above the test grid. It is parked facing +Z unless a test
 * turns it.
 */
public final class RustbucketTestChecks {
    private RustbucketTestChecks() {}

    public static void rustbucketNeedsRoomToBePlaced(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        List<Packet<?>> sent = new ArrayList<>();
        ServerPlayer player = player(helper, "rvPlacer", feet.offset(0, 0, -7), sent);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.RUSTBUCKET.get()));

        for (int wall : new int[] {4, -4}) {
            helper.setBlock(feet.offset(0, 0, wall), Blocks.STONE);
            assertRefused(helper, player, sent, feet, "a wall at " + wall);
            helper.setBlock(feet.offset(0, 0, wall), Blocks.AIR);
        }
        floor(helper, feet, 1, 6, Blocks.AIR);
        assertRefused(helper, player, sent, feet, "no ground under the nose");
        floor(helper, feet, 1, 6, Blocks.STONE);

        place(helper, player, feet);
        RustbucketEntity parked = only(helper, feet);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "placing kept the item");
        helper.assertTrue(player.getUUID().equals(parked.owner()), "the placer doesn't own it");
        helper.assertTrue(parked.getYRot() == 0.0F, "it doesn't face away from him");
        parked.discard();

        // close enough that the tail would land on him
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.RUSTBUCKET.get()));
        standAt(helper, player, feet.offset(0, 0, -2));
        place(helper, player, feet);
        RustbucketEntity slid = only(helper, feet);
        helper.assertTrue(slid.boxes().stream().noneMatch(player.getBoundingBox()::intersects),
                "it landed on the player");
        done(helper, feet);
    }

    public static void rustbucketPartsFollowAndForward(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = owner(helper, vehicle, feet);
        double diagonal = RustbucketBoxes.SPACING / Math.sqrt(2);
        helper.runAtTickTime(2, () -> {
            assertParts(helper, vehicle, new Vec3(0, 0, RustbucketBoxes.SPACING));
            vehicle.setYRot(45.0F);
        });
        helper.runAtTickTime(4, () -> {
            assertParts(helper, vehicle, new Vec3(-diagonal, 0, diagonal));
            vehicle.setYRot(90.0F);
        });
        helper.runAtTickTime(6, () -> {
            assertParts(helper, vehicle, new Vec3(-RustbucketBoxes.SPACING, 0, 0));
            vehicle.setYRot(0.0F);
        });
        helper.runAtTickTime(8, () -> {
            RustbucketPartEntity front = vehicle.part(RustbucketBoxes.FRONT);
            RustbucketPartEntity rear = vehicle.part(RustbucketBoxes.REAR);
            helper.assertTrue(front.isPickable() && front.canBeCollidedWith(),
                    "a part isn't solid");
            helper.assertTrue(front.hurt(damage(helper), 10.0F), "a hit on a part did nothing");
            assertHealth(helper, vehicle, 190.0F);
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT));
            owner.interactOn(rear, InteractionHand.MAIN_HAND);
            assertHealth(helper, vehicle, 200.0F);

            // backing up takes the front box through where the rear part is
            double z = vehicle.getZ();
            vehicle.move(MoverType.SELF, new Vec3(0, 0, -2.5));
            helper.assertTrue(Math.abs(vehicle.getZ() - z + 2.5) < 1.0E-6,
                    "its own parts stopped it after " + (z - vehicle.getZ()));
            done(helper, feet);
        });
    }

    public static void rustbucketBlastCountsOnce(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        helper.runAtTickTime(3, () -> {
            RustbucketPartEntity front = vehicle.part(RustbucketBoxes.FRONT);
            RustbucketPartEntity rear = vehicle.part(RustbucketBoxes.REAR);
            DamageSource source = damage(helper);
            vehicle.hurt(source, 10.0F);
            front.hurt(source, 16.0F);
            rear.hurt(source, 12.0F);
            assertHealth(helper, vehicle, 184.0F);

            vehicle.setHealth(RustbucketEntity.MAX_HEALTH);
            Vec3 blast = vehicle.position().add(3.0, 0.5, RustbucketBoxes.SPACING);
            float largest = 0.0F;
            float sum = 0.0F;
            for (Entity box : List.of(vehicle, front, rear)) {
                float dealt = blastDamage(blast, 4.0F, box);
                largest = Math.max(largest, dealt);
                sum += dealt;
            }
            helper.assertTrue(sum > largest && largest > 0, "the blast only reaches one box");
            helper.getLevel()
                .explode(null, blast.x, blast.y, blast.z, 4.0F, Level.ExplosionInteraction.NONE);
            assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH - largest);
            done(helper, feet);
        });
    }

    public static void rustbucketBecomesAWreck(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = owner(helper, vehicle, feet);
        vehicle.storage().setItem(7, new ItemStack(Items.DIAMOND, 3));
        vehicle.hurt(damage(helper), 500.0F);
        helper.assertTrue(!vehicle.isRemoved() && vehicle.isWreck(), "it isn't a wreck");
        assertHealth(helper, vehicle, 0.0F);
        helper.assertTrue(vehicle.storage().getItem(7).getCount() == 3, "the wreck lost its load");

        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 5));
        owner.interactOn(vehicle, InteractionHand.MAIN_HAND);
        owner.interactOn(vehicle, InteractionHand.MAIN_HAND);
        assertHealth(helper, vehicle, 40.0F);
        helper.assertTrue(vehicle.isWreck(), "it works again below 50 health");
        owner.interactOn(vehicle, InteractionHand.MAIN_HAND);
        assertHealth(helper, vehicle, 60.0F);
        helper.assertFalse(vehicle.isWreck(), "it is still a wreck at 60 health");
        helper.assertTrue(owner.getMainHandItem().getCount() == 2, "each repair takes one ingot");
        // once working it stays so below 50
        vehicle.hurt(damage(helper), 30.0F);
        helper.assertFalse(vehicle.isWreck(), "damage above zero wrecked it");
        done(helper, feet);
    }

    public static void rustbucketSavesEverything(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = owner(helper, vehicle, feet);
        vehicle.storage().setItem(0, new ItemStack(Items.DIAMOND, 5));
        vehicle.storage().setItem(53, new ItemStack(Items.APPLE, 2));
        vehicle.setHealth(77.0F);
        vehicle.setEnergy(33.0F);
        vehicle.setMissilePod(true);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.PLUMBER_BADGE.get()));
        owner.interactOn(vehicle, InteractionHand.MAIN_HAND);
        vehicle.rememberGround(vehicle.position().add(1.0, 0.0, 2.0));
        vehicle.setCustomName(Component.literal("Rust Bucket III"));

        CompoundTag saved = vehicle.saveWithoutId(new CompoundTag());
        saved.putBoolean("Adrift", true);
        RustbucketEntity loaded = load(helper, saved);
        CompoundTag again = loaded.saveWithoutId(new CompoundTag());
        ListTag remembered = again.getList("LastGround", Tag.TAG_DOUBLE);
        helper.assertTrue(remembered.size() == 3
                && remembered.equals(saved.getList("LastGround", Tag.TAG_DOUBLE))
                && again.getBoolean("Adrift"), "the last ground or adrift didn't survive");
        helper.assertTrue(
                loaded.hasCustomName()
                        && "Rust Bucket III".equals(loaded.getCustomName().getString()),
                "the name didn't survive");
        helper.assertTrue(
                loaded.storage().getItem(0).is(Items.DIAMOND)
                        && loaded.storage().getItem(0).getCount() == 5
                        && loaded.storage().getItem(53).getCount() == 2,
                "the storage didn't survive");
        helper.assertTrue(loaded.health() == 77.0F && loaded.energy() == 33.0F
                && loaded.hasMissilePod() && !loaded.isWreck(),
                "health, energy or pod didn't survive");
        helper.assertTrue(owner.getUUID().equals(loaded.owner()) && loaded.isShared(),
                "owner or sharing didn't survive");

        vehicle.setHealth(0.0F);
        vehicle.setHealth(30.0F);
        RustbucketEntity wreck = load(helper, vehicle.saveWithoutId(new CompoundTag()));
        helper.assertTrue(wreck.isWreck() && wreck.health() == 30.0F,
                "a half repaired wreck didn't survive");

        CompoundTag broken = new CompoundTag();
        broken.putString("Health", "lots");
        broken.putFloat("Energy", Float.NaN);
        broken.putString("Items", "none");
        broken.putIntArray("Owner", new int[] {1, 2});
        ListTag ground = new ListTag();
        ground.add(DoubleTag.valueOf(1.0));
        broken.put("LastGround", ground);
        for (CompoundTag tag : List.of(new CompoundTag(), broken)) {
            RustbucketEntity fresh = load(helper, tag);
            helper.assertTrue(
                    fresh.health() == RustbucketEntity.MAX_HEALTH
                            && fresh.energy() == RustbucketEntity.MAX_ENERGY && !fresh.isWreck()
                            && !fresh.hasMissilePod() && !fresh.isShared() && fresh.owner() == null
                            && fresh.storage().isEmpty(),
                    "broken data didn't load as a new vehicle: " + tag);
        }
        done(helper, feet);
    }

    public static void rustbucketOwnerRules(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = owner(helper, vehicle, feet);
        ServerPlayer stranger = player(helper, "rvStranger", feet.offset(3, 0, 1));
        var server = helper.getLevel().getServer();
        boolean pvp = server.isPvpAllowed();
        helper.runAtTickTime(3, () -> {
            server.setPvpAllowed(true);
            try {
                sneakUse(stranger, vehicle);
                helper.assertFalse(stranger.containerMenu instanceof ChestMenu,
                        "a stranger opened a locked vehicle");
                useBadge(stranger, vehicle);
                helper.assertFalse(vehicle.isShared(), "a stranger shared it");
                sneakHit(stranger, vehicle);
                helper.assertTrue(!vehicle.isRemoved() && count(stranger) == 0,
                        "a stranger packed it");
                helper.assertTrue(vehicle.health() < RustbucketEntity.MAX_HEALTH,
                        "with PvP on a stranger's hit does no damage");

                server.setPvpAllowed(false);
                float health = vehicle.health();
                sneakHit(stranger, vehicle);
                assertHealth(helper, vehicle, health);

                useBadge(owner, vehicle);
                helper.assertTrue(vehicle.isShared(), "the owner couldn't share it");
                sneakUse(stranger, vehicle);
                helper.assertTrue(
                        stranger.containerMenu instanceof ChestMenu
                                && stranger.containerMenu.stillValid(stranger),
                        "a stranger couldn't open a shared vehicle");
                sneakHit(stranger, vehicle);
                helper.assertFalse(vehicle.isRemoved(), "sharing let a stranger pack it");
                useBadge(owner, vehicle);
                helper.assertFalse(stranger.containerMenu.stillValid(stranger),
                        "the menu stayed usable after sharing was switched off");

                sneakUse(owner, vehicle);
                helper.assertTrue(owner.containerMenu.stillValid(owner),
                        "the owner's menu is invalid");
                standAt(helper, owner, feet.offset(3, 0, 16));
                helper.assertFalse(owner.containerMenu.stillValid(owner),
                        "the menu stayed usable from far away");

                // through a part, as through the vehicle itself
                RustbucketPartEntity front = vehicle.part(RustbucketBoxes.FRONT);
                stranger.closeContainer();
                sneakUse(stranger, front);
                helper.assertFalse(stranger.containerMenu instanceof ChestMenu,
                        "a stranger opened it through a part");
                useBadge(stranger, front);
                helper.assertFalse(vehicle.isShared(), "a stranger shared it through a part");
                health = vehicle.health();
                sneakHit(stranger, front);
                helper.assertTrue(!vehicle.isRemoved() && count(stranger) == 0,
                        "a stranger packed it through a part");
                assertHealth(helper, vehicle, health);

                Vec3 blast = vehicle.position().add(3.0, 0.5, RustbucketBoxes.SPACING);
                helper.getLevel()
                    .explode(stranger, blast.x, blast.y, blast.z, 4.0F,
                            Level.ExplosionInteraction.NONE);
                assertHealth(helper, vehicle, health);
                server.setPvpAllowed(true);
                helper.getLevel()
                    .explode(stranger, blast.x, blast.y, blast.z, 4.0F,
                            Level.ExplosionInteraction.NONE);
                helper.assertTrue(vehicle.health() < health, "the blast never reached it");
            } finally {
                server.setPvpAllowed(pvp);
            }
            done(helper, feet);
        });
    }

    public static void rustbucketPacksOnlyWhenEmpty(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = owner(helper, vehicle, feet);
        vehicle.storage().setItem(0, new ItemStack(Items.DIAMOND));
        vehicle.setHealth(120.0F);
        vehicle.setEnergy(40.0F);
        vehicle.setMissilePod(true);
        vehicle.setCustomName(Component.literal("Rust Bucket III"));

        sneakHit(owner, vehicle);
        owner.getAbilities().instabuild = true;
        sneakHit(owner, vehicle);
        owner.getAbilities().instabuild = false;
        helper.assertTrue(!vehicle.isRemoved() && count(owner) == 0 && !vehicle.storage().isEmpty(),
                "it packed with something in it");
        assertHealth(helper, vehicle, 120.0F);
        owner.getAbilities().instabuild = true;
        owner.setShiftKeyDown(false);
        owner.attack(vehicle);
        owner.getAbilities().instabuild = false;
        helper.assertTrue(!vehicle.isRemoved() && vehicle.health() < 120.0F,
                "a creative hit should be a normal hit");

        vehicle.storage().clearContent();
        vehicle.setHealth(120.0F);
        // every slot but the empty hand is taken
        for (int slot = 0; slot < owner.getInventory().items.size(); slot++) {
            if (slot != owner.getInventory().selected) {
                owner.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
        }
        sneakHit(owner, vehicle);
        helper.assertTrue(vehicle.isRemoved() && count(owner) == 1, "the owner couldn't pack it");
        helper.assertTrue(items(helper, feet, ItemInit.RUSTBUCKET.get()).isEmpty(),
                "a second item dropped");

        ItemStack packed = owner.getMainHandItem();
        standAt(helper, owner, feet.offset(0, 0, -7));
        owner.setShiftKeyDown(false);
        helper.assertTrue(packed.is(ItemInit.RUSTBUCKET.get()), "the item isn't in his hand");
        place(helper, owner, feet);
        RustbucketEntity again = only(helper, feet);
        helper.assertTrue(
                again.health() == 120.0F && again.energy() == 40.0F && again.hasMissilePod()
                        && !again.isWreck() && again.storage().isEmpty()
                        && "Rust Bucket III".equals(again.getCustomName().getString()),
                "the item lost its state");

        again.hurt(damage(helper), 500.0F);
        standAt(helper, owner, feet.offset(3, 0, 0));
        sneakHit(owner, again);
        helper.assertTrue(again.isRemoved(), "a wreck didn't pack");
        standAt(helper, owner, feet.offset(0, 0, -7));
        owner.setShiftKeyDown(false);
        place(helper, owner, feet);
        helper.assertTrue(only(helper, feet).isWreck(), "packing repaired the wreck");
        done(helper, feet);
    }

    public static void rustbucketPacksOnce(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = owner(helper, vehicle, feet);
        helper.runAtTickTime(3, () -> {
            RustbucketPartEntity front = vehicle.part(RustbucketBoxes.FRONT);
            // the item goes to the first slot, so the hand that hits stays empty
            owner.getInventory().selected = 5;
            sneakHit(owner, vehicle);
            sneakHit(owner, vehicle);
            sneakHit(owner, front);
            helper.assertTrue(count(owner) == 1, "got " + count(owner) + " items");
            helper.assertTrue(items(helper, feet, ItemInit.RUSTBUCKET.get()).isEmpty(),
                    "another item dropped");
            done(helper, feet);
        });
    }

    public static void rustbucketIgnoresHoppers(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        helper.setBlock(feet.below(), Blocks.HOPPER);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.storage().setItem(0, new ItemStack(Items.DIAMOND, 5));
        helper.runAtTickTime(40, () -> {
            HopperBlockEntity hopper = (HopperBlockEntity) helper.getBlockEntity(feet.below());
            helper.assertTrue(hopper.isEmpty(), "the hopper took from a locked vehicle");
            helper.assertTrue(vehicle.storage().getItem(0).getCount() == 5, "items went missing");
            done(helper, feet);
        });
    }

    public static void rustbucketReturnsFromTheVoid(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        Vec3[] ground = new Vec3[1];
        double below = helper.getLevel().getMinBuildHeight() - 70;
        vehicle.storage().setItem(0, new ItemStack(Items.DIAMOND));
        helper.runAtTickTime(5, () -> {
            ground[0] = vehicle.position();
            vehicle.setPos(vehicle.getX(), below, vehicle.getZ());
        });
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(!vehicle.isRemoved() && vehicle.position().equals(ground[0]),
                    "it isn't back on its ground: " + vehicle.position());
            helper.assertTrue(vehicle.isWreck() && !vehicle.storage().isEmpty(),
                    "it should come back wrecked, with its load");
            // and again, with that ground dug away
            floor(helper, feet, -6, 8, Blocks.AIR);
            vehicle.setPos(vehicle.getX(), below, vehicle.getZ());
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(vehicle.position().equals(ground[0]),
                    "with no ground it should hang where it was: " + vehicle.position());
            done(helper, feet);
        });
    }

    public static void rustbucketRestsAcrossAGap(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        floor(helper, feet, -1, 1, Blocks.AIR);
        RustbucketEntity vehicle = park(helper, feet.above(2));
        double floor = helper.absolutePos(feet).getY();
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(Math.abs(vehicle.getY() - floor) < 1.0E-6 && vehicle.onGround(),
                    "it should rest on nose and tail: " + (vehicle.getY() - floor));
            floor(helper, feet, -6, -2, Blocks.AIR);
        });
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(Math.abs(vehicle.getY() - floor) < 1.0E-6,
                    "the nose alone should hold it: " + (vehicle.getY() - floor));
            floor(helper, feet, 2, 8, Blocks.AIR);
        });
        helper.runAtTickTime(60, () -> helper.assertTrue(vehicle.getY() < floor - 1.0E-3,
                "it should start to fall within half a second"));
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(vehicle.getY() < floor - 1.0, "with no ground it should fall");
            done(helper, feet);
        });
    }

    public static void rustbucketLeavesNoParts(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity discarded = park(helper, feet);
        RustbucketEntity[] current = new RustbucketEntity[1];
        helper.runAtTickTime(3, () -> {
            assertPartCount(helper, feet, 2);
            helper.assertTrue(
                    parts(helper, feet).stream().noneMatch(part -> part.save(new CompoundTag())),
                    "a part would be saved with its chunk");
            discarded.discard();
            assertPartCount(helper, feet, 0);
            current[0] = park(helper, feet);
            current[0].storage().setItem(0, new ItemStack(Items.DIAMOND, 4));
        });
        helper.runAtTickTime(6, () -> {
            assertPartCount(helper, feet, 2);
            current[0].kill();
            assertPartCount(helper, feet, 0);
            helper.assertTrue(items(helper, feet, Items.DIAMOND).stream()
                .mapToInt(item -> item.getItem().getCount())
                .sum() == 4, "/kill should drop the contents");
            current[0] = park(helper, feet);
        });
        helper.runAtTickTime(9, () -> {
            // as a chunk does: saved, taken out without remove(), and loaded again
            CompoundTag saved = new CompoundTag();
            helper.assertTrue(current[0].save(saved), "it isn't saved with its chunk");
            current[0].setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            RustbucketEntity reloaded = load(helper, saved);
            reloaded.setUUID(current[0].getUUID());
            helper.getLevel().addFreshEntity(reloaded);
            current[0] = reloaded;
        });
        helper.runAtTickTime(14, () -> {
            assertPartCount(helper, feet, 2);
            helper.assertTrue(
                    parts(helper, feet).stream().allMatch(part -> part.vehicle() == current[0]),
                    "a part belongs to the old vehicle");
            done(helper, feet);
        });
    }

    public static void rustbucketIgnoresFishingRods(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer angler = player(helper, "rvAngler", feet.offset(5, 0, 0));
        angler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FISHING_ROD));
        FishingHook hook = new FishingHook(angler, helper.getLevel(), 0, 0);
        GameTestChecks.atEnd(helper, hook::discard);
        Vec3[] parked = new Vec3[1];
        helper.runAtTickTime(3, () -> {
            parked[0] = vehicle.position();
            hook.setPos(parked[0].add(2.5, 1.5, 0.0));
            hook.setDeltaMovement(-0.5, 0.0, 0.0);
            helper.getLevel().addFreshEntity(hook);
        });
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(hook.getHookedIn() == vehicle, "the hook didn't catch it");
            hook.retrieve(angler.getMainHandItem());
            helper.assertTrue(vehicle.getDeltaMovement().x > 0.1, "the rod didn't pull");
        });
        helper.runAtTickTime(40, () -> assertStayed(helper, feet, vehicle, parked[0]));
    }

    public static void rustbucketIgnoresBlasts(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.setOwner(UUID.randomUUID());
        ServerPlayer stranger = player(helper, "rvBomber", feet.offset(5, 0, 5));
        var server = helper.getLevel().getServer();
        boolean pvp = server.isPvpAllowed();
        server.setPvpAllowed(false);
        GameTestChecks.atEnd(helper, () -> server.setPvpAllowed(pvp));
        Vec3[] parked = new Vec3[1];
        helper.runAtTickTime(3, () -> {
            parked[0] = vehicle.position();
            Vec3 blast = parked[0].add(3.0, 0.5, 0.0);
            PrimedTnt tnt = new PrimedTnt(helper.getLevel(), blast.x, blast.y, blast.z, stranger);
            helper.getLevel()
                .explode(tnt, blast.x, blast.y, blast.z, 4.0F, Level.ExplosionInteraction.NONE);
            helper.assertTrue(vehicle.getDeltaMovement().x < -0.1, "the blast didn't push");
            assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH);
        });
        helper.runAtTickTime(30, () -> assertStayed(helper, feet, vehicle, parked[0]));
    }

    public static void rustbucketIgnoresWater(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        // a rim, or the water runs off the floor and down into the world
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-6, 0, -8), feet.offset(6, 0, 8))) {
            if (Math.abs(pos.getX() - feet.getX()) == 6
                    || Math.abs(pos.getZ() - feet.getZ()) == 8) {
                helper.setBlock(pos, Blocks.STONE);
            }
        }
        GameTestChecks.atEnd(helper,
                () -> BlockPos.betweenClosed(feet.offset(-6, 0, -8), feet.offset(6, 0, 8))
                    .forEach(pos -> helper.setBlock(pos, Blocks.AIR)));
        RustbucketEntity vehicle = park(helper, feet);
        Vec3[] parked = new Vec3[1];
        helper.runAtTickTime(3, () -> {
            parked[0] = vehicle.position();
            helper.setBlock(feet.offset(-3, 0, 0), Blocks.WATER);
        });
        helper.runAtTickTime(60, () -> {
            BlockPos under = helper.absolutePos(feet);
            var flow = helper.getLevel().getFluidState(under).getFlow(helper.getLevel(), under);
            helper.assertTrue(vehicle.isInWater() && flow.x > 0, "no water flows past it");
            assertStayed(helper, feet, vehicle, parked[0]);
        });
    }

    public static void rustbucketBoxesMatchTheClient(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        helper.runAtTickTime(2, () -> vehicle.setYRot(37.3F));
        helper.runAtTickTime(4, () -> {
            float sent = new ClientboundAddEntityPacket(vehicle).getYRot();
            assertParts(helper, vehicle,
                    Vec3.directionFromRotation(0.0F, sent).scale(RustbucketBoxes.SPACING));
            done(helper, feet);
        });
    }

    public static void rustbucketPiercedCountsOnce(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        List<Arrow> bolts = new ArrayList<>();
        GameTestChecks.atEnd(helper, () -> bolts.forEach(Entity::discard));
        // 3 blocks a tick and 2 base damage
        float bolt = 6.0F;
        helper.runAtTickTime(3, () -> bolts.add(shootAlong(helper, vehicle)));
        helper.runAtTickTime(10, () -> {
            assertPierced(helper, vehicle, bolts.get(0));
            assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH - bolt);
            bolts.add(shootAlong(helper, vehicle));
        });
        helper.runAtTickTime(17, () -> {
            assertPierced(helper, vehicle, bolts.get(1));
            assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH - 2 * bolt);
            done(helper, feet);
        });
    }

    public static void rustbucketForgetsAnotherDimension(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.rememberGround(vehicle.position());
        CompoundTag saved = vehicle.saveWithoutId(new CompoundTag());
        saved.putBoolean("Adrift", true);
        saved.putString("GroundDimension", "minecraft:the_nether");
        CompoundTag again = load(helper, saved).saveWithoutId(new CompoundTag());
        helper.assertFalse(again.contains("LastGround"), "it kept ground from another dimension");
        helper.assertFalse(again.getBoolean("Adrift"), "it stayed adrift in another dimension");
        done(helper, feet);
    }

    public static void rustbucketOnlyOperatorsBypass(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.setOwner(UUID.randomUUID());
        ServerPlayer creative = player(helper, "rvCreative", feet.offset(3, 0, 1));
        creative.getAbilities().instabuild = true;
        sneakUse(creative, vehicle);
        helper.assertFalse(creative.containerMenu instanceof ChestMenu,
                "creative mode opened a locked vehicle");
        useBadge(creative, vehicle);
        helper.assertFalse(vehicle.isShared(), "creative mode shared it");
        sneakHit(creative, vehicle);
        helper.assertTrue(!vehicle.isRemoved() && count(creative) == 0, "creative mode packed it");

        ServerPlayer operator = player(helper, "rvOperator", feet.offset(3, 0, -1));
        var ops = helper.getLevel().getServer().getPlayerList().getOps();
        ops.add(new ServerOpListEntry(operator.getGameProfile(), 2, false));
        GameTestChecks.atEnd(helper, () -> ops.remove(operator.getGameProfile()));
        sneakUse(operator, vehicle);
        helper.assertTrue(operator.containerMenu instanceof ChestMenu,
                "an operator couldn't open it");
        operator.closeContainer();
        useBadge(operator, vehicle);
        helper.assertTrue(vehicle.isShared(), "an operator couldn't share it");
        sneakHit(operator, vehicle);
        helper.assertTrue(vehicle.isRemoved() && count(operator) == 1,
                "an operator couldn't pack it");
        done(helper, feet);
    }

    public static void rustbucketPacksWhenWeak(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = owner(helper, vehicle, feet);
        owner.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 1));
        helper.assertTrue(owner.getAttributeValue(Attributes.ATTACK_DAMAGE) == 0.0,
                "his bare hand still does damage");
        helper.runAtTickTime(3, () -> {
            // the item goes to the first slot, so the hand that hits stays empty
            owner.getInventory().selected = 5;
            sneakHit(owner, vehicle.part(RustbucketBoxes.FRONT));
            helper.assertTrue(vehicle.isRemoved() && count(owner) == 1,
                    "he couldn't pack it by a part");

            RustbucketEntity second = park(helper, feet);
            second.setOwner(owner.getUUID());
            sneakHit(owner, second);
            sneakHit(owner, second);
            helper.assertTrue(second.isRemoved() && count(owner) == 2, "got " + count(owner));
            helper.assertTrue(items(helper, feet, ItemInit.RUSTBUCKET.get()).isEmpty(),
                    "another item dropped");
            done(helper, feet);
        });
    }

    public static void rustbucketSharesStorage(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity[] vehicle = {park(helper, feet)};
        ServerPlayer owner = owner(helper, vehicle[0], feet);
        ServerPlayer friend = player(helper, "rvFriend", feet.offset(3, 0, 2));
        helper.getLevel().addNewPlayer(owner);
        helper.getLevel().addNewPlayer(friend);
        useBadge(owner, vehicle[0]);
        vehicle[0].storage().setItem(0, new ItemStack(Items.DIAMOND, 5));
        helper.runAtTickTime(3, () -> {
            sneakUse(owner, vehicle[0]);
            sneakUse(friend, vehicle[0]);
            helper.assertTrue(
                    owner.containerMenu instanceof ChestMenu
                            && friend.containerMenu instanceof ChestMenu,
                    "they couldn't both open it");
            friend.containerMenu.clicked(0, 0, ClickType.QUICK_MOVE, friend);
            owner.containerMenu.clicked(0, 0, ClickType.PICKUP, owner);
            helper.assertTrue(owner.containerMenu.getCarried().isEmpty(),
                    "the owner took what was already gone");
            helper.assertTrue(
                    diamonds(owner) == 0 && diamonds(friend) == 5 && vehicle[0].storage().isEmpty(),
                    "the diamonds were copied or lost");
            sneakHit(owner, vehicle[0]);
            helper.assertTrue(vehicle[0].isRemoved(), "it didn't pack");
        });
        helper.runAtTickTime(6, () -> {
            assertClosed(helper, owner, "packing");
            assertClosed(helper, friend, "packing");
            vehicle[0] = park(helper, feet);
            vehicle[0].setOwner(owner.getUUID());
            vehicle[0].storage().setItem(0, new ItemStack(Items.DIAMOND, 3));
            // still sneaking from the hit, he would open it instead of sharing it
            owner.setShiftKeyDown(false);
            useBadge(owner, vehicle[0]);
        });
        helper.runAtTickTime(9, () -> {
            sneakUse(owner, vehicle[0]);
            sneakUse(friend, vehicle[0]);
            var menu = friend.containerMenu;
            helper.assertTrue(menu instanceof ChestMenu, "the friend couldn't open the second");
            vehicle[0].kill();
            helper.assertFalse(menu.stillValid(friend), "the menu outlived the vehicle");
            helper.assertFalse(menu.getSlot(0).hasItem(), "a dropped item is still inside");
        });
        helper.runAtTickTime(12, () -> {
            assertClosed(helper, owner, "killing");
            assertClosed(helper, friend, "killing");
            int dropped = items(helper, feet, Items.DIAMOND).stream()
                .mapToInt(item -> item.getItem().getCount())
                .sum();
            helper.assertTrue(diamonds(owner) + diamonds(friend) + dropped == 8,
                    "want 8 diamonds, found " + (diamonds(owner) + diamonds(friend) + dropped));
            done(helper, feet);
        });
    }

    public static void rustbucketSeatsEveryForm(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.setOwner(UUID.randomUUID());
        List<ResourceLocation> refused = new ArrayList<>();
        int seated = 0;
        for (ResourceLocation alien : Aliens.DATA.all().keySet().stream().sorted().toList()) {
            List<Packet<?>> sent = new ArrayList<>();
            ServerPlayer player = rider(helper, "rvForm", feet.offset(3, 0, 0), sent);
            wear(player);
            helper.assertTrue(OmnitrixService.transform(player, alien), "no " + alien);
            player.interactOn(vehicle, InteractionHand.MAIN_HAND);
            if (player.getVehicle() == vehicle) {
                vehicle.positionRider(player);
                assertEyes(helper, vehicle, player, alien.getPath());
                seated++;
            } else {
                refused.add(alien);
                helper.assertTrue(told(sent, "message.bentenmod.rustbucket_too_big"),
                        alien + " wasn't told why");
            }
            helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        }
        helper.assertTrue(refused.equals(List.of(BenTenMod.getModIdAndName("waybig"))),
                "refused " + refused);
        helper.assertTrue(seated == Aliens.DATA.all().size() - 1, seated + " forms sat down");
        ServerPlayer human = rider(helper, "rvHuman", feet.offset(3, 0, 0), new ArrayList<>());
        board(helper, human, vehicle);
        helper.runAtTickTime(4, () -> {
            assertEyes(helper, vehicle, human, "a human");
            done(helper, feet);
        });
    }

    public static void rustbucketEjectsAGiant(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        wear(owner);
        helper.runAtTickTime(3, () -> {
            helper.assertTrue(turnInto(owner, "waybig"), "he couldn't transform in his seat");
        });
        helper.runAtTickTime(5, () -> {
            helper.assertTrue(owner.getVehicle() == null && vehicle.getPassengers().isEmpty(),
                    "Way Big is still aboard");
            assertOutside(helper, vehicle, owner);
            owner.interactOn(vehicle, InteractionHand.MAIN_HAND);
            helper.assertTrue(owner.getVehicle() == null, "Way Big got back in");
            done(helper, feet);
        });
    }

    public static void rustbucketKeepsRiderThroughTimeout(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        wear(owner);
        helper.runAtTickTime(2, () -> {
            helper.assertTrue(turnInto(owner, "greymatter"), "he couldn't transform in his seat");
        });
        helper.runAtTickTime(4, () -> {
            helper.assertTrue(owner.getBbHeight() < 1.0F, "he isn't Grey Matter");
            assertEyes(helper, vehicle, owner, "Grey Matter");
            OmnitrixService.tick(owner, GameTestChecks.overworldTime(owner) + 1_000_000L);
        });
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(owner.getBbHeight() > 1.7F, "he didn't time out");
            helper.assertTrue(owner.getVehicle() == vehicle, "timing out took his seat");
            assertEyes(helper, vehicle, owner, "after timing out");
            done(helper, feet);
        });
    }

    public static void rustbucketExitsToTheFreeSide(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        // facing +Z, the driver's door is on the +X side
        Vec3 door = getOut(helper, vehicle, owner);
        helper.assertTrue(door.x > 1.4 && door.z > 1.5 && door.y < 0.01,
                "not by his door: " + door);

        BlockPos from = feet.offset(2, 0, -6);
        BlockPos to = feet.offset(2, 2, 6);
        fill(helper, from, to, Blocks.STONE);
        Vec3 other = getOut(helper, vehicle, owner);
        helper.assertTrue(other.x < -1.4 && other.y < 0.01, "not by the other side: " + other);
        fill(helper, from, to, Blocks.AIR);

        for (var hazard : List.of(Blocks.LAVA, Blocks.AIR)) {
            fill(helper, feet.offset(2, -1, -6), feet.offset(3, -1, 6), hazard);
            Vec3 away = getOut(helper, vehicle, owner);
            helper.assertTrue(away.x < -1.4, "got out over " + hazard + " at " + away);
            fill(helper, feet.offset(2, -1, -6), feet.offset(3, -1, 6), Blocks.STONE);
        }

        fill(helper, from, to, Blocks.STONE);
        fill(helper, feet.offset(-2, 0, -6), feet.offset(-2, 2, 6), Blocks.STONE);
        Vec3 rear = getOut(helper, vehicle, owner);
        helper.assertTrue(rear.z < -3.8 && rear.y < 0.01, "not by the rear: " + rear);

        fill(helper, feet.offset(-1, 0, -4), feet.offset(1, 2, -4), Blocks.STONE);
        fill(helper, feet.offset(-1, 0, 4), feet.offset(1, 2, 4), Blocks.STONE);
        Vec3 roof = getOut(helper, vehicle, owner);
        helper.assertTrue(Math.abs(roof.y - RustbucketBoxes.HEIGHT) < 0.01,
                "boxed in, not on the roof: " + roof);
        done(helper, feet);
    }

    public static void rustbucketShieldsRiders(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        ServerPlayer friend = seatedRider(helper, "rvFriend", vehicle, feet);
        ServerPlayer stranger =
                rider(helper, "rvStranger", feet.offset(-3, 0, 0), new ArrayList<>());
        Husk husk = GameTestChecks.still(helper, EntityType.HUSK, feet.offset(3, 0, 2));
        float blow = (float) husk.getAttributeValue(Attributes.ATTACK_DAMAGE);
        var sources = helper.getLevel().damageSources();
        MinecraftServer server = helper.getLevel().getServer();

        float health = vehicle.health();
        helper.assertFalse(husk.doHurtTarget(owner), "a husk's blow landed");
        assertHealth(helper, vehicle, health - blow);
        Arrow arrow = new Arrow(helper.getLevel(), husk);
        assertShielded(helper, vehicle, owner, sources.arrow(arrow, husk), 6.0F);
        assertShielded(helper, vehicle, owner, sources.explosion(null, null), 7.0F);
        assertShielded(helper, vehicle, owner, sources.indirectMagic(arrow, husk), 4.0F);

        // the vehicle takes the blow as it was struck, before difficulty makes more of it
        Husk another = GameTestChecks.still(helper, EntityType.HUSK, feet.offset(-3, 0, 2));
        Difficulty difficulty = helper.getLevel().getDifficulty();
        health = vehicle.health();
        server.setDifficulty(Difficulty.HARD, true);
        try {
            another.doHurtTarget(owner);
        } finally {
            server.setDifficulty(difficulty, true);
        }
        assertHealth(helper, vehicle, health - blow);

        // the test server has PvP off
        boolean pvp = server.isPvpAllowed();
        try {
            server.setPvpAllowed(true);
            for (DamageSource inside : List.of(sources.starve(), sources.drown(), sources.magic(),
                    sources.wither(), sources.fall(), sources.playerAttack(friend),
                    sources.fellOutOfWorld())) {
                assertHurts(helper, vehicle, owner, inside, 2.0F);
            }

            owner.getAbilities().invulnerable = true;
            health = vehicle.health();
            helper.assertFalse(husk.doHurtTarget(owner), "an invulnerable rider was hurt");
            assertHealth(helper, vehicle, health);
            owner.getAbilities().invulnerable = false;

            assertShielded(helper, vehicle, owner, sources.playerAttack(stranger), 5.0F);
            server.setPvpAllowed(false);
            health = vehicle.health();
            owner.invulnerableTime = 0;
            owner.hurt(sources.playerAttack(stranger), 5.0F);
            assertHealth(helper, vehicle, health);
        } finally {
            server.setPvpAllowed(pvp);
        }

        friend.setHealth(0.0F);
        health = vehicle.health();
        friend.hurt(sources.explosion(null, null), 5.0F);
        assertHealth(helper, vehicle, health);
        done(helper, feet);
    }

    public static void rustbucketOwnerTakesTheWheel(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer guest = seatedRider(helper, "rvGuest", vehicle, feet);
        helper.assertTrue(vehicle.driver() == null && vehicle.seatOf(guest) == 1,
                "a guest in a locked vehicle has the wheel");
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        helper.assertTrue(vehicle.driver() == owner && vehicle.seatOf(owner) == 0
                && vehicle.seatOf(guest) == 1, "the owner didn't get the wheel");
        vehicle.positionRider(owner);
        vehicle.positionRider(guest);
        helper.assertTrue(
                owner.getX() > vehicle.getX() && guest.getX() < vehicle.getX()
                        && owner.getZ() == guest.getZ(),
                "driver and passenger aren't side by side");

        useBadge(owner, vehicle);
        helper.assertTrue(!vehicle.isShared(), "a rider used a badge from his seat");
        owner.stopRiding();
        useBadge(owner, vehicle);
        helper.runAtTickTime(2, () -> {
            helper.assertTrue(vehicle.driver() == guest && vehicle.seatOf(guest) == 0,
                    "sharing didn't give the guest the wheel");
            useBadge(owner, vehicle);
        });
        helper.runAtTickTime(4, () -> {
            helper.assertTrue(vehicle.driver() == null && guest.getVehicle() == null,
                    "locking it left the guest the wheel");
            // forced, as he only just got out
            helper.assertTrue(guest.startRiding(vehicle, true) && vehicle.seatOf(guest) == 1,
                    "a guest couldn't get back into the locked vehicle");
            ServerPlayer second = seatedRider(helper, "rvSecond", vehicle, feet);
            ServerPlayer third = seatedRider(helper, "rvThird", vehicle, feet);
            List<Packet<?>> sent = new ArrayList<>();
            ServerPlayer fourth = rider(helper, "rvFourth", feet.offset(3, 0, 0), sent);
            fourth.interactOn(vehicle, InteractionHand.MAIN_HAND);
            helper.assertTrue(fourth.getVehicle() == null, "guests took the wheel's seat");
            helper.assertTrue(told(sent, "message.bentenmod.rustbucket_full"),
                    "no word of being full");
            // force is what /ride uses
            helper.assertTrue(owner.startRiding(vehicle, true) && vehicle.driver() == owner,
                    "the owner couldn't get in to drive");
            fourth.startRiding(vehicle, true);
            helper.assertTrue(vehicle.getPassengers().equals(List.of(guest, second, third, owner)),
                    "a fifth rider got in");
            done(helper, feet);
        });
    }

    public static void rustbucketStaysWhenRiderLeaves(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.storage().setItem(0, new ItemStack(Items.DIAMOND, 4));
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        MinecraftServer server = helper.getLevel().getServer();
        helper.runAtTickTime(3, () -> {
            helper.assertFalse(vehicle.hasExactlyOnePlayerPassenger(), "it counts as his to save");
            helper.assertTrue(vehicle.shouldBeSaved(), "it isn't saved with its chunk");
            helper.assertFalse(owner.saveWithoutId(new CompoundTag()).contains("RootVehicle"),
                    "it is written into his data");
            owner.connection.onDisconnect(Component.literal("left"));

            helper.assertTrue(
                    !vehicle.isRemoved() && vehicle.getPassengers().isEmpty()
                            && vehicle.storage().getItem(0).getCount() == 4,
                    "it left with him, or he is still in it");
            ServerPlayer again =
                    new ServerPlayer(server, helper.getLevel(), owner.getGameProfile());
            CompoundTag saved = server.getPlayerList().load(again);
            helper.assertTrue(saved != null && !saved.contains("RootVehicle"),
                    "his data was not saved without it");
            assertOutside(helper, vehicle, again);
            done(helper, feet);
        });
    }

    public static void rustbucketCarriesNoMobs(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.setOwner(UUID.randomUUID());
        Husk husk = GameTestChecks.still(helper, EntityType.HUSK, feet.offset(3, 0, 2));
        helper.assertFalse(husk.startRiding(vehicle), "a mob got in");
        ride(helper, husk, vehicle);
        helper.assertTrue(husk.getVehicle() == null && vehicle.getPassengers().isEmpty(),
                "/ride put a mob in");

        ServerPlayer player = rider(helper, "rvRide", feet.offset(3, 0, 0), new ArrayList<>());
        wear(player);
        turnInto(player, "waybig");
        ride(helper, player, vehicle);
        helper.assertTrue(player.getVehicle() == null, "/ride put Way Big in");
        turnInto(player, "heatblast");
        vehicle.setHealth(0.0F);
        ride(helper, player, vehicle);
        helper.assertTrue(player.getVehicle() == null, "/ride put a player in a wreck");
        vehicle.setHealth(RustbucketEntity.MAX_HEALTH);
        ride(helper, player, vehicle);
        helper.assertTrue(player.getVehicle() == vehicle, "/ride refused a player with room");
        done(helper, feet);
    }

    public static void rustbucketWontPackARider(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        List<Packet<?>> sent = new ArrayList<>();
        ServerPlayer owner = rider(helper, "rvOwner", feet.offset(3, 0, 0), sent);
        vehicle.setOwner(owner.getUUID());
        ServerPlayer guest = seatedRider(helper, "rvGuest", vehicle, feet);
        helper.runAtTickTime(3, () -> {
            sneakHit(owner, vehicle);
            helper.assertTrue(!vehicle.isRemoved() && guest.getVehicle() == vehicle,
                    "it packed with someone inside");
            helper.assertTrue(told(sent, "message.bentenmod.rustbucket_riders"), "no message");
            guest.attack(vehicle);
            guest.attack(vehicle.part(RustbucketBoxes.FRONT));
            assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH);
            guest.stopRiding();
            sneakHit(owner, vehicle);
            helper.assertTrue(vehicle.isRemoved() && count(owner) == 1, "it didn't pack");
            done(helper, feet);
        });
    }

    public static void rustbucketOutlivesItsRider(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.storage().setItem(0, new ItemStack(Items.DIAMOND, 4));
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        ServerPlayer mover = seatedRider(helper, "rvMover", vehicle, feet);
        ServerPlayer traveller = seatedRider(helper, "rvTraveller", vehicle, feet);
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.runAtTickTime(2, () -> {
            owner.kill();
            command(helper, "tp " + mover.getStringUUID() + " ~ ~ ~");
            traveller.teleportTo(nether, 0.5, 100.0, 0.5, 0.0F, 0.0F);
        });
        helper.runAtTickTime(5, () -> {
            helper.assertTrue(vehicle.getPassengers().isEmpty(),
                    "still aboard: " + vehicle.getPassengers());
            helper.assertTrue(owner.getVehicle() == null && mover.getVehicle() == null
                    && traveller.getVehicle() == null, "someone thinks he is aboard");
            helper.assertTrue(
                    only(helper, feet) == vehicle && vehicle.storage().getItem(0).getCount() == 4,
                    "it or its load is gone");
            assertPartCount(helper, feet, 2);
            done(helper, feet);
        });
    }

    public static void rustbucketBlastOverRidersCountsOnce(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        ServerPlayer friend = seatedRider(helper, "rvFriend", vehicle, feet);
        helper.runAtTickTime(3, () -> {
            Vec3 blast = vehicle.position().add(3.0, 0.5, RustbucketBoxes.SPACING);
            float largest = 0.0F;
            for (Entity struck : List.of(vehicle, vehicle.part(RustbucketBoxes.FRONT),
                    vehicle.part(RustbucketBoxes.REAR), owner, friend)) {
                float dealt = blastDamage(blast, 4.0F, struck);
                helper.assertTrue(struck.getType() != EntityType.PLAYER || dealt > 0,
                        "the blast misses a rider");
                largest = Math.max(largest, dealt);
            }
            float health = owner.getHealth();
            helper.getLevel()
                .explode(null, blast.x, blast.y, blast.z, 4.0F, Level.ExplosionInteraction.NONE);
            assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH - largest);
            helper.assertTrue(owner.getHealth() == health && friend.getHealth() == health,
                    "the blast reached a rider");
            done(helper, feet);
        });
    }

    public static void rustbucketWreckShieldsNobody(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        Husk husk = GameTestChecks.still(helper, EntityType.HUSK, feet.offset(3, 0, 2));
        vehicle.setHealth(0.0F);
        helper.runAtTickTime(3, () -> {
            helper.assertTrue(owner.getVehicle() == vehicle && vehicle.driver() == null,
                    "a wreck threw out its rider, or lets him drive");
            helper.assertTrue(husk.doHurtTarget(owner), "a wreck shielded him from a blow");
            assertHurts(helper, vehicle, owner,
                    helper.getLevel().damageSources().explosion(null, null), 5.0F);
            owner.stopRiding();
            owner.interactOn(vehicle, InteractionHand.MAIN_HAND);
            helper.assertTrue(owner.getVehicle() == null, "he boarded a wreck");
            done(helper, feet);
        });
    }

    public static void rustbucketEndsAndRefusesPowers(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.setOwner(UUID.randomUUID());
        List<Packet<?>> sent = new ArrayList<>();
        ServerPlayer roller = rider(helper, "rvRoller", feet.offset(3, 0, 0), sent);
        ServerPlayer guard = rider(helper, "rvGuard", feet.offset(-3, 0, 0), new ArrayList<>());
        for (ServerPlayer player : List.of(roller, guard)) {
            wear(player);
            turnInto(player, "cannonbolt");
            player.setOnGround(true);
        }
        helper.assertTrue(OmnitrixService.usePower(roller), "no roll");
        helper.assertTrue(OmnitrixService.useSecondaryPower(guard), "no shell");
        board(helper, roller, vehicle);
        board(helper, guard, vehicle);
        helper.assertFalse(OmnitrixPowerService.isRolling(roller), "the roll goes on inside");
        helper.assertFalse(OmnitrixPowerService.isSecondPowerRunning(guard),
                "the shell is still shut inside");

        helper.assertTrue(turnInto(roller, "heatblast"), "he couldn't transform in his seat");
        sent.clear();
        helper.assertFalse(OmnitrixService.usePower(roller), "a power fired from a seat");
        helper.assertFalse(OmnitrixService.useSecondaryPower(roller),
                "a second power fired from a seat");
        helper.assertTrue(told(sent, "message.bentenmod.rustbucket_no_powers"), "no message");
        helper.assertTrue(OmnitrixService.revert(roller), "he couldn't revert in his seat");
        helper.assertTrue(roller.getVehicle() == vehicle, "changing form took his seat");
        done(helper, feet);
    }

    public static void rustbucketGuestCannotOpenStorage(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        List<Packet<?>> sent = new ArrayList<>();
        ServerPlayer guest = rider(helper, "rvGuest", feet.offset(-3, 0, 0), sent);
        board(helper, guest, vehicle);
        pressInventory(guest);
        helper.assertTrue(guest.containerMenu == guest.inventoryMenu, "a guest opened it");
        helper.assertTrue(told(sent, "message.bentenmod.rustbucket_locked"), "no message");
        pressInventory(owner);
        helper.assertTrue(
                owner.containerMenu instanceof ChestMenu && owner.containerMenu.stillValid(owner),
                "the owner couldn't open it from his seat");
        owner.closeContainer();
        done(helper, feet);
    }

    public static void rustbucketInventoryKeyPicksTheInventory(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        List<Packet<?>> sent = new ArrayList<>();
        ServerPlayer guest = rider(helper, "rvGuest", feet.offset(-3, 0, 0), sent);
        helper.assertFalse(RustbucketEntity.keepsOwnInventory(guest), "taken from him on foot");
        board(helper, guest, vehicle);
        ServerPlayer operator = operator(helper, vehicle, feet);

        helper.assertFalse(RustbucketEntity.keepsOwnInventory(owner),
                "the owner's key missed the storage");
        helper.assertTrue(RustbucketEntity.keepsOwnInventory(guest),
                "a guest's key goes to a locked storage");
        helper.assertFalse(RustbucketEntity.keepsOwnInventory(operator),
                "an operator's key missed the storage");
        // a client that asks for it all the same
        pressInventory(guest);
        helper.assertTrue(guest.containerMenu == guest.inventoryMenu, "a guest opened it");
        helper.assertTrue(told(sent, "message.bentenmod.rustbucket_locked"), "no message");

        useBadgeOutside(helper, vehicle, owner);
        helper.assertFalse(RustbucketEntity.keepsOwnInventory(guest),
                "a guest's key missed a shared storage");
        pressInventory(guest);
        helper.assertTrue(guest.containerMenu instanceof ChestMenu,
                "a guest couldn't open a shared one");
        guest.closeContainer();
        done(helper, feet);
    }

    public static void rustbucketRidersShootOut(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        Arrow ahead = new Arrow(helper.getLevel(), owner);
        // back from the front seat he shoots into two boxes he is outside
        Arrow back = new Arrow(helper.getLevel(), owner);
        helper.runAtTickTime(2, () -> {
            ahead.setPos(owner.getX(), owner.getEyeY(), owner.getZ());
            ahead.shoot(0.0, 0.0, 1.0, 1.0F, 0.0F);
            helper.getLevel().addFreshEntity(ahead);
            back.setPos(owner.getX(), owner.getEyeY(), owner.getZ());
            back.shoot(0.0, 0.0, -1.0, 2.0F, 0.0F);
            helper.getLevel().addFreshEntity(back);
        });
        helper.runAtTickTime(8, () -> {
            double reach = RustbucketBoxes.SPACING + RustbucketBoxes.WIDTH / 2;
            helper.assertTrue(ahead.getZ() > vehicle.getZ() + reach,
                    "his own vehicle stopped the arrow at " + (ahead.getZ() - vehicle.getZ()));
            helper.assertTrue(back.getZ() < vehicle.getZ() - reach,
                    "his own vehicle stopped the arrow at " + (back.getZ() - vehicle.getZ()));
            assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH);
            done(helper, feet);
        });
    }

    public static void rustbucketExitsUnderALowCeiling(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        wear(owner);
        garage(helper, feet, Blocks.STONE);
        helper.runAtTickTime(2, () -> {
            helper.assertTrue(turnInto(owner, "fourarms"), "he couldn't transform in his seat");
        });
        helper.runAtTickTime(4, () -> {
            helper.assertTrue(owner.getBbHeight() > 2.5F, "he isn't Four Arms");
            helper.assertTrue(owner.getVehicle() == vehicle, "Four Arms lost his seat");
            owner.stopRiding();
            assertOnItsFloor(helper, vehicle, owner);
            garage(helper, feet, Blocks.AIR);
            assertWalksOut(helper, owner);
            done(helper, feet);
        });
    }

    public static void rustbucketExitsWhenBoxedIn(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        helper.runAtTickTime(3, () -> {
            garage(helper, feet, Blocks.STONE);
            // and the floor between the front seats is taken up too
            helper.setBlock(feet.offset(0, 0, 2), Blocks.STONE);
            owner.stopRiding();
            assertOnItsFloor(helper, vehicle, owner);
            garage(helper, feet, Blocks.AIR);
            assertWalksOut(helper, owner);
            done(helper, feet);
        });
    }

    public static void rustbucketExitsToTheRoofOverNothing(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        helper.runAtTickTime(3, () -> {
            for (var hazard : List.of(Blocks.AIR, Blocks.LAVA)) {
                floor(helper, feet, -8, 8, hazard);
                // only what it stands on is left
                fill(helper, feet.offset(-1, -1, -3), feet.offset(1, -1, 3), Blocks.STONE);
                Vec3 out = getOut(helper, vehicle, owner);
                floor(helper, feet, -8, 8, Blocks.STONE);
                helper.assertTrue(Math.abs(out.y - RustbucketBoxes.HEIGHT) < 0.01,
                        "over " + hazard + " he got out at " + out);
            }
            done(helper, feet);
        });
    }

    public static void rustbucketPacesRedirectedBlows(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        Slime slime = GameTestChecks.spawn(helper, EntityType.SLIME, feet.offset(3, 0, 2));
        slime.setSize(4, true);
        Vec3 against = vehicle.position()
            .add((RustbucketBoxes.WIDTH + slime.getBbWidth()) / 2, 0, RustbucketBoxes.SPACING);
        for (int tick = 2; tick < 42; tick++) {
            helper.runAtTickTime(tick, () -> {
                slime.setPos(against);
                slime.setDeltaMovement(Vec3.ZERO);
                slime.playerTouch(owner);
            });
        }
        // forty touches of 4, one in every ten counting
        helper.runAtTickTime(42, () -> assertHealth(helper, vehicle, 184.0F));
        helper.runAtTickTime(55, () -> {
            slime.discard();
            var sources = helper.getLevel().damageSources();
            Husk first = GameTestChecks.still(helper, EntityType.HUSK, feet.offset(3, 0, 0));
            Husk second = GameTestChecks.still(helper, EntityType.HUSK, feet.offset(-3, 0, 0));
            owner.hurt(sources.mobAttack(first), 3.0F);
            assertHealth(helper, vehicle, 181.0F);
            owner.hurt(sources.mobAttack(first), 3.0F);
            assertHealth(helper, vehicle, 181.0F);
            owner.hurt(sources.mobAttack(first), 5.0F);
            assertHealth(helper, vehicle, 179.0F);
            owner.hurt(sources.mobAttack(first), 4.0F);
            assertHealth(helper, vehicle, 179.0F);
            owner.hurt(sources.mobAttack(second), 3.0F);
            assertHealth(helper, vehicle, 176.0F);
            for (int shot = 0; shot < 2; shot++) {
                Arrow arrow = new Arrow(helper.getLevel(), first);
                owner.hurt(sources.arrow(arrow, first), 2.0F);
            }
            assertHealth(helper, vehicle, 172.0F);
            vehicle.hurt(sources.mobAttack(first), 3.0F);
            vehicle.hurt(sources.mobAttack(first), 3.0F);
            assertHealth(helper, vehicle, 166.0F);
            done(helper, feet);
        });
    }

    public static void rustbucketShieldsThroughItsWreckingBlast(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        ServerPlayer friend = seatedRider(helper, "rvFriend", vehicle, feet);
        helper.runAtTickTime(3, () -> {
            vehicle.setHealth(1.0F);
            float health = owner.getHealth();
            Vec3 blast = vehicle.position().add(3.0, 0.5, RustbucketBoxes.SPACING);
            helper.getLevel()
                .explode(null, blast.x, blast.y, blast.z, 4.0F, Level.ExplosionInteraction.NONE);
            helper.assertTrue(vehicle.isWreck(), "the blast didn't wreck it");
            helper.assertTrue(owner.getHealth() == health && friend.getHealth() == health,
                    "the blast that wrecked it reached a rider");

            vehicle.setHealth(RustbucketEntity.WORKING_HEALTH);
            DamageSource wrecking = helper.getLevel().damageSources().explosion(null, null);
            vehicle.hurt(wrecking, 500.0F);
            owner.invulnerableTime = 0;
            helper.assertFalse(owner.hurt(wrecking, 5.0F), "the hit that wrecked it reached him");
            assertHurts(helper, vehicle, owner,
                    helper.getLevel().damageSources().explosion(null, null), 5.0F);
            done(helper, feet);
        });
    }

    public static void rustbucketIsNotChargedForAForbiddenHit(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        ServerPlayer taker = rider(helper, "rvTaker", feet.offset(-3, 0, 0), new ArrayList<>());
        wear(taker);
        turnInto(taker, "upgrade");
        taker.setOnGround(true);
        IronGolem golem =
                GameTestChecks.still(helper, EntityType.IRON_GOLEM, feet.offset(-3, 0, 3));
        taker.lookAt(EntityAnchorArgument.Anchor.EYES, golem.getBoundingBox().getCenter());
        helper.assertTrue(OmnitrixService.useSecondaryPower(taker), "no Take Over");
        OmnitrixPowerService.tick(taker, GameTestChecks.overworldTime(taker) + 1);
        // the test server has PvP off, so his machine may not hurt another player
        helper.assertFalse(golem.doHurtTarget(owner), "the golem's blow landed");
        assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH);
        done(helper, feet);
    }

    public static void rustbucketPutsGuestsOutWhenLocked(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = owner(helper, vehicle, feet);
        useBadge(owner, vehicle);
        ServerPlayer first = seatedRider(helper, "rvFirst", vehicle, feet);
        ServerPlayer operator = operator(helper, vehicle, feet);
        ServerPlayer second = seatedRider(helper, "rvSecond", vehicle, feet);
        useBadge(owner, vehicle);
        helper.assertTrue(!vehicle.isShared(), "it is still shared");
        helper.assertTrue(vehicle.getPassengers().equals(List.of(operator)),
                "aboard after locking: " + vehicle.getPassengers());
        assertOutside(helper, vehicle, first);
        assertOutside(helper, vehicle, second);
        done(helper, feet);
    }

    public static void rustbucketMakesRoomForTheOwner(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = rider(helper, "rvOwner", feet.offset(3, 0, 0), new ArrayList<>());
        vehicle.setOwner(owner.getUUID());
        useBadge(owner, vehicle);
        ServerPlayer first = seatedRider(helper, "rvFirst", vehicle, feet);
        ServerPlayer second = seatedRider(helper, "rvSecond", vehicle, feet);
        ServerPlayer third = seatedRider(helper, "rvThird", vehicle, feet);
        ServerPlayer operator = operator(helper, vehicle, feet);
        board(helper, owner, vehicle);
        helper.assertTrue(vehicle.getPassengers().equals(List.of(first, second, operator, owner)),
                "aboard: " + vehicle.getPassengers());
        helper.assertTrue(third.getVehicle() == null, "the last guest thinks he is aboard");
        assertOutside(helper, vehicle, third);
        third.startRiding(vehicle, true);
        helper.assertTrue(third.getVehicle() == null && vehicle.getPassengers().size() == 4,
                "a guest got a fifth seat");
        done(helper, feet);
    }

    public static void rustbucketKeepsRidersFromCatchingFire(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        Husk husk = GameTestChecks.still(helper, EntityType.HUSK, feet.offset(3, 0, 2));
        Husk another = GameTestChecks.still(helper, EntityType.HUSK, feet.offset(-3, 0, 2));
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(Enchantments.FIRE_ASPECT, 2);
        husk.setItemSlot(EquipmentSlot.MAINHAND, sword);
        another.setItemSlot(EquipmentSlot.MAINHAND, sword.copy());
        helper.runAtTickTime(3, () -> {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
            int before = owner.getRemainingFireTicks();
            // enough strikes to use up the ticks a player takes to catch light
            for (int strike = 0; strike < 30; strike++) {
                owner.thunderHit(helper.getLevel(), bolt);
            }
            helper.assertTrue(owner.getRemainingFireTicks() == before,
                    "lightning left him with " + owner.getRemainingFireTicks());
            helper.assertTrue(vehicle.health() < RustbucketEntity.MAX_HEALTH,
                    "the lightning never reached the vehicle");

            helper.assertFalse(husk.doHurtTarget(owner), "the burning blow landed");
            helper.assertTrue(owner.getRemainingFireTicks() == before,
                    "Fire Aspect left him with " + owner.getRemainingFireTicks());

            owner.setRemainingFireTicks(40);
            vehicle.positionRider(owner);
            another.doHurtTarget(owner);
            helper.assertTrue(owner.getRemainingFireTicks() == 40,
                    "his own fire became " + owner.getRemainingFireTicks());
            owner.clearFire();
            done(helper, feet);
        });
    }

    public static void rustbucketEmptiesBeforeTheServerStops(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        ServerPlayer friend = seatedRider(helper, "rvFriend", vehicle, feet);
        RustbucketEntity.leaveAllBeforeSaving(List.of(owner, friend));
        helper.assertTrue(vehicle.getPassengers().isEmpty(),
                "still aboard: " + vehicle.getPassengers());
        for (ServerPlayer player : List.of(owner, friend)) {
            assertOutside(helper, vehicle, player);
            helper.assertFalse(player.saveWithoutId(new CompoundTag()).contains("RootVehicle"),
                    "it is written into his data");
        }
        done(helper, feet);
    }

    public static void rustbucketReachesItsSpeeds(GameTestHelper helper) {
        Vec3 velocity = drive(Vec3.ZERO, 1, false, 1);
        helper.assertTrue(velocity.z > 0.0 && velocity.z < 0.05, "it started at " + velocity.z);
        velocity = drive(velocity, 1, false, 60);
        assertSpeed(helper, velocity, RustbucketDrive.CRUISE, "cruising");
        velocity = drive(velocity, 1, true, 60);
        assertSpeed(helper, velocity, RustbucketDrive.THRUST, "on thrusters");
        velocity = drive(velocity, 1, false, 1);
        helper.assertTrue(velocity.z > 0.75, "the thrusters cut out at once: " + velocity.z);
        velocity = drive(velocity, 1, false, 60);
        assertSpeed(helper, velocity, RustbucketDrive.CRUISE, "after the thrusters");

        Vec3 coasting = drive(velocity, 0, false, 1);
        helper.assertTrue(coasting.z > 0.45, "it stopped dead: " + coasting.z);
        Vec3 braking = drive(velocity, -1, false, 1);
        helper.assertTrue(braking.z < coasting.z, "the brake does no more than coasting");
        assertSpeed(helper, drive(velocity, 0, false, 60), 0.0, "coasted out");
        assertSpeed(helper, drive(velocity, -1, false, 60), -RustbucketDrive.REVERSE, "reversing");
        assertSpeed(helper, drive(velocity, -1, true, 60), -RustbucketDrive.REVERSE,
                "reversing on thrusters");

        float pivot = RustbucketDrive.step(Vec3.ZERO, 0, 0, 1, false, false).yRot();
        float turn = RustbucketDrive.step(velocity, 0, 1, 1, false, false).yRot();
        helper.assertTrue(pivot == -RustbucketDrive.PIVOT && turn == -RustbucketDrive.TURN,
                "steering left turned " + pivot + " on the spot and " + turn + " at speed");
        var wild = RustbucketDrive.step(Vec3.ZERO, 0, Float.NaN, Float.POSITIVE_INFINITY, false,
                false);
        helper.assertTrue(wild.velocity().lengthSqr() == 0.0 && wild.yRot() == 0.0F,
                "nonsense input moved it: " + wild);
        helper.succeed();
    }

    public static void rustbucketClimbsOneBlockNotTwo(GameTestHelper helper) {
        BlockPos feet = road(helper);
        double ground = helper.absolutePos(feet).getY();
        fill(helper, feet.offset(-10, 0, 5), feet.offset(10, 0, 16), Blocks.STONE);
        // forwards, then tail first
        for (float yRot : new float[] {0, 180}) {
            float throttle = yRot == 0 ? 1 : -1;
            RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -4));
            vehicle.setYRot(yRot);
            driveUntil(helper, vehicle, throttle,
                    () -> vehicle.getZ() > helper.absolutePos(feet).getZ() + 9);
            helper.assertTrue(Math.abs(vehicle.getY() - ground - 1) < 1.0E-6 && vehicle.onGround(),
                    "facing " + yRot + " it is " + (vehicle.getY() - ground) + " up");
            vehicle.discard();
        }
        RustbucketEntity angled = park(helper, feet.offset(-5, 0, -4));
        angled.setYRot(-45);
        driveUntil(helper, angled, 1, () -> angled.getZ() > helper.absolutePos(feet).getZ() + 6);
        helper.assertTrue(Math.abs(angled.getY() - ground - 1) < 1.0E-6,
                "at 45 degrees it is " + (angled.getY() - ground) + " up");
        angled.discard();

        fill(helper, feet.offset(-10, 1, 5), feet.offset(10, 1, 16), Blocks.STONE);
        RustbucketEntity stopped = park(helper, feet.offset(0, 0, -4));
        for (int tick = 0; tick < 80; tick++) {
            stopped.drive(1, 0, false);
        }
        helper.assertTrue(stopped.getY() == ground, "it climbed two blocks");
        assertStops(helper, stopped, RustbucketBoxes.FRONT, helper.absolutePos(feet).getZ() + 5);
        done(helper, feet);
    }

    public static void rustbucketNoseStopsAtAWall(GameTestHelper helper) {
        BlockPos feet = road(helper);
        fill(helper, feet.offset(-10, 0, 7), feet.offset(10, 2, 7), Blocks.STONE);
        fill(helper, feet.offset(-10, 0, -7), feet.offset(10, 2, -7), Blocks.STONE);
        RustbucketEntity vehicle = park(helper, feet);
        for (int tick = 0; tick < 60; tick++) {
            vehicle.drive(1, 0, false);
        }
        int z = helper.absolutePos(feet).getZ();
        assertStops(helper, vehicle, RustbucketBoxes.FRONT, z + 7);
        helper.assertTrue(vehicle.boxes().get(0).maxZ < z + 5, "the middle box got there too");
        for (int tick = 0; tick < 120; tick++) {
            vehicle.drive(-1, 0, false);
        }
        double tail = RustbucketBoxes.box(vehicle.position(), 0, RustbucketBoxes.REAR).minZ;
        helper.assertTrue(Math.abs(tail - (z - 6)) < 1.0E-6, "its tail is at " + (tail - z));
        done(helper, feet);
    }

    public static void rustbucketWontTurnIntoAWall(GameTestHelper helper) {
        BlockPos feet = road(helper);
        for (int side : new int[] {-2, 2}) {
            fill(helper, feet.offset(side, 0, -5), feet.offset(side, 2, 5), Blocks.STONE);
        }
        RustbucketEntity vehicle = park(helper, feet);
        for (int tick = 0; tick < 60; tick++) {
            vehicle.drive(0, 1, false);
        }
        helper.assertTrue(Math.abs(vehicle.getYRot()) < 5.0F,
                "it turned to " + vehicle.getYRot() + " between the walls");
        assertClearOfBlocks(helper, vehicle);
        driveUntil(helper, vehicle, 1, () -> vehicle.getZ() > helper.absolutePos(feet).getZ() + 10);
        for (int tick = 0; tick < 20; tick++) {
            vehicle.drive(0, 1, false);
        }
        helper.assertTrue(Math.abs(vehicle.getYRot()) > 20.0F,
                "out of the walls it only turned to " + vehicle.getYRot());
        done(helper, feet);
    }

    public static void rustbucketBridgesAGap(GameTestHelper helper) {
        BlockPos feet = road(helper);
        floor(helper, feet, 1, 3, Blocks.AIR);
        double ground = helper.absolutePos(feet).getY();
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -6));
        for (int tick = 0; tick < 45; tick++) {
            vehicle.drive(1, 0, false);
            helper.assertTrue(
                    vehicle.getY() == ground && vehicle.onGround()
                            && vehicle.verticalCollisionBelow,
                    "it isn't grounded at " + vehicle.position());
        }
        helper.assertTrue(vehicle.getZ() > helper.absolutePos(feet).getZ() + 8,
                "it never got across");
        done(helper, feet);
    }

    public static void rustbucketServerAcceptsDriving(GameTestHelper helper) {
        BlockPos feet = road(helper);
        fill(helper, feet.offset(-10, 0, 2), feet.offset(10, 0, 16), Blocks.STONE);
        List<Packet<?>> sent = new ArrayList<>();
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        Wheel wheel = driverOf(helper, vehicle, "rvDriver", feet, sent);
        ServerPlayer driver = wheel.driver;
        double fastest = 0.0;
        for (int tick = 0; tick < 40; tick++) {
            if (tick == 28) {
                keys(driver, 1, true);
            }
            float steer = tick >= 20 && tick < 24 ? 1 : tick >= 24 && tick < 28 ? -1 : 0;
            Vec3 claimed = wheel.tick(1, steer);
            helper.assertTrue(vehicle.position().equals(claimed),
                    "tick " + tick + " left it " + vehicle.position().subtract(claimed) + " off");
            helper.assertTrue(vehicle.onGround() && vehicle.verticalCollisionBelow,
                    "off the ground at tick " + tick);
            fastest = Math.max(fastest, vehicle.velocity().horizontalDistance());
            byte carried = (byte) Mth.floor(vehicle.getYRot() * 256.0F / 360.0F);
            helper.assertTrue(
                    RustbucketBoxes.heading(carried * 360 / 256.0F)
                        .equals(RustbucketBoxes.heading(vehicle.getYRot())),
                    "other clients would put the boxes elsewhere at yaw " + vehicle.getYRot());
        }
        helper.assertTrue(
                Math.abs(vehicle.getY() - helper.absolutePos(feet).getY() - 1) < 1.0E-6
                        && vehicle.getZ() > helper.absolutePos(feet).getZ() + 6,
                "it didn't get up the step: " + vehicle.position());
        helper.assertTrue(fastest > 0.75, "the thrusters only took it to " + fastest);
        assertNotCorrected(helper, sent);

        // stopped with only nose and tail on anything, long enough for a flying kick
        vehicle.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(feet.offset(0, 1, 8))));
        vehicle.setYRot(0);
        fill(helper, feet.offset(-10, 0, 7), feet.offset(10, 0, 9), Blocks.AIR);
        floor(helper, feet, 7, 9, Blocks.AIR);
        // a packet that goes nowhere brings it to rest
        claim(vehicle, driver, vehicle.position(), 0);
        wheel.resetClient();
        Vec3 bridging = vehicle.position();
        for (int tick = 0; tick < 100; tick++) {
            wheel.tick(0, 0);
            helper.assertTrue(vehicle.position().equals(bridging),
                    "it came off the bridge: " + vehicle.position().subtract(bridging));
            helper.assertTrue(vehicle.verticalCollisionBelow,
                    "the server thinks a bridging vehicle flies");
        }
        assertNotCorrected(helper, sent);
        done(helper, feet);
    }

    public static void rustbucketServerRejectsSpeeding(GameTestHelper helper) {
        BlockPos feet = road(helper);
        List<Packet<?>> sent = new ArrayList<>();
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        Wheel wheel = driverOf(helper, vehicle, "rvCheat", feet, sent);
        ServerPlayer driver = wheel.driver;
        Vec3 start = vehicle.position();

        // the whole bank, at once
        claim(vehicle, driver, start.add(0, 0, 9), 0);
        assertNotCorrected(helper, sent);
        Vec3 banked = vehicle.position();
        claim(vehicle, driver, banked.add(0, 0, 3), 0);
        assertPutBack(helper, vehicle, sent, banked, "three blocks more");
        // each under what vanilla lets by
        for (int packet = 0; packet < 40; packet++) {
            claim(vehicle, driver, vehicle.position().add(0, 0, 0.2), 0);
        }
        helper.assertTrue(vehicle.getZ() - banked.z < 1.01,
                "small packets took it " + (vehicle.getZ() - banked.z));

        sent.clear();
        claim(vehicle, driver, vehicle.position(), 120);
        helper.assertTrue(Math.abs(vehicle.getYRot()) <= 55.01F,
                "one packet turned it to " + vehicle.getYRot());
        helper.assertTrue(corrected(sent), "the client wasn't told its turn was cut short");

        vehicle.moveTo(start.x, start.y, start.z, 0, 0);
        wheel.clock.pass(500);
        sent.clear();
        claim(vehicle, driver, start.add(0, 9, 0), 0);
        assertPutBack(helper, vehicle, sent, start, "nine blocks into the air");

        // the middle box stays clear, the nose does not
        wheel.clock.pass(500);
        vehicle.moveTo(start.x, start.y, start.z, 0, 0);
        fill(helper, feet.offset(-10, 0, -3), feet.offset(10, 2, -3), Blocks.STONE);
        sent.clear();
        claim(vehicle, driver, start.add(0, 0, 0.8), 0);
        assertPutBack(helper, vehicle, sent, start, "its nose in a wall");
        done(helper, feet);
    }

    public static void rustbucketGuestCannotMoveIt(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.setOwner(UUID.randomUUID());
        ServerPlayer guest = seatedRider(helper, "rvGuest", vehicle, feet);
        helper.assertTrue(vehicle.seatOf(guest) == 1 && vehicle.getControllingPassenger() == null,
                "a guest in a locked vehicle is in control of it");
        Vec3 parked = vehicle.position();
        guest.connection.tick();
        claim(vehicle, guest, parked.add(0, 0, 0.5), 3);
        helper.assertTrue(vehicle.position().equals(parked) && vehicle.getYRot() == 0,
                "a guest moved it alone");

        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        helper.assertTrue(vehicle.getControllingPassenger() == owner, "the owner isn't in control");
        guest.connection.tick();
        claim(vehicle, guest, parked.add(0, 0, 0.5), 3);
        helper.assertTrue(vehicle.position().equals(parked) && vehicle.getYRot() == 0,
                "a guest moved it from under the owner");
        done(helper, feet);
    }

    public static void rustbucketHandsOverAtSpeed(GameTestHelper helper) {
        BlockPos feet = road(helper);
        List<Packet<?>> sent = new ArrayList<>();
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        Wheel wheel = driverOf(helper, vehicle, "rvFirst", feet, sent);
        ServerPlayer first = wheel.driver;
        getUpToSpeed(helper, wheel);
        first.stopRiding();
        assertBrakes(helper, vehicle);
        Vec3 rest = vehicle.position();
        helper.assertTrue(
                sent.stream()
                    .anyMatch(packet -> packet instanceof ClientboundTeleportEntityPacket teleport
                            && teleport.getId() == vehicle.getId() && teleport.getX() == rest.x
                            && teleport.getZ() == rest.z),
                "the one who got out wasn't told where it stopped");

        // the wheel changes hands to a rider
        vehicle.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(feet.offset(0, 0, -8))));
        first.startRiding(vehicle, true);
        useBadgeOutside(helper, vehicle, first);
        List<Packet<?>> heard = new ArrayList<>();
        ServerPlayer second = rider(helper, "rvSecond", feet.offset(3, 0, 0), heard);
        board(helper, second, vehicle);
        wheel.resetClient();
        getUpToSpeed(helper, wheel);
        first.stopRiding();
        Vec3 taken = vehicle.position();
        for (int tick = 0; tick < 5; tick++) {
            vehicle.tick();
        }
        helper.assertTrue(vehicle.driver() == second && vehicle.position().equals(taken),
                "it moved by " + vehicle.position().subtract(taken) + " as the wheel changed");
        second.connection.tick();
        claim(vehicle, second, taken.add(0, 0, 0.1), 0);
        helper.assertTrue(vehicle.getZ() == taken.z + 0.1, "the new driver can't drive");

        // and a driver who dies
        getUpToSpeed(helper, new Wheel(vehicle, second, heard));
        second.setHealth(0);
        assertBrakes(helper, vehicle);
        done(helper, feet);
    }

    public static void rustbucketWreckCannotBeDriven(GameTestHelper helper) {
        BlockPos feet = road(helper);
        List<Packet<?>> sent = new ArrayList<>();
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        Wheel wheel = driverOf(helper, vehicle, "rvWrecker", feet, sent);
        ServerPlayer driver = wheel.driver;
        getUpToSpeed(helper, wheel);
        vehicle.setHealth(0);
        helper.assertTrue(
                driver.getVehicle() == vehicle && vehicle.getControllingPassenger() == null,
                "he still drives the wreck");
        assertBrakes(helper, vehicle);
        Vec3 rest = vehicle.position();
        driver.connection.tick();
        claim(vehicle, driver, rest.add(0, 0, 0.5), 3);
        helper.assertTrue(vehicle.position().equals(rest) && vehicle.getYRot() == 0,
                "a wreck was driven");
        done(helper, feet);
    }

    public static void rustbucketShovesLivingThings(GameTestHelper helper) {
        BlockPos feet = road(helper);
        // no room for the one on this side to get out of the way
        fill(helper, feet.offset(2, 0, -4), feet.offset(2, 2, 16), Blocks.STONE);
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        Wheel wheel =
                driverOf(helper, vehicle, "rvShover", feet.offset(-4, 0, 0), new ArrayList<>());
        List<Cow> cows = new ArrayList<>();
        for (BlockPos spot : List.of(feet.offset(-1, 0, 1), feet.offset(1, 0, 1))) {
            Cow cow = GameTestChecks.spawn(helper, EntityType.COW, spot);
            cow.setNoAi(true);
            cows.add(cow);
        }
        double open = cows.get(0).getX();
        ServerPlayer bystander =
                rider(helper, "rvBystander", feet.offset(-1, 0, 4), new ArrayList<>());
        boolean shoved = false;
        for (int tick = 0; tick < 50; tick++) {
            wheel.tick(1, 0);
            // his own client moves him, so the server only gives him speed, and nothing holds him
            if (!shoved && bystander.hurtMarked && bystander.getDeltaMovement().x < -0.05) {
                shoved = true;
                helper.assertTrue(bystander.getHealth() == bystander.getMaxHealth(),
                        "the bystander was hurt");
                assertWalksOut(helper, bystander);
            }
            for (Cow cow : cows) {
                helper.assertTrue(cow.getHealth() == cow.getMaxHealth(), "a cow was hurt");
                helper.assertTrue(!helper.getLevel()
                    .getBlockCollisions(cow, cow.getBoundingBox().deflate(1.0E-5))
                    .iterator()
                    .hasNext(), "a cow was pushed into a block at tick " + tick);
            }
        }
        helper.assertTrue(vehicle.getZ() > helper.absolutePos(feet).getZ() + 8,
                "the cows stopped it");
        helper.assertTrue(shoved, "a player in the way wasn't shoved");
        helper.assertTrue(cows.get(0).getX() < open - 0.5, "the cow in the open wasn't shoved");
        for (Cow cow : cows) {
            helper.assertTrue(vehicle.boxes().stream().noneMatch(cow.getBoundingBox()::intersects),
                    "a cow is still inside it");
        }
        done(helper, feet);
    }

    public static void rustbucketBlastMovesNoDriver(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet);
        driverOf(helper, vehicle, "rvTarget", feet, new ArrayList<>());
        vehicle.drive(0, 0, false);
        Vec3 parked = vehicle.position();
        Vec3 blast = parked.add(3.0, 0.5, 0.0);
        helper.getLevel()
            .explode(null, blast.x, blast.y, blast.z, 4.0F, Level.ExplosionInteraction.NONE);
        helper.assertTrue(vehicle.getDeltaMovement().x < -0.1, "the blast didn't push");
        Vec3 pushed = vehicle.getDeltaMovement();
        // what the driver's client does with the server's motion packet
        vehicle.lerpMotion(1.0, 1.0, 1.0);
        helper.assertTrue(vehicle.getDeltaMovement().equals(pushed), "it took the server's motion");
        for (int tick = 0; tick < 10; tick++) {
            vehicle.drive(0, 0, false);
            vehicle.tick();
        }
        helper.assertTrue(vehicle.position().equals(parked),
                "it moved by " + vehicle.position().subtract(parked));
        done(helper, feet);
    }

    public static void rustbucketSprintDrainsEnergy(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        ServerPlayer driver = driverOf(helper, vehicle, "rvBoost", feet, new ArrayList<>()).driver;
        helper.assertTrue(vehicle.canSprint(), "the sprint key does nothing from the seat");
        keys(driver, 1, false);
        vehicle.tick();
        keys(driver, 0, true);
        vehicle.tick();
        helper.assertTrue(vehicle.energy() == RustbucketEntity.MAX_ENERGY,
                "energy went without thrust");
        keys(driver, 1, true);
        vehicle.tick();
        helper.assertTrue(
                vehicle.energy() == RustbucketEntity.MAX_ENERGY - RustbucketEntity.THRUST_COST,
                "a tick of thrust left " + vehicle.energy());
        for (int tick = 0; tick < 66; tick++) {
            vehicle.tick();
        }
        helper.assertTrue(vehicle.energy() == 0 && !vehicle.thrustersReady(),
                "it has " + vehicle.energy() + " left");
        for (int tick = 0; tick < 40; tick++) {
            vehicle.drive(1, 0, true);
        }
        assertSpeed(helper, vehicle.velocity(), RustbucketDrive.CRUISE, "thrusting with no energy");

        for (int tick = 0; tick < RustbucketEntity.REFILL_DELAY; tick++) {
            vehicle.tick();
        }
        helper.assertTrue(vehicle.energy() == 0, "it refilled too soon: " + vehicle.energy());
        vehicle.tick();
        helper.assertTrue(vehicle.energy() == RustbucketEntity.REFILL && !vehicle.thrustersReady(),
                "after the wait it has " + vehicle.energy());
        for (int tick = 0; tick < 29; tick++) {
            vehicle.tick();
        }
        helper.assertTrue(vehicle.energy() == RustbucketEntity.RELIGHT_ENERGY,
                "it has " + vehicle.energy());
        vehicle.tick();
        helper.assertTrue(
                vehicle.energy() == RustbucketEntity.RELIGHT_ENERGY - RustbucketEntity.THRUST_COST,
                "the thrusters didn't relight: " + vehicle.energy());
        done(helper, feet);
    }

    public static void rustbucketKeepsItsHeadingWhenFollowing(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity client = copyOf(park(helper, feet.offset(0, 0, -8)));
        float turned = carried(22);
        hear(client, 0.5, turned);
        // packets that only move it say it faces the way it does at that moment
        for (int tick = 0; tick < 6; tick++) {
            hear(client, 0.5, client.getYRot());
        }
        drain(client);
        helper.assertTrue(client.getYRot() == turned,
                "it faces " + client.getYRot() + ", not " + turned);

        // turned back to where the client had got to
        hear(client, 0.5, carried(25));
        hear(client, 0.5, carried(23));
        drain(client);
        helper.assertTrue(client.getYRot() == carried(23),
                "after turning back it faces " + client.getYRot());

        for (int step = 26; step < 626; step += 3) {
            hear(client, 0.0, carried(step));
            helper.assertTrue(Math.abs(client.getYRot()) <= 180.0F,
                    "circling wound it to " + client.getYRot());
        }
        drain(client);
        helper.assertTrue(client.getYRot() == carried(623), "it ended at " + client.getYRot());
        done(helper, feet);
    }

    public static void rustbucketKeepsUpWithASlowServer(GameTestHelper helper) {
        BlockPos feet = road(helper);
        Wheel wheel = driverOf(helper, park(helper, feet), "rvLaggy", feet, new ArrayList<>());
        Vec3 start = wheel.vehicle.position();
        // ten server ticks a second, while the client goes on sending twenty packets
        for (int tick = 0; tick < 60; tick++) {
            wheel.clock.pass(100);
            wheel.vehicle.tick();
            claim(wheel.vehicle, wheel.driver, start.add(0, 0, 0.8), RustbucketDrive.TURN);
            claim(wheel.vehicle, wheel.driver, start, 0);
        }
        assertNotCorrected(helper, wheel.sent);
        for (int packet = 0; packet < 200; packet++) {
            wheel.clock.pass(50);
            claim(wheel.vehicle, wheel.driver, start, packet % 2 == 0 ? 5 : 0);
        }
        assertNotCorrected(helper, wheel.sent);
        for (int tick = 0; tick < 20; tick++) {
            wheel.clock.pass(100);
            for (int packet = 0; packet < 4; packet++) {
                claim(wheel.vehicle, wheel.driver, start.add(0, 0, packet % 2 == 0 ? 0.8 : 0), 0);
            }
        }
        helper.assertTrue(corrected(wheel.sent), "twice the speed got through");
        done(helper, feet);
    }

    public static void rustbucketTakesTheWheelWhereItIs(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        // a passenger's client, which trails behind what it is sent
        RustbucketEntity client = copyOf(vehicle);
        Vec3 reached = vehicle.position();
        for (int tick = 0; tick < 10; tick++) {
            reached = reached.add(0, 0, 0.5);
            client.lerpTo(reached.x, reached.y, reached.z, 0, 0, 3, false);
            client.follow();
        }
        vehicle.moveTo(reached.x, reached.y, reached.z, 0, 0);
        helper.assertTrue(client.getZ() < reached.z - 0.5, "it isn't behind");
        Wheel wheel = driverOf(helper, vehicle, "rvHeir", feet, new ArrayList<>());
        wheel.client = client;
        wheel.client.setOnGround(true);
        for (int tick = 0; tick < 5; tick++) {
            double before = vehicle.getZ();
            wheel.tick(1, 0);
            helper.assertTrue(vehicle.getZ() - before > 0.4,
                    "tick " + tick + " moved it " + (vehicle.getZ() - before));
        }
        assertNotCorrected(helper, wheel.sent);
        done(helper, feet);
    }

    public static void rustbucketFallsWithoutAKick(GameTestHelper helper) {
        BlockPos feet = road(helper);
        double ground = helper.absolutePos(feet).getY();
        Wheel wheel = onAPlatform(helper, feet, 110, "rvFaller");
        // or landing wrecks it, and he no longer drives it down
        wheel.vehicle.setInvulnerable(true);
        boolean falling = false;
        for (int tick = 0; tick < 250 && wheel.vehicle.getY() > ground; tick++) {
            falling |= wheel.vehicle.getY() < ground + 110;
            wheel.tick(falling ? 0 : 1, 0);
            helper.assertTrue(wheel.vehicle.verticalCollisionBelow,
                    "the server thinks it flies at " + (wheel.vehicle.getY() - ground));
        }
        helper.assertTrue(wheel.vehicle.getY() == ground,
                "it is " + (wheel.vehicle.getY() - ground) + " up");
        assertNotCorrected(helper, wheel.sent);
        helper.assertTrue(!kicked(wheel.sent), "he was kicked");
        done(helper, feet);
    }

    public static void rustbucketStillFloatsWhenHovering(GameTestHelper helper) {
        BlockPos feet = road(helper);
        double ground = helper.absolutePos(feet).getY();
        Wheel wheel = onAPlatform(helper, feet, 40, "rvHoverer");
        for (int tick = 0; tick < 200 && wheel.vehicle.getY() > ground + 30; tick++) {
            wheel.tick(wheel.vehicle.getY() < ground + 40 ? 0 : 1, 0);
        }
        helper.assertTrue(!kicked(wheel.sent) && wheel.vehicle.getY() > ground + 20,
                "it isn't falling at " + wheel.vehicle.position());
        for (int packet = 0; packet < 100; packet++) {
            claim(wheel.vehicle, wheel.driver, wheel.vehicle.position(), 0);
        }
        helper.assertTrue(kicked(wheel.sent), "hovering wasn't counted as floating");
        done(helper, feet);
    }

    public static void rustbucketStandsOnAVehicle(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity base = park(helper, feet);
        base.tick();
        RustbucketEntity top = park(helper, feet);
        top.moveTo(base.getX(), base.getBoundingBox().maxY, base.getZ(), 0, 0);
        Wheel wheel = driverOf(helper, top, "rvStacked", feet, new ArrayList<>());
        for (int packet = 0; packet < 100; packet++) {
            claim(top, wheel.driver, top.position(), 0);
            helper.assertTrue(top.verticalCollisionBelow, "the server thinks it flies on a roof");
        }
        helper.assertTrue(!kicked(wheel.sent), "he was kicked");
        done(helper, feet);
    }

    public static void rustbucketReturnsToDrivenGround(GameTestHelper helper) {
        BlockPos feet = road(helper);
        Wheel wheel = driverOf(helper, park(helper, feet.offset(0, 0, -8)), "rvVoid", feet,
                new ArrayList<>());
        RustbucketEntity vehicle = wheel.vehicle;
        getUpToSpeed(helper, wheel);
        vehicle.tick();
        Vec3 driven = vehicle.position();
        vehicle.setPos(driven.x, helper.getLevel().getMinBuildHeight() - 100, driven.z);
        vehicle.tick();
        helper.assertTrue(vehicle.position().equals(driven),
                "it went back " + vehicle.position().subtract(driven) + " from where it drove");
        helper.assertTrue(
                wheel.driver.getVehicle() == vehicle && wheel.driver.distanceTo(vehicle) < 5,
                "he was left behind");
        done(helper, feet);
    }

    public static void rustbucketReturnsToUnloadedGround(GameTestHelper helper) {
        BlockPos feet = road(helper);
        ServerLevel level = helper.getLevel();
        Wheel wheel = driverOf(helper, park(helper, feet), "rvFarGone", feet, new ArrayList<>());
        RustbucketEntity vehicle = wheel.vehicle;
        GameTestChecks.atEnd(helper, vehicle::discard);
        Vec3 far = vehicle.position().add(4000, 0, 0);
        helper.assertTrue(!level.isLoaded(BlockPos.containing(far)), "it is loaded already");
        vehicle.rememberGround(far);
        vehicle.setPos(vehicle.getX(), level.getMinBuildHeight() - 100, vehicle.getZ());
        vehicle.tick();
        int ticked = vehicle.tickCount;
        // the chunk is made in the background, while test ticks run as fast as they can
        helper.succeedWhen(() -> {
            helper.assertTrue(level.getEntity(vehicle.getId()) == vehicle, "it is gone");
            helper.assertTrue(vehicle.tickCount > ticked + 20,
                    "it was ticked " + (vehicle.tickCount - ticked) + " times");
            helper.assertTrue(
                    wheel.driver.getVehicle() == vehicle && wheel.driver.distanceTo(vehicle) < 5,
                    "he is " + wheel.driver.distanceTo(vehicle) + " from it");
        });
    }

    public static void rustbucketRefusesClaimsThroughBlocks(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet);
        Wheel wheel = driverOf(helper, vehicle, "rvGhost", feet, new ArrayList<>());
        platform(helper, feet.offset(-3, 5, -6), feet.offset(3, 5, 6));
        Vec3 under = vehicle.position();
        claim(vehicle, wheel.driver, under.add(0, 6, 0), 0);
        assertPutBack(helper, vehicle, wheel.sent, under, "a spot above the roof");

        Vec3 over = under.add(0, 6, 0);
        vehicle.moveTo(over.x, over.y, over.z, 0, 0);
        wheel.clock.pass(500);
        wheel.sent.clear();
        claim(vehicle, wheel.driver, under, 0);
        assertPutBack(helper, vehicle, wheel.sent, over, "a spot under the floor");
        done(helper, feet);
    }

    public static void rustbucketCannotClimbAir(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet);
        Wheel wheel = driverOf(helper, vehicle, "rvClimber", feet, new ArrayList<>());
        double ground = vehicle.getY();
        climb(wheel);
        helper.assertTrue(vehicle.getY() - ground < 1.01,
                "it climbed " + (vehicle.getY() - ground) + " on nothing");

        // as far into a wall as the server lets a box be, which is no footing on it
        fill(helper, feet.offset(2, 0, -6), feet.offset(2, 5, 6), Blocks.STONE);
        vehicle.moveTo(vehicle.getX(), ground, vehicle.getZ(), 0, 0);
        wheel.clock.pass(500);
        claim(vehicle, wheel.driver, vehicle.position().add(0.15, 0, 0), 0);
        helper.assertTrue(!helper.getLevel().noCollision(vehicle, vehicle.getBoundingBox()),
                "it isn't in the wall");
        climb(wheel);
        helper.assertTrue(vehicle.getY() - ground < 1.01,
                "it climbed " + (vehicle.getY() - ground) + " up a wall");
        done(helper, feet);
    }

    public static void rustbucketFallsWhenLeftInMidAir(GameTestHelper helper) {
        BlockPos feet = road(helper);
        double ground = helper.absolutePos(feet).getY();
        platform(helper, feet.offset(-3, 4, -13), feet.offset(3, 4, -5));
        RustbucketEntity vehicle = park(helper, feet.offset(0, 5, -9));
        // as one that came back from the void and still hangs where it was
        CompoundTag tag = vehicle.saveWithoutId(new CompoundTag());
        tag.putBoolean("Adrift", true);
        vehicle.load(tag);
        Wheel wheel = driverOf(helper, vehicle, "rvLeaver", feet, new ArrayList<>());
        for (int tick = 0; tick < 100 && vehicle.getY() > ground + 4; tick++) {
            wheel.tick(1, 0);
        }
        helper.assertTrue(vehicle.getY() > ground && !vehicle.onGround(),
                "it isn't in the air at " + (vehicle.getY() - ground));
        wheel.driver.stopRiding();
        for (int tick = 0; tick < 60; tick++) {
            vehicle.tick();
        }
        helper.assertTrue(vehicle.getY() == ground,
                "it hangs " + (vehicle.getY() - ground) + " up");
        done(helper, feet);
    }

    public static void rustbucketLandsAgainstALedge(GameTestHelper helper) {
        BlockPos feet = road(helper);
        double ground = helper.absolutePos(feet).getY();
        double face = helper.absolutePos(feet).getZ() + 5;
        fill(helper, feet.offset(-10, 0, 5), feet.offset(10, 0, 16), Blocks.STONE);
        Wheel wheel = driverOf(helper, park(helper, feet.offset(0, 0, -10)), "rvLander", feet,
                new ArrayList<>());
        RustbucketEntity vehicle = wheel.vehicle;
        double nose = RustbucketBoxes.SPACING + RustbucketBoxes.WIDTH / 2;
        while (vehicle.getZ() + nose + 1.0 < face) {
            wheel.tick(1, 0);
        }
        for (RustbucketEntity each : List.of(vehicle, wheel.client)) {
            each.moveTo(each.getX(), ground + 0.5, each.getZ(), 0, 0);
            each.setOnGround(false);
        }
        for (int tick = 0; tick < 6; tick++) {
            wheel.tick(1, 0);
            helper.assertTrue(vehicle.velocity().z > 0.4,
                    "the ledge stopped it: " + vehicle.velocity() + " at " + vehicle.position());
        }
        helper.assertTrue(vehicle.getY() == ground + 1 && vehicle.getZ() + nose > face,
                "it didn't get up: " + vehicle.position());
        assertNotCorrected(helper, wheel.sent);
        done(helper, feet);
    }

    public static void rustbucketSeatsTurnSmoothly(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        vehicle.positionRider(owner);
        Vec3 seat = owner.position();
        List<AABB> boxes = vehicle.boxes();
        // less than one of the steps the boxes turn in
        vehicle.setYRot(1.0F);
        vehicle.positionRider(owner);
        helper.assertTrue(boxes.equals(vehicle.boxes()), "the boxes turned");
        helper.assertTrue(!owner.position().equals(seat), "his seat didn't turn");
        done(helper, feet);
    }

    public static void rustbucketSparesPlayersWithPvpOff(GameTestHelper helper) {
        BlockPos feet = road(helper);
        // a drop a block to the side of the one in the way
        fill(helper, feet.offset(-10, -3, -13), feet.offset(-2, -1, 16), Blocks.AIR);
        MinecraftServer server = helper.getLevel().getServer();
        boolean pvp = server.isPvpAllowed();
        GameTestChecks.atEnd(helper, () -> server.setPvpAllowed(pvp));
        server.setPvpAllowed(false);
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        ServerPlayer bystander =
                rider(helper, "rvSpared", feet.offset(-1, 0, 4), new ArrayList<>());
        bystander.setOnGround(true);
        AABB body = bystander.getBoundingBox();

        // rolling with nobody at the wheel
        for (int tick = 0; tick < 20; tick++) {
            vehicle.drive(1, 0, false);
        }
        vehicle.moveTo(vehicle.getX(), vehicle.getY(),
                body.minZ - 0.2 - RustbucketBoxes.SPACING - RustbucketBoxes.WIDTH / 2, 0, 0);
        for (int tick = 0; tick < 10; tick++) {
            vehicle.tick();
        }
        helper.assertTrue(vehicle.boxes().stream().noneMatch(body::intersects),
                "it rolled into him");

        vehicle.moveTo(vehicle.getX(), vehicle.getY(), helper.absolutePos(feet).getZ() - 7.5, 0, 0);
        Wheel wheel = driverOf(helper, vehicle, "rvBully", feet, new ArrayList<>());
        for (int tick = 0; tick < 50; tick++) {
            wheel.tick(1, 0);
            helper.assertTrue(vehicle.boxes().stream().noneMatch(body::intersects),
                    "it was driven into him at tick " + tick);
        }
        helper.assertTrue(!bystander.hurtMarked, "he was shoved towards the drop");
        helper.assertTrue(corrected(wheel.sent), "he didn't stop it");

        server.setPvpAllowed(true);
        wheel.resetClient();
        for (int tick = 0; tick < 40; tick++) {
            wheel.tick(1, 0);
        }
        helper.assertTrue(bystander.hurtMarked, "with PvP on he wasn't shoved");
        done(helper, feet);
    }

    public static void rustbucketFloatsAndCrawls(GameTestHelper helper) {
        BlockPos feet = road(helper);
        pool(helper, feet, -12, 15, 3, Blocks.WATER);
        double afloat = afloat(helper, feet, 3);
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        tick(vehicle, 60);
        assertHeight(helper, vehicle, afloat, "parked in deep water");
        tick(vehicle, 100);
        assertHeight(helper, vehicle, afloat, "left there");
        // falling water, which would carry it up a fall
        var falling = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8);
        BlockPos.betweenClosed(feet.offset(1, 3, -12), feet.offset(1, 5, 0))
            .forEach(pos -> helper.setBlock(pos, falling));
        tick(vehicle, 40);
        assertHeight(helper, vehicle, afloat, "under a waterfall");
        fill(helper, feet.offset(1, 3, -12), feet.offset(1, 5, 0), Blocks.AIR);

        List<Packet<?>> sent = new ArrayList<>();
        Wheel wheel = driverOf(helper, vehicle, "rvSailor", feet, sent);
        keys(wheel.driver, 1, true);
        for (int tick = 0; tick < 70; tick++) {
            wheel.tick(1, 0);
            assertHeight(helper, vehicle, afloat, "driven, at tick " + tick);
        }
        assertSpeed(helper, vehicle.velocity(), RustbucketDrive.CRUISE / 4, "in water");
        helper.assertTrue(vehicle.energy() == RustbucketEntity.MAX_ENERGY,
                "the thrusters burnt energy in water: " + vehicle.energy());
        assertNotCorrected(helper, sent);
        helper.assertTrue(!kicked(sent), "he was kicked afloat");
        done(helper, feet);
    }

    public static void rustbucketSurfacesFromBelow(GameTestHelper helper) {
        BlockPos feet = road(helper);
        pool(helper, feet, -12, 8, 5, Blocks.WATER);
        double ground = helper.absolutePos(feet).getY();
        double afloat = afloat(helper, feet, 5);
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -4));
        for (int tick = 0; tick < 60; tick++) {
            double from = vehicle.getY();
            vehicle.tick();
            double up = vehicle.getY() - from;
            helper.assertTrue(up >= 0.0 && up <= 0.1 + 1.0E-9, "it went up " + up + " in a tick");
        }
        assertHeight(helper, vehicle, afloat, "parked at the bottom");

        vehicle.moveTo(vehicle.getX(), ground, vehicle.getZ(), 0, 0);
        List<Packet<?>> sent = new ArrayList<>();
        Wheel wheel = driverOf(helper, vehicle, "rvDiver", feet, sent);
        for (int tick = 0; tick < 60; tick++) {
            wheel.tick(0, 0);
        }
        assertHeight(helper, vehicle, afloat, "with a driver");
        helper.assertTrue(wheel.driver.getVehicle() == vehicle, "he was dropped");
        assertNotCorrected(helper, sent);
        done(helper, feet);
    }

    public static void rustbucketDrivesOutUpABank(GameTestHelper helper) {
        BlockPos feet = road(helper);
        pool(helper, feet, -12, 1, 2, Blocks.WATER);
        double ground = helper.absolutePos(feet).getY();
        double face = helper.absolutePos(feet).getZ() + 2;
        double afloat = afloat(helper, feet, 2);
        // flush with the water, one block above it, and two, which is too high
        for (int height : new int[] {2, 3, 4}) {
            fill(helper, feet.offset(-10, 0, 2), feet.offset(10, 3, 16), Blocks.AIR);
            platform(helper, feet.offset(-10, 0, 2), feet.offset(10, height - 1, 16));
            RustbucketEntity vehicle = park(helper, feet.offset(0, 1, -6));
            tick(vehicle, 20);
            assertHeight(helper, vehicle, afloat, "before the bank");
            for (int tick = 0; tick < 120 && vehicle.getZ() < face + 5; tick++) {
                vehicle.drive(1, 0, false);
            }
            if (height < 4) {
                assertHeight(helper, vehicle, ground + height, "up a bank " + height + " high");
                helper.assertTrue(vehicle.getZ() >= face + 5, "it stuck at " + vehicle.position());
            } else {
                assertStops(helper, vehicle, RustbucketBoxes.FRONT, face);
                assertHeight(helper, vehicle, afloat, "against a two-block bank");
            }
            vehicle.discard();
        }

        fill(helper, feet.offset(-10, 3, 2), feet.offset(10, 3, 16), Blocks.AIR);
        List<Packet<?>> sent = new ArrayList<>();
        RustbucketEntity vehicle = park(helper, feet.offset(0, 1, -6));
        Wheel wheel = driverOf(helper, vehicle, "rvLanding", feet, sent);
        for (int tick = 0; tick < 120 && vehicle.getZ() < face + 5; tick++) {
            wheel.tick(1, 0);
        }
        assertHeight(helper, vehicle, ground + 3, "driven out");
        // back in: it stays up while any box is over the bank, and then settles
        for (int tick = 0; tick < 200 && vehicle.getZ() > face - 8; tick++) {
            double from = vehicle.getY();
            wheel.tick(-1, 0);
            helper.assertTrue(vehicle.getY() <= from + 1.0E-9, "it popped up reversing in");
            if (RustbucketBoxes.box(vehicle.position(), 0, RustbucketBoxes.FRONT).maxZ > face
                    + 0.3) {
                assertHeight(helper, vehicle, ground + 3, "still on the bank");
            }
        }
        for (int tick = 0; tick < 40; tick++) {
            wheel.tick(0, 0);
        }
        assertHeight(helper, vehicle, afloat, "afloat again");
        assertNotCorrected(helper, sent);
        done(helper, feet);
    }

    public static void rustbucketBurnsInLava(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer human = seatedOwner(helper, vehicle, feet);
        ServerPlayer tall = rider(helper, "rvTall", feet.offset(3, 0, 0), new ArrayList<>());
        wear(tall);
        helper.assertTrue(turnInto(tall, "wildvine"), "he couldn't transform");
        board(helper, tall, vehicle);
        float tallHealth = tall.getHealth();
        float humanHealth = human.getHealth();

        // fire and magma under it, on a dry floor
        floor(helper, feet, -5, 5, Blocks.MAGMA_BLOCK);
        BlockPos.betweenClosed(feet.offset(-2, 0, -2), feet.offset(2, 0, 3))
            .forEach(pos -> helper.setBlock(pos, Blocks.FIRE));
        ride(vehicle, 60, human, tall);
        assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH);
        assertUnburnt(helper, human, humanHealth, "over fire");
        assertUnburnt(helper, tall, tallHealth, "with his feet in fire");
        fill(helper, feet.offset(-2, 0, -2), feet.offset(2, 0, 3), Blocks.AIR);
        floor(helper, feet, -5, 5, Blocks.STONE);

        pool(helper, feet, -12, 8, 2, Blocks.LAVA);
        // where the driver's game would float it, which the server leaves to him
        vehicle.setPos(vehicle.getX(), afloat(helper, feet, 2), vehicle.getZ());
        ride(vehicle, 100, human, tall);
        // five seconds of it, once a second however many boxes are in
        assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH - 20.0F);
        assertHeight(helper, vehicle, afloat(helper, feet, 2), "on lava");
        helper.assertTrue(tall.getY() < vehicle.getY(), "his feet aren't under the floor");
        assertUnburnt(helper, human, humanHealth, "on lava");
        assertUnburnt(helper, tall, tallHealth, "with his feet under the floor on lava");

        vehicle.setPos(vehicle.getX(), helper.absolutePos(feet).getY(), vehicle.getZ());
        vehicle.setHealth(4.0F);
        ride(vehicle, 21, human, tall);
        helper.assertTrue(vehicle.isWreck() && vehicle.health() == 0.0F, "it isn't a wreck");
        ride(vehicle, 40, human, tall);
        helper.assertTrue(human.getHealth() < humanHealth || !human.isAlive(),
                "a wreck's rider doesn't burn");
        assertHeight(helper, vehicle, afloat(helper, feet, 2), "as a wreck");
        vehicle.setHealth(30.0F);
        tick(vehicle, 100);
        assertHealth(helper, vehicle, 30.0F);
        done(helper, feet);
    }

    public static void rustbucketFallsHurtIt(GameTestHelper helper) {
        BlockPos feet = road(helper);
        double ground = helper.absolutePos(feet).getY();
        float[][] falls = {{8, 200}, {20, 155}, {60, 5}};
        for (float[] fall : falls) {
            RustbucketEntity vehicle = park(helper, feet.offset(0, (int) fall[0], 0));
            land(helper, vehicle, ground);
            assertHealth(helper, vehicle, fall[1]);
            tick(vehicle, 20);
            assertHealth(helper, vehicle, fall[1]);
            vehicle.discard();
        }

        RustbucketEntity stepping = park(helper, feet);
        for (int drop = 0; drop < 10; drop++) {
            stepping.setPos(stepping.getX(), ground + 1, stepping.getZ());
            stepping.setOnGround(false);
            land(helper, stepping, ground);
        }
        assertHealth(helper, stepping, RustbucketEntity.MAX_HEALTH);
        stepping.discard();

        // saved half way down
        RustbucketEntity falling = park(helper, feet.offset(0, 20, 0));
        tick(falling, 12);
        helper.assertTrue(falling.getY() > ground + 5, "it is down already");
        CompoundTag tag = falling.saveWithoutId(new CompoundTag());
        falling.discard();
        RustbucketEntity loaded = load(helper, tag);
        helper.getLevel().addFreshEntity(loaded);
        land(helper, loaded, ground);
        assertHealth(helper, loaded, 155);

        // what it dropped on the way into the void is forgotten, also where it hangs afterwards
        loaded.setPos(loaded.getX(), ground + 30, loaded.getZ());
        loaded.setOnGround(false);
        tick(loaded, 25);
        helper.assertTrue(loaded.getY() < ground + 22, "it hasn't fallen far enough to matter");
        loaded.rememberGround(Vec3.atBottomCenterOf(helper.absolutePos(feet.offset(0, 10, 0))));
        loaded.setPos(loaded.getX(), helper.getLevel().getMinBuildHeight() - 100, loaded.getZ());
        loaded.tick();
        loaded.setHealth(RustbucketEntity.MAX_HEALTH);
        platform(helper, feet.offset(-3, 9, -6), feet.offset(3, 9, 6));
        tick(loaded, 20);
        assertHealth(helper, loaded, RustbucketEntity.MAX_HEALTH);
        loaded.discard();
        fill(helper, feet.offset(-3, 9, -6), feet.offset(3, 9, 6), Blocks.AIR);

        for (int depth : new int[] {1, 3}) {
            for (var liquid : List.of(Blocks.WATER, Blocks.LAVA)) {
                pool(helper, feet, -12, 8, depth, liquid);
                RustbucketEntity splashing = park(helper, feet.offset(0, 30, 0));
                tick(splashing, 100);
                String into = depth + " deep " + liquid.getDescriptionId();
                helper.assertTrue(splashing.getY() < ground + depth, "it never got into " + into);
                // lava has cost what it costs to sit in, and the fall nothing
                float left = splashing.health();
                helper.assertTrue(liquid == Blocks.WATER ? left == 200.0F : left >= 180.0F,
                        "a fall into " + into + " left it " + left);
                splashing.discard();
                fill(helper, feet.offset(-7, 0, -12), feet.offset(7, depth - 1, 8), Blocks.AIR);
            }
        }
        done(helper, feet);
    }

    public static void rustbucketDrivenFallsCountOnce(GameTestHelper helper) {
        BlockPos feet = road(helper);
        double ground = helper.absolutePos(feet).getY();
        Wheel wheel = onAPlatform(helper, feet, 20, "rvJumper");
        float health = wheel.driver.getHealth();
        boolean falling = false;
        for (int tick = 0; tick < 150 && wheel.vehicle.getY() > ground + 1.0E-6; tick++) {
            falling |= wheel.vehicle.getY() < ground + 20;
            wheel.tick(falling ? 0 : 1, 0);
        }
        assertHeight(helper, wheel.vehicle, ground, "off the platform");
        assertHealth(helper, wheel.vehicle, 155);
        for (int tick = 0; tick < 30; tick++) {
            wheel.tick(0, 0);
        }
        assertHealth(helper, wheel.vehicle, 155);
        helper.assertTrue(
                wheel.driver.getHealth() == health && wheel.driver.getVehicle() == wheel.vehicle,
                "the driver was hurt");
        assertNotCorrected(helper, wheel.sent);
        wheel.driver.stopRiding();
        tick(wheel.vehicle, 30);
        assertHealth(helper, wheel.vehicle, 155);
        wheel.vehicle.discard();

        // a client that comes down half a block at a time
        fill(helper, feet.offset(-3, 19, -13), feet.offset(3, 19, -5), Blocks.AIR);
        List<Packet<?>> sent = new ArrayList<>();
        Wheel sly = driverOf(helper, park(helper, feet.offset(0, 20, 0)), "rvSly", feet, sent);
        for (int packet = 0; packet < 40; packet++) {
            claim(sly.vehicle, sly.driver, sly.vehicle.position().add(0, -0.5, 0), 0);
        }
        assertHeight(helper, sly.vehicle, ground, "after small claims");
        assertHealth(helper, sly.vehicle, 155);
        assertNotCorrected(helper, sent);
        done(helper, feet);
    }

    public static void rustbucketGoesDownStepsUnhurt(GameTestHelper helper) {
        BlockPos feet = road(helper);
        double ground = helper.absolutePos(feet).getY();
        platform(helper, feet.offset(-3, -1, 17), feet.offset(3, -1, 22));
        platform(helper, feet.offset(-3, 0, -13), feet.offset(3, 9, -6));
        for (int step = 1; step < 10; step++) {
            platform(helper, feet.offset(-3, 0, -7 + 2 * step),
                    feet.offset(3, 9 - step, -6 + 2 * step));
        }
        List<Packet<?>> sent = new ArrayList<>();
        Wheel wheel =
                driverOf(helper, park(helper, feet.offset(0, 10, -10)), "rvStairs", feet, sent);
        for (int tick = 0; tick < 100 && wheel.vehicle.getY() > ground + 1.0E-6; tick++) {
            wheel.tick(1, 0);
        }
        assertHeight(helper, wheel.vehicle, ground, "at the foot of ten steps");
        assertHealth(helper, wheel.vehicle, RustbucketEntity.MAX_HEALTH);
        assertNotCorrected(helper, sent);
        done(helper, feet);
    }

    public static void rustbucketCannotSwimIntoTheAir(GameTestHelper helper) {
        BlockPos feet = road(helper);
        pool(helper, feet, -12, 8, 5, Blocks.WATER);
        double ground = helper.absolutePos(feet).getY();
        double afloat = afloat(helper, feet, 5);
        List<Packet<?>> sent = new ArrayList<>();
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -4));
        vehicle.setPos(vehicle.getX(), afloat, vehicle.getZ());
        Wheel wheel = driverOf(helper, vehicle, "rvFlyer", feet, sent);
        Vec3 floating = vehicle.position();
        claim(vehicle, wheel.driver, floating.add(0, 1, 0), 0);
        assertPutBack(helper, vehicle, sent, floating, "a block out of the water");
        for (int packet = 0; packet < 40; packet++) {
            wheel.clock.pass(50);
            claim(vehicle, wheel.driver, vehicle.position().add(0, 0.1, 0), 0);
        }
        helper.assertTrue(vehicle.getY() <= afloat + 2.0E-3,
                "it swam " + (vehicle.getY() - afloat) + " into the air");

        // deep down, it comes up no faster than it floats
        wheel.clock.pass(500);
        claim(vehicle, wheel.driver, new Vec3(vehicle.getX(), ground + 1.5, vehicle.getZ()), 0);
        assertHeight(helper, vehicle, ground + 1.5, "sent down");
        for (int packet = 0; packet < 8; packet++) {
            claim(vehicle, wheel.driver, vehicle.position().add(0, 0.5, 0), 0);
        }
        double banked = vehicle.getY() - ground - 1.5;
        helper.assertTrue(banked <= 1.2 + 1.0E-3, "it shot up " + banked + " through water");
        double from = vehicle.getY();
        wheel.clock.pass(50);
        claim(vehicle, wheel.driver, vehicle.position().add(0, 0.5, 0), 0);
        helper.assertTrue(vehicle.getY() == from, "a tick later it took half a block more");
        done(helper, feet);
    }

    public static void rustbucketHoldsAtMissingChunks(GameTestHelper helper) {
        BlockPos feet = road(helper);
        ServerLevel level = helper.getLevel();
        BlockPos far = helper.absolutePos(feet).offset(-6000, 0, 6000);
        ChunkPos here = new ChunkPos(far);
        ChunkPos next = new ChunkPos(here.x, here.z + 1);
        level.getChunk(here.x, here.z);
        helper.assertTrue(!level.getChunkSource().hasChunk(next.x, next.z),
                "the next chunk is here already");
        // no neighbour updates, which would ask for the next chunk
        List<BlockPos> floor = BlockPos
            .betweenClosedStream(here.getMinBlockX() + 5, far.getY() - 1, here.getMinBlockZ() + 1,
                    here.getMinBlockX() + 11, far.getY() - 1, here.getMinBlockZ() + 14)
            .map(BlockPos::immutable)
            .toList();
        floor.forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), 18));
        GameTestChecks.atEnd(helper, () -> floor
            .forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18)));
        RustbucketEntity vehicle = EntityTypesInit.RUSTBUCKET.get().create(level);
        vehicle.moveTo(here.getMinBlockX() + 8, far.getY(), here.getMinBlockZ() + 6, 0, 0);
        level.addFreshEntity(vehicle);
        GameTestChecks.atEnd(helper, vehicle::discard);
        List<Packet<?>> sent = new ArrayList<>();
        Wheel wheel = driverOf(helper, vehicle, "rvExplorer", feet, sent);
        double edge = next.getMinBlockZ();
        for (int tick = 0; tick < 130; tick++) {
            wheel.tick(1, 0);
        }
        double nose = RustbucketBoxes.box(vehicle.position(), 0, RustbucketBoxes.FRONT).maxZ;
        helper.assertTrue(nose <= edge + 1.0E-3 && nose > edge - 1.0,
                "its nose is " + (edge - nose) + " short of the missing chunk");
        helper.assertTrue(wheel.driver.getVehicle() == vehicle, "he was dropped");
        assertNotCorrected(helper, sent);
        helper.assertTrue(!kicked(sent), "he was kicked for waiting");

        Vec3 held = vehicle.position();
        claim(vehicle, wheel.driver, held.add(0, 0, 1), 0);
        assertPutBack(helper, vehicle, sent, held, "a spot in a missing chunk");
        helper.assertTrue(!level.getChunkSource().hasChunk(next.x, next.z), "it loaded the chunk");

        level.getChunk(next.x, next.z);
        wheel.resetClient();
        for (int tick = 0; tick < 15; tick++) {
            wheel.tick(1, 0);
        }
        helper.assertTrue(vehicle.getZ() > held.z + 1, "it didn't let go: " + vehicle.position());
        done(helper, feet);
    }

    public static void rustbucketStopsAtTheBorder(GameTestHelper helper) {
        BlockPos feet = road(helper);
        WorldBorder border = helper.getLevel().getWorldBorder();
        double x = border.getCenterX();
        double z = border.getCenterZ();
        double size = border.getSize();
        GameTestChecks.atEnd(helper, () -> {
            border.setCenter(x, z);
            border.setSize(size);
        });
        BlockPos at = helper.absolutePos(feet);
        border.setCenter(at.getX(), at.getZ() - 40);
        border.setSize(100);
        double edge = at.getZ() + 10;
        List<Packet<?>> sent = new ArrayList<>();
        Wheel wheel = driverOf(helper, park(helper, feet.offset(0, 0, -6)), "rvBorder", feet, sent);
        for (int tick = 0; tick < 80; tick++) {
            wheel.tick(1, 0);
        }
        assertStops(helper, wheel.vehicle, RustbucketBoxes.FRONT, edge);
        assertNotCorrected(helper, sent);
        Vec3 stopped = wheel.vehicle.position();
        claim(wheel.vehicle, wheel.driver, stopped.add(0, 0, 0.2), 0);
        assertPutBack(helper, wheel.vehicle, sent, stopped, "a spot past the border");
        wheel.resetClient();
        for (int tick = 0; tick < 30; tick++) {
            wheel.tick(-1, 0);
        }
        helper.assertTrue(wheel.vehicle.getZ() < stopped.z - 2, "there is no way back");
        done(helper, feet);
    }

    public static void rustbucketStaysWholeInPortals(GameTestHelper helper) {
        BlockPos feet = road(helper);
        ServerLevel level = helper.getLevel();
        double ground = helper.absolutePos(feet).getY();
        // end portal round the boxes and the riders' legs, where it drives in and parks
        put(helper, feet.offset(-3, 0, 1), feet.offset(3, 0, 11), Blocks.END_PORTAL);
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -7));
        vehicle.storage().setItem(0, new ItemStack(Items.DIAMOND, 3));
        List<Packet<?>> sent = new ArrayList<>();
        Wheel wheel = driverOf(helper, vehicle, "rvPortals", feet, sent);
        ServerPlayer tall = rider(helper, "rvTall", feet.offset(4, 0, 0), new ArrayList<>());
        wear(tall);
        helper.assertTrue(turnInto(tall, "wildvine"), "he couldn't transform");
        board(helper, tall, vehicle);
        for (int tick = 0; tick < 80; tick++) {
            wheel.tick(tick < 22 ? 1 : 0, 0);
            ride(vehicle, 0, wheel.driver, tall);
            assertAboard(helper, vehicle, wheel.driver, tall);
        }
        assertNotCorrected(helper, sent);
        assertHeight(helper, vehicle, ground, "in the end portal");
        helper.assertTrue(level.getBlockState(vehicle.blockPosition()).is(Blocks.END_PORTAL),
                "it isn't in the portal: " + vehicle.position());
        wheel.driver.stopRiding();
        tall.stopRiding();
        tick(vehicle, 20);
        helper.assertTrue(!vehicle.isRemoved() && vehicle.level() == level,
                "an end portal took it");
        for (int box : new int[] {RustbucketBoxes.FRONT, RustbucketBoxes.REAR}) {
            RustbucketPartEntity part = vehicle.part(box);
            helper.assertTrue(part != null && !part.isRemoved() && part.level() == level,
                    "it lost box " + box);
        }
        helper.assertTrue(vehicle.storage().getItem(0).getCount() == 3, "it lost its storage");

        wheel.driver.startRiding(vehicle, true);
        tall.startRiding(vehicle, true);
        vehicle.tick();
        put(helper, feet.offset(-3, 0, -2), feet.offset(3, 3, -2), Blocks.NETHER_PORTAL);
        wheel.resetClient();
        for (int tick = 0; tick < 90; tick++) {
            wheel.tick(-1, 0);
            ride(vehicle, 0, wheel.driver, tall);
        }
        helper.assertTrue(vehicle.getZ() < helper.absolutePos(feet).getZ() - 3,
                "it didn't drive through: " + vehicle.position());
        helper.assertTrue(!vehicle.isRemoved() && vehicle.level() == level,
                "a nether portal took it");
        assertHeight(helper, vehicle, ground, "past the nether portal");
        assertAboard(helper, vehicle, wheel.driver, tall);

        // an end gateway moves whatever isn't cooling down
        helper.assertTrue(
                !TheEndGatewayBlockEntity.canEntityTeleport(vehicle)
                        && !TheEndGatewayBlockEntity
                            .canEntityTeleport(vehicle.part(RustbucketBoxes.FRONT))
                        && !TheEndGatewayBlockEntity.canEntityTeleport(tall),
                "a gateway would take it apart");
        done(helper, feet);
    }

    public static void rustbucketIsNotTrappedByOddBlocks(GameTestHelper helper) {
        BlockPos feet = road(helper);
        double ground = helper.absolutePos(feet).getY();
        // powder snow two deep and longer than the vehicle, which would hold it in a pit
        platform(helper, feet.offset(-3, -3, -1), feet.offset(3, -3, 12));
        fill(helper, feet.offset(-10, -2, -1), feet.offset(10, -1, 12), Blocks.POWDER_SNOW);
        floor(helper, feet, -6, -6, Blocks.HONEY_BLOCK);
        floor(helper, feet, -4, -4, Blocks.SLIME_BLOCK);
        floor(helper, feet, -2, -2, Blocks.SOUL_SAND);
        put(helper, feet.offset(-3, 0, 3), feet.offset(3, 0, 3), Blocks.COBWEB);
        put(helper, feet.offset(-3, 0, 5), feet.offset(3, 0, 5), Blocks.SWEET_BERRY_BUSH);
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -9));
        for (int tick = 0; tick < 60; tick++) {
            vehicle.drive(1, 0, false);
            helper.assertTrue(Math.abs(vehicle.getY() - ground) < 0.2,
                    "it is " + (vehicle.getY() - ground) + " up at " + vehicle.getZ());
        }
        helper.assertTrue(vehicle.getZ() > helper.absolutePos(feet).getZ() + 10,
                "it stuck at " + vehicle.position());
        assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH);
        vehicle.discard();

        fill(helper, feet.offset(-10, -2, -1), feet.offset(10, -2, 12), Blocks.AIR);
        fill(helper, feet.offset(-10, -1, -1), feet.offset(10, -1, 12), Blocks.STONE);
        pool(helper, feet, -12, 8, 3, Blocks.WATER);
        put(helper, feet.offset(-2, 0, -4), feet.offset(2, 2, 4), Blocks.BUBBLE_COLUMN);
        RustbucketEntity bubbled = park(helper, feet);
        tick(bubbled, 80);
        assertHeight(helper, bubbled, afloat(helper, feet, 3), "over a bubble column");
        done(helper, feet);
    }

    public static void rustbucketKeepsBushesOffItsRiders(GameTestHelper helper) {
        BlockPos feet = road(helper);
        put(helper, feet.offset(-3, 0, -2), feet.offset(3, 0, 8),
                Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
        List<Packet<?>> sent = new ArrayList<>();
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -7));
        Wheel wheel = driverOf(helper, vehicle, "rvPicker", feet, sent);
        ServerPlayer friend = seatedRider(helper, "rvFriend", vehicle, feet);
        float health = friend.getHealth();
        for (int tick = 0; tick < 30; tick++) {
            wheel.tick(1, 0);
            ride(vehicle, 0, wheel.driver, friend);
        }
        helper.assertTrue(
                helper.getLevel().getBlockState(friend.blockPosition()).is(Blocks.SWEET_BERRY_BUSH),
                "he isn't in the bushes: " + friend.position());
        for (ServerPlayer rider : List.of(wheel.driver, friend)) {
            helper.assertTrue(rider.getHealth() == health,
                    "the bushes left " + rider.getScoreboardName() + " " + rider.getHealth());
        }
        assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH);

        // parked, or the wreck would coast out of the cactus
        wheel.driver.stopRiding();
        ride(vehicle, 80, friend);
        BlockPos seat = friend.blockPosition();
        helper.getLevel().setBlock(seat, Blocks.CACTUS.defaultBlockState(), 18);
        GameTestChecks.atEnd(helper,
                () -> helper.getLevel().setBlock(seat, Blocks.AIR.defaultBlockState(), 18));
        ride(vehicle, 20, friend);
        helper.assertTrue(friend.getHealth() == health, "a cactus left him " + friend.getHealth());

        vehicle.setHealth(0.0F);
        ride(vehicle, 20, friend);
        helper.assertTrue(friend.getHealth() < health, "a wreck keeps the cactus off");
        done(helper, feet);
    }

    public static void rustbucketKeepsItsRidersFromFreezing(GameTestHelper helper) {
        BlockPos feet = road(helper);
        put(helper, feet.offset(-3, 0, -6), feet.offset(3, 0, 6), Blocks.POWDER_SNOW);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        float health = owner.getHealth();
        ride(vehicle, 200, owner);
        helper.assertTrue(owner.isInPowderSnow, "he isn't in the snow: " + owner.position());
        helper.assertTrue(owner.getTicksFrozen() <= 1 && owner.getHealth() == health,
                "he froze: " + owner.getTicksFrozen() + ", " + owner.getHealth() + " health");
        vehicle.setHealth(0.0F);
        ride(vehicle, 40, owner);
        helper.assertTrue(owner.getTicksFrozen() > 20,
                "a wreck keeps the cold out: " + owner.getTicksFrozen());
        done(helper, feet);
    }

    public static void rustbucketCarriesRidersThroughLava(GameTestHelper helper) {
        BlockPos feet = road(helper);
        pool(helper, feet, -12, 15, 2, Blocks.LAVA);
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        vehicle.setPos(vehicle.getX(), afloat(helper, feet, 2), vehicle.getZ());
        ServerPlayer alight = rider(helper, "rvAlight", feet.offset(9, 0, 0), new ArrayList<>());
        // not a multiple of 20, or his own fire hurts him before he is in the lava
        alight.setRemainingFireTicks(90);
        board(helper, alight, vehicle);
        ServerPlayer creative =
                rider(helper, "rvCreative", feet.offset(9, 0, 2), new ArrayList<>());
        creative.getAbilities().invulnerable = true;
        board(helper, creative, vehicle);
        List<Packet<?>> sent = new ArrayList<>();
        Wheel wheel = driverOf(helper, vehicle, "rvLavaDriver", feet, sent);
        float health = wheel.driver.getHealth();
        double from = vehicle.getZ();
        ride(vehicle, 0, wheel.driver, alight, creative);
        for (int tick = 0; tick < 80; tick++) {
            wheel.tick(1, 0);
            ride(vehicle, 0, wheel.driver, alight, creative);
            assertUnburnt(helper, wheel.driver, health, "crossing lava at tick " + tick);
            assertUnburnt(helper, creative, health, "crossing lava at tick " + tick);
            helper.assertTrue(
                    alight.getRemainingFireTicks() > 0 && alight.getRemainingFireTicks() <= 90
                            && alight.getHealth() == health,
                    "the fire he brought aboard became " + alight.getRemainingFireTicks() + ", at "
                            + alight.getHealth() + " health");
        }
        helper.assertTrue(vehicle.getZ() > from + 6, "it got no further than " + vehicle.getZ());
        helper.assertTrue(vehicle.health() < RustbucketEntity.MAX_HEALTH,
                "it was never in the lava");
        assertNotCorrected(helper, sent);
        done(helper, feet);
    }

    public static void rustbucketPutsOutFireThatDoesNoDamage(GameTestHelper helper) {
        BlockPos feet = road(helper);
        ServerLevel level = helper.getLevel();
        var rule = level.getGameRules().getRule(GameRules.RULE_FIRE_DAMAGE);
        boolean damaging = rule.get();
        GameTestChecks.atEnd(helper, () -> rule.set(damaging, level.getServer()));
        rule.set(false, level.getServer());
        pool(helper, feet, -12, 8, 2, Blocks.LAVA);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.setPos(vehicle.getX(), afloat(helper, feet, 2), vehicle.getZ());
        ServerPlayer owner = seatedOwner(helper, vehicle, feet);
        ride(vehicle, 5, owner);
        helper.assertTrue(owner.getRemainingFireTicks() > 0, "the lava never lit him");
        vehicle.positionRider(owner);
        helper.assertTrue(owner.getRemainingFireTicks() <= 0,
                "he stays alight: " + owner.getRemainingFireTicks());
        done(helper, feet);
    }

    public static void rustbucketWaitsBetweenLavaHitsAcrossAReload(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet);
        tick(vehicle, 1);
        pool(helper, feet, -12, 8, 2, Blocks.LAVA);
        tick(vehicle, 20);
        assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH - 4.0F);

        CompoundTag tag = vehicle.saveWithoutId(new CompoundTag());
        vehicle.discard();
        RustbucketEntity loaded = load(helper, tag);
        helper.getLevel().addFreshEntity(loaded);
        tick(loaded, 9);
        assertHealth(helper, loaded, RustbucketEntity.MAX_HEALTH - 4.0F);
        tick(loaded, 1);
        assertHealth(helper, loaded, RustbucketEntity.MAX_HEALTH - 8.0F);
        done(helper, feet);
    }

    public static void rustbucketBreaksLilyPads(GameTestHelper helper) {
        BlockPos feet = road(helper);
        pool(helper, feet, -12, 15, 2, Blocks.WATER);
        double afloat = afloat(helper, feet, 2);
        BlockPos from = feet.offset(-7, 2, 0);
        BlockPos to = feet.offset(7, 2, 10);
        put(helper, from, to, Blocks.LILY_PAD);
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -6));
        tick(vehicle, 20);
        for (int tick = 0; tick < 60; tick++) {
            vehicle.drive(1, 0, false);
            assertHeight(helper, vehicle, afloat, "among lily pads at tick " + tick);
        }
        helper.assertTrue(vehicle.getZ() > helper.absolutePos(feet).getZ(),
                "it stuck at " + vehicle.position());
        assertNoPads(helper, vehicle);
        helper.assertTrue(helper.getBlockState(feet.offset(0, 2, 10)).is(Blocks.LILY_PAD),
                "it broke a pad it never touched");
        helper.assertTrue(!items(helper, feet, Items.LILY_PAD).isEmpty(), "they dropped nothing");
        vehicle.discard();

        put(helper, from, to, Blocks.LILY_PAD);
        RustbucketEntity falling = park(helper, feet.offset(0, 20, 6));
        tick(falling, 100);
        assertHeight(helper, falling, afloat, "after falling through lily pads");
        assertHealth(helper, falling, RustbucketEntity.MAX_HEALTH);
        assertNoPads(helper, falling);
        falling.discard();

        // a pad only the turned nose reaches is no wall to the server
        RustbucketEntity turning = park(helper, feet.offset(0, 0, -6));
        turning.setPos(turning.getX(), afloat, turning.getZ());
        List<Packet<?>> sent = new ArrayList<>();
        Wheel wheel = driverOf(helper, turning, "rvGardener", feet, sent);
        BlockPos pad = feet.offset(-3, 2, -4);
        put(helper, pad, pad, Blocks.LILY_PAD);
        claim(turning, wheel.driver, turning.position(), 45);
        assertNotCorrected(helper, sent);
        helper.assertTrue(turning.getYRot() == 45 && helper.getBlockState(pad).isAir(),
                "it turned to " + turning.getYRot() + " by a " + helper.getBlockState(pad));
        done(helper, feet);
    }

    public static void rustbucketWrecksOnLandingUnderItsDriver(GameTestHelper helper) {
        BlockPos feet = road(helper);
        double ground = helper.absolutePos(feet).getY();
        Wheel wheel = onAPlatform(helper, feet, 20, "rvCrasher");
        wheel.vehicle.setHealth(10.0F);
        ServerPlayer friend = seatedRider(helper, "rvFriend", wheel.vehicle, feet);
        float health = friend.getHealth();
        boolean falling = false;
        for (int tick = 0; tick < 150 && wheel.vehicle.getY() > ground + 1.0E-6; tick++) {
            falling |= wheel.vehicle.getY() < ground + 20;
            wheel.tick(falling ? 0 : 1, 0);
            ride(wheel.vehicle, 0, wheel.driver, friend);
        }
        assertHeight(helper, wheel.vehicle, ground, "off the platform");
        helper.assertTrue(wheel.vehicle.isWreck(), "it isn't a wreck");
        helper.assertTrue(
                wheel.vehicle.driver() == null && wheel.vehicle.getControllingPassenger() == null,
                "somebody is still driving the wreck");
        assertAboard(helper, wheel.vehicle, wheel.driver, friend);
        helper.assertTrue(wheel.driver.getHealth() == health && friend.getHealth() == health,
                "the riders were hurt");
        tick(wheel.vehicle, 40);
        Vec3 wrecked = wheel.vehicle.position();
        claim(wheel.vehicle, wheel.driver, wrecked.add(0, 0, 0.5), 3);
        helper.assertTrue(wheel.vehicle.position().equals(wrecked) && wheel.vehicle.getYRot() == 0,
                "its driver still moved the wreck");
        done(helper, feet);
    }

    public static void rustbucketTakesBackARefusedLanding(GameTestHelper helper) {
        BlockPos feet = road(helper);
        List<Packet<?>> sent = new ArrayList<>();
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -6));
        GameTestChecks.atEnd(helper, vehicle::discard);
        Wheel wheel = driverOf(helper, vehicle, "rvLander", feet, sent);
        // boats ahead of the nose, below and up here: the server's own move stops at the first and
        // can't go over the second, so vanilla takes the claim back once it has been accepted
        List<Entity> boats = new ArrayList<>();
        for (double up : new double[] {0, 11}) {
            var boat = GameTestChecks.spawn(helper, EntityType.BOAT, feet.offset(0, 0, -1));
            GameTestChecks.atEnd(helper, boat::discard);
            boat.setPos(vehicle.getX(), vehicle.getY() + up, vehicle.getZ() + 4.8);
            boats.add(boat);
        }
        vehicle.setPos(vehicle.getX(), vehicle.getY() + 9.5, vehicle.getZ());
        vehicle.setOnGround(false);
        // the landing would wreck it
        vehicle.setHealth(5.0F);
        Vec3 high = vehicle.position();
        claim(vehicle, wheel.driver, high.add(0, -9.5, 1), 0);
        assertPutBack(helper, vehicle, sent, high, "a landing through a boat");
        assertHealth(helper, vehicle, 5.0F);
        helper.assertTrue(!vehicle.isWreck(), "a landing that was taken back wrecked it");

        boats.forEach(Entity::discard);
        vehicle.setHealth(RustbucketEntity.MAX_HEALTH);
        wheel.clock.pass(500);
        sent.clear();
        claim(vehicle, wheel.driver, high.add(0, -9.5, 0), 0);
        assertNotCorrected(helper, sent);
        assertHealth(helper, vehicle, RustbucketEntity.MAX_HEALTH - 5.625F);
        done(helper, feet);
    }

    public static void rustbucketLetsItsDriverOutAfloat(GameTestHelper helper) {
        BlockPos feet = road(helper);
        pool(helper, feet, -12, 15, 5, Blocks.WATER);
        double ground = helper.absolutePos(feet).getY();
        double afloat = afloat(helper, feet, 5);
        double surface = afloat + 0.8;
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -6));
        vehicle.setPos(vehicle.getX(), afloat, vehicle.getZ());
        List<Packet<?>> sent = new ArrayList<>();
        Wheel wheel = driverOf(helper, vehicle, "rvSwimmer", feet, sent);
        for (int tick = 0; tick < 20; tick++) {
            wheel.tick(1, 0);
        }
        double let = vehicle.getZ();
        wheel.driver.stopRiding();
        helper.assertTrue(Math.abs(wheel.driver.getY() - surface) < 0.01,
                "over deep water he got out " + (surface - wheel.driver.getY()) + " down");
        tick(vehicle, 60);
        assertHeight(helper, vehicle, afloat, "let go afloat");
        helper.assertTrue(vehicle.velocity().lengthSqr() == 0.0 && vehicle.getZ() - let < 1.0,
                "it drifted " + (vehicle.getZ() - let) + " and does " + vehicle.velocity());

        // a shore on the far side beats the water on his own
        platform(helper, feet.offset(-7, 0, -12), feet.offset(-2, 4, 15));
        wheel.driver.startRiding(vehicle, true);
        vehicle.tick();
        wheel.driver.stopRiding();
        helper.assertTrue(
                Math.abs(wheel.driver.getY() - ground - 5) < 0.01
                        && wheel.driver.getX() < vehicle.getX() - 1.4,
                "he didn't get out on the shore: " + wheel.driver.position());
        done(helper, feet);
    }

    public static void rustbucketSurfacesThroughABurstOfPackets(GameTestHelper helper) {
        BlockPos feet = road(helper);
        pool(helper, feet, -12, 8, 5, Blocks.WATER);
        double ground = helper.absolutePos(feet).getY();
        List<Packet<?>> sent = new ArrayList<>();
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -4));
        Wheel wheel = driverOf(helper, vehicle, "rvBubbles", feet, sent);
        // within a step of the floor, which is footing and draws on nothing
        for (int packet = 0; packet < 10; packet++) {
            claim(vehicle, wheel.driver, vehicle.position().add(0, 0.1, 0), 0);
        }
        // the server stalls, and then has eleven ticks of floating up all at once
        wheel.clock.pass(550);
        for (int packet = 0; packet < 11; packet++) {
            claim(vehicle, wheel.driver, vehicle.position().add(0, 0.1, 0), 0);
        }
        // and a client that runs a little fast after it
        for (int packet = 0; packet < 15; packet++) {
            wheel.clock.pass(45);
            claim(vehicle, wheel.driver, vehicle.position().add(0, 0.1, 0), 0);
        }
        assertNotCorrected(helper, sent);
        assertHeight(helper, vehicle, ground + 3.6, "surfacing");
        done(helper, feet);
    }

    public static void rustbucketClimbsNoCliffFromBelow(GameTestHelper helper) {
        BlockPos feet = road(helper);
        pool(helper, feet, -12, 8, 5, Blocks.WATER);
        platform(helper, feet.offset(-7, 0, 2), feet.offset(7, 2, 8));
        double ground = helper.absolutePos(feet).getY();
        double face = helper.absolutePos(feet).getZ() + 2;
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -4));
        vehicle.setPos(vehicle.getX(), ground,
                face - RustbucketBoxes.SPACING - RustbucketBoxes.WIDTH / 2 - 0.01);
        for (int tick = 0; tick < 5; tick++) {
            vehicle.drive(1, 0, false);
        }
        double nose = RustbucketBoxes.box(vehicle.position(), 0, RustbucketBoxes.FRONT).maxZ;
        helper.assertTrue(vehicle.getY() < ground + 1 && nose <= face + 1.0E-6,
                "it climbed a cliff under water: " + vehicle.position());
        driveUntil(helper, vehicle, 1, () -> vehicle.getZ() > face - 1);
        done(helper, feet);
    }

    public static void rustbucketRestsAfloat(GameTestHelper helper) {
        BlockPos feet = road(helper);
        pool(helper, feet, -12, 8, 3, Blocks.WATER);
        RustbucketEntity vehicle = park(helper, feet);
        tick(vehicle, 60);
        assertHeight(helper, vehicle, afloat(helper, feet, 3), "parked");
        vehicle.tickCount = 1;
        double y = vehicle.getY();
        fill(helper, feet.offset(-7, 0, -12), feet.offset(7, 2, 8), Blocks.AIR);
        vehicle.tick();
        helper.assertTrue(vehicle.getY() == y, "it doesn't rest afloat: " + (vehicle.getY() - y));
        vehicle.tickCount = 10;
        vehicle.tick();
        helper.assertTrue(vehicle.getY() < y, "it didn't wake when the water went");
        done(helper, feet);
    }

    public static void rustbucketCrawlsForItsServerToo(GameTestHelper helper) {
        BlockPos feet = road(helper);
        pool(helper, feet, -12, 15, 2, Blocks.WATER);
        List<Packet<?>> sent = new ArrayList<>();
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        vehicle.setPos(vehicle.getX(), afloat(helper, feet, 2), vehicle.getZ());
        Wheel wheel = driverOf(helper, vehicle, "rvSpeedboat", feet, sent);
        double from = vehicle.getZ();
        for (int packet = 0; packet < 30; packet++) {
            wheel.clock.pass(50);
            claim(vehicle, wheel.driver, vehicle.position().add(0, 0, 0.5), 0);
        }
        // ten ticks banked and thirty since, at the crawl and the room it has on land
        double most = 40 * RustbucketDrive.CRAWL / RustbucketDrive.THRUST;
        helper.assertTrue(vehicle.getZ() - from <= most + 1.0E-3,
                "packets took it " + (vehicle.getZ() - from) + " through water");
        vehicle.discard();
        // out of the way of the next one
        standAt(helper, wheel.driver, feet.offset(9, 0, 0));

        // an honest one drives off a bank flat out and loses his speed as his own game has it
        platform(helper, feet.offset(-7, 0, -12), feet.offset(7, 1, -9));
        double ground = helper.absolutePos(feet).getY();
        sent.clear();
        RustbucketEntity diving = park(helper, feet.offset(0, 2, -8));
        Wheel honest = driverOf(helper, diving, "rvDiver", feet, sent);
        keys(honest.driver, 1, true);
        double entered = 0.0;
        for (int tick = 0; tick < 80; tick++) {
            honest.tick(1, 0);
            if (entered == 0.0 && diving.getY() < ground + 1.3) {
                entered = diving.velocity().z;
            }
        }
        helper.assertTrue(entered > 0.3, "it only met the water at " + entered);
        assertNotCorrected(helper, sent);
        assertSpeed(helper, diving.velocity(), RustbucketDrive.CRAWL, "in the water after");
        done(helper, feet);
    }

    /** A time the allowances read, so that a test says how long each thing took. */
    private static final class Clock implements LongSupplier {
        private long now = Util.getNanos();

        @Override
        public long getAsLong() {
            return this.now;
        }

        private void pass(long millis) {
            this.now += millis * 1_000_000;
        }
    }

    /** A driver at the wheel, and what his own client has: a vehicle the server never sees. */
    private static final class Wheel {
        private final RustbucketEntity vehicle;
        private final ServerPlayer driver;
        private final List<Packet<?>> sent;
        private final Clock clock = new Clock();
        private RustbucketEntity client;
        private int heard;

        private Wheel(RustbucketEntity vehicle, ServerPlayer driver, List<Packet<?>> sent) {
            this.vehicle = vehicle;
            this.driver = driver;
            this.sent = sent;
            vehicle.setClock(this.clock);
            resetClient();
        }

        private void resetClient() {
            this.client = copyOf(this.vehicle);
        }

        /**
         * A server tick and then what the driver's client does: drive, send where it got to, and do
         * as it is told if that is refused.
         *
         * @return where the client put it
         */
        private Vec3 tick(float throttle, float steer) {
            this.driver.connection.tick();
            this.clock.pass(50);
            this.vehicle.tick();
            this.client.setEnergy(this.vehicle.energy());
            this.client.drive(throttle, steer, this.driver.isSprinting());
            Vec3 to = this.client.position();
            this.heard = this.sent.size();
            this.driver.connection.handleMoveVehicle(new ServerboundMoveVehiclePacket(this.client));
            for (Packet<?> packet : this.sent.subList(this.heard, this.sent.size())) {
                if (packet instanceof ClientboundMoveVehiclePacket back) {
                    this.client.absMoveTo(back.getX(), back.getY(), back.getZ(), back.getYRot(),
                            back.getXRot());
                }
            }
            return to;
        }
    }

    /** A walled pool on the floor, so deep, taken away again afterwards. */
    private static void pool(GameTestHelper helper, BlockPos feet, int from, int to, int depth,
            net.minecraft.world.level.block.Block liquid) {
        for (int x : new int[] {-8, 8}) {
            platform(helper, feet.offset(x, 0, from - 1), feet.offset(x, depth - 1, to + 1));
        }
        for (int z : new int[] {from - 1, to + 1}) {
            platform(helper, feet.offset(-7, 0, z), feet.offset(7, depth - 1, z));
        }
        fill(helper, feet.offset(-7, 0, from), feet.offset(7, depth - 1, to), liquid);
        GameTestChecks.atEnd(helper, () -> fill(helper, feet.offset(-7, 0, from),
                feet.offset(7, depth - 1, to), Blocks.AIR));
    }

    /** Blocks that a neighbour update would take away again, which this doesn't send. */
    private static void put(GameTestHelper helper, BlockPos from, BlockPos to,
            net.minecraft.world.level.block.Block block) {
        put(helper, from, to, block.defaultBlockState());
    }

    private static void put(GameTestHelper helper, BlockPos from, BlockPos to, BlockState state) {
        List<BlockPos> blocks = BlockPos.betweenClosedStream(from, to)
            .map(pos -> helper.absolutePos(pos.immutable()))
            .toList();
        blocks.forEach(pos -> helper.getLevel().setBlock(pos, state, 18));
        GameTestChecks.atEnd(helper, () -> blocks
            .forEach(pos -> helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 18)));
    }

    /** How high it floats in a pool so deep, whose top block stands 8/9 high. */
    private static double afloat(GameTestHelper helper, BlockPos feet, int depth) {
        return helper.absolutePos(feet).getY() + depth - 1 + 8.0 / 9 - 0.8;
    }

    private static void tick(RustbucketEntity vehicle, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            vehicle.tick();
        }
    }

    private static void land(GameTestHelper helper, RustbucketEntity vehicle, double ground) {
        for (int tick = 0; tick < 300
                && !(vehicle.getY() == ground && vehicle.onGround()); tick++) {
            vehicle.tick();
        }
        assertHeight(helper, vehicle, ground, "after a fall");
    }

    /**
     * So many ticks of the vehicle, each followed by its riders' own, as a server ticks them; with
     * none, just the riders'.
     */
    private static void ride(RustbucketEntity vehicle, int ticks, ServerPlayer... riders) {
        for (int tick = 0; tick < Math.max(ticks, 1); tick++) {
            if (ticks > 0) {
                vehicle.tick();
            }
            for (ServerPlayer rider : riders) {
                if (rider.getVehicle() == vehicle && rider.isAlive()) {
                    rider.setOldPosAndRot();
                    rider.rideTick();
                    rider.connection.tick();
                }
            }
        }
    }

    private static void assertHeight(GameTestHelper helper, RustbucketEntity vehicle, double y,
            String when) {
        helper.assertTrue(Math.abs(vehicle.getY() - y) < 2.0E-3,
                when + " it is " + (vehicle.getY() - y) + " off its height");
    }

    private static void assertNoPads(GameTestHelper helper, RustbucketEntity vehicle) {
        for (AABB box : vehicle.boxes()) {
            helper.assertTrue(
                    helper.getLevel()
                        .getBlockStates(box.deflate(1.0E-3))
                        .noneMatch(state -> state.is(Blocks.LILY_PAD)),
                    "a lily pad is still in " + box);
        }
    }

    private static void assertUnburnt(GameTestHelper helper, ServerPlayer rider, float health,
            String when) {
        helper.assertTrue(rider.getHealth() == health && rider.getRemainingFireTicks() <= 0,
                rider.getScoreboardName() + " burnt " + when + ": " + rider.getHealth()
                        + " health, fire " + rider.getRemainingFireTicks());
    }

    private static void assertAboard(GameTestHelper helper, RustbucketEntity vehicle,
            ServerPlayer... riders) {
        for (ServerPlayer rider : riders) {
            helper.assertTrue(rider.getVehicle() == vehicle && rider.level() == vehicle.level(),
                    rider.getScoreboardName() + " was taken out at " + vehicle.position());
        }
    }

    private static RustbucketEntity copyOf(RustbucketEntity vehicle) {
        RustbucketEntity copy =
                new RustbucketEntity(EntityTypesInit.RUSTBUCKET.get(), vehicle.level()) {
                    @Override
                    public boolean canCollideWith(Entity other) {
                        return other != vehicle
                                && !(other instanceof RustbucketPartEntity part
                                        && part.vehicle() == vehicle)
                                && super.canCollideWith(other);
                    }
                };
        copy.moveTo(vehicle.getX(), vehicle.getY(), vehicle.getZ(), vehicle.getYRot(), 0.0F);
        copy.setOnGround(vehicle.onGround());
        return copy;
    }

    /** The yaw an entity packet carries for a number of its steps. */
    private static float carried(int steps) {
        return (byte) steps * 360 / 256.0F;
    }

    /** One tick of a client that doesn't drive, sent a little further on and a yaw. */
    private static void hear(RustbucketEntity client, double further, float yRot) {
        client.lerpTo(client.getX(), client.getY(), client.getZ() + further, yRot, 0, 3, false);
        client.follow();
    }

    private static void drain(RustbucketEntity client) {
        for (int tick = 0; tick < 3; tick++) {
            client.follow();
        }
    }

    /** Twenty claims, each a block above where it is. */
    private static void climb(Wheel wheel) {
        for (int packet = 0; packet < 20; packet++) {
            wheel.clock.pass(50);
            claim(wheel.vehicle, wheel.driver, wheel.vehicle.position().add(0, 1, 0), 0);
        }
    }

    private static boolean kicked(List<Packet<?>> sent) {
        return sent.stream().anyMatch(packet -> packet instanceof ClientboundDisconnectPacket);
    }

    /** Blocks above the arena, taken away again afterwards. */
    private static void platform(GameTestHelper helper, BlockPos from, BlockPos to) {
        fill(helper, from, to, Blocks.STONE);
        GameTestChecks.atEnd(helper, () -> fill(helper, from, to, Blocks.AIR));
    }

    /** A driver on a platform so far up, facing its edge. */
    private static Wheel onAPlatform(GameTestHelper helper, BlockPos feet, int height,
            String name) {
        platform(helper, feet.offset(-3, height - 1, -13), feet.offset(3, height - 1, -5));
        RustbucketEntity vehicle = park(helper, feet.offset(0, height, -9));
        GameTestChecks.atEnd(helper, vehicle::discard);
        return driverOf(helper, vehicle, name, feet, new ArrayList<>());
    }

    /** A wider and longer floor than {@link #arena}, to drive about on. */
    private static BlockPos road(GameTestHelper helper) {
        BlockPos feet = SecondPowerTestChecks.arena(helper, 10, 13, 16, 6);
        GameTestChecks.atEnd(helper, () -> clear(helper, feet));
        return feet;
    }

    private static Vec3 drive(Vec3 velocity, float throttle, boolean thrust, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            velocity = RustbucketDrive.step(velocity, 0, throttle, 0, thrust, false).velocity();
        }
        return velocity;
    }

    private static void assertSpeed(GameTestHelper helper, Vec3 velocity, double speed,
            String when) {
        helper.assertTrue(Math.abs(velocity.z - speed) < 1.0E-6 && Math.abs(velocity.x) < 1.0E-6,
                when + " it does " + velocity.z + ", want " + speed);
    }

    private static void driveUntil(GameTestHelper helper, RustbucketEntity vehicle, float throttle,
            BooleanSupplier there) {
        for (int tick = 0; tick < 200 && !there.getAsBoolean(); tick++) {
            vehicle.drive(throttle, 0, false);
        }
        helper.assertTrue(there.getAsBoolean(), "it got no further than " + vehicle.position());
    }

    private static void assertStops(GameTestHelper helper, RustbucketEntity vehicle, int box,
            double wall) {
        double face = RustbucketBoxes.box(vehicle.position(), vehicle.getYRot(), box).maxZ;
        helper.assertTrue(Math.abs(face - wall) < 1.0E-6, "it stopped " + (wall - face) + " short");
    }

    private static void assertClearOfBlocks(GameTestHelper helper, RustbucketEntity vehicle) {
        helper.assertTrue(vehicle.boxes()
            .stream()
            .noneMatch(box -> helper.getLevel()
                .getBlockCollisions(vehicle, box.deflate(1.0E-5))
                .iterator()
                .hasNext()), "a box is in a wall at yaw " + vehicle.getYRot());
    }

    /** The owner, at the wheel, after a tick of the vehicle. */
    private static Wheel driverOf(GameTestHelper helper, RustbucketEntity vehicle, String name,
            BlockPos pos, List<Packet<?>> sent) {
        ServerPlayer driver = rider(helper, name, pos.offset(4, 0, 0), sent);
        vehicle.setOwner(driver.getUUID());
        board(helper, driver, vehicle);
        vehicle.tick();
        helper.assertTrue(vehicle.driver() == driver, "he isn't at the wheel");
        return new Wheel(vehicle, driver, sent);
    }

    /** A move packet that says whatever it likes. */
    static void claim(RustbucketEntity vehicle, ServerPlayer sender, Vec3 to, float yRot) {
        sender.connection.tick();
        Vec3 from = vehicle.position();
        float facing = vehicle.getYRot();
        vehicle.setPos(to);
        vehicle.setYRot(yRot);
        var packet = new ServerboundMoveVehiclePacket(vehicle);
        vehicle.setPos(from);
        vehicle.setYRot(facing);
        sender.connection.handleMoveVehicle(packet);
    }

    private static void getUpToSpeed(GameTestHelper helper, Wheel wheel) {
        for (int tick = 0; tick < 28; tick++) {
            wheel.tick(1, 0);
        }
        helper.assertTrue(wheel.vehicle.velocity().z > 0.45,
                "not up to speed: " + wheel.vehicle.velocity());
    }

    /** With nobody driving it rolls on a little and stops, without a jump. */
    private static void assertBrakes(GameTestHelper helper, RustbucketEntity vehicle) {
        Vec3 from = vehicle.position();
        for (int tick = 0; tick < 30; tick++) {
            double z = vehicle.getZ();
            vehicle.tick();
            helper.assertTrue(vehicle.getZ() >= z && vehicle.getZ() - z <= RustbucketDrive.CRUISE
                    && vehicle.getY() == from.y, "it jumped to " + vehicle.position());
        }
        double rolled = vehicle.getZ() - from.z;
        helper.assertTrue(rolled > 0.2 && rolled < 1.0 && vehicle.velocity().lengthSqr() == 0.0,
                "it rolled " + rolled + " and does " + vehicle.velocity());
    }

    /** Only the owner can share it, and only from outside. */
    private static void useBadgeOutside(GameTestHelper helper, RustbucketEntity vehicle,
            ServerPlayer owner) {
        owner.stopRiding();
        useBadge(owner, vehicle);
        helper.assertTrue(vehicle.isShared(), "it isn't shared");
        owner.startRiding(vehicle, true);
        vehicle.tick();
    }

    static void keys(ServerPlayer driver, float forward, boolean sprint) {
        driver.connection
            .handlePlayerInput(new ServerboundPlayerInputPacket(0, forward, false, false));
        driver.connection.handlePlayerCommand(new ServerboundPlayerCommandPacket(driver,
                sprint ? ServerboundPlayerCommandPacket.Action.START_SPRINTING
                        : ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
    }

    private static boolean corrected(List<Packet<?>> sent) {
        return sent.stream().anyMatch(packet -> packet instanceof ClientboundMoveVehiclePacket);
    }

    private static void assertNotCorrected(GameTestHelper helper, List<Packet<?>> sent) {
        helper.assertTrue(!corrected(sent), "the server put the client back");
    }

    private static void assertPutBack(GameTestHelper helper, RustbucketEntity vehicle,
            List<Packet<?>> sent, Vec3 where, String claimed) {
        helper.assertTrue(vehicle.position().equals(where),
                claimed + " moved it by " + vehicle.position().subtract(where));
        helper.assertTrue(corrected(sent), "the client wasn't corrected after " + claimed);
    }

    private static ServerPlayer operator(GameTestHelper helper, RustbucketEntity vehicle,
            BlockPos feet) {
        ServerPlayer operator =
                rider(helper, "rvOperator", feet.offset(3, 0, 0), new ArrayList<>());
        var ops = helper.getLevel().getServer().getPlayerList().getOps();
        ops.add(new ServerOpListEntry(operator.getGameProfile(), 2, false));
        GameTestChecks.atEnd(helper, () -> ops.remove(operator.getGameProfile()));
        board(helper, operator, vehicle);
        return operator;
    }

    /** Walls close round the vehicle and a ceiling four blocks up, or takes them away. */
    private static void garage(GameTestHelper helper, BlockPos feet,
            net.minecraft.world.level.block.Block block) {
        for (int side : new int[] {-2, 2}) {
            fill(helper, feet.offset(side, 0, -4), feet.offset(side, 3, 4), block);
        }
        for (int end : new int[] {-4, 4}) {
            fill(helper, feet.offset(-1, 0, end), feet.offset(1, 3, end), block);
        }
        fill(helper, feet.offset(-2, 4, -4), feet.offset(2, 4, 4), block);
    }

    private static void assertOnItsFloor(GameTestHelper helper, RustbucketEntity vehicle,
            ServerPlayer player) {
        Vec3 at = player.position().subtract(vehicle.position());
        AABB body = player.getBoundingBox();
        helper.assertTrue(
                Math.abs(at.y) < 0.01 && vehicle.boxes().stream().anyMatch(body::intersects),
                "not on the vehicle's floor: " + at);
        helper.assertTrue(!helper.getLevel().getBlockCollisions(player, body).iterator().hasNext(),
                "he is inside a block at " + at);
    }

    /** Through the side of the box he stands in, as his own client would move him. */
    private static void assertWalksOut(GameTestHelper helper, ServerPlayer player) {
        double x = player.getX();
        player.move(MoverType.SELF, new Vec3(-3.0, 0.0, 0.0));
        helper.assertTrue(Math.abs(x - 3.0 - player.getX()) < 1.0E-6,
                "the vehicle held him after " + (x - player.getX()));
    }

    static ServerPlayer rider(GameTestHelper helper, String name, BlockPos pos,
            List<Packet<?>> sent) {
        ServerPlayer player = player(helper, name, pos, sent);
        player.setGameMode(GameType.SURVIVAL);
        GameTestChecks.skipSpawnProtection(player);
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    private static ServerPlayer seatedRider(GameTestHelper helper, String name,
            RustbucketEntity vehicle, BlockPos feet) {
        ServerPlayer player = rider(helper, name, feet.offset(3, 0, 0), new ArrayList<>());
        board(helper, player, vehicle);
        return player;
    }

    private static ServerPlayer seatedOwner(GameTestHelper helper, RustbucketEntity vehicle,
            BlockPos feet) {
        ServerPlayer owner = rider(helper, "rvOwner", feet.offset(3, 0, 0), new ArrayList<>());
        vehicle.setOwner(owner.getUUID());
        board(helper, owner, vehicle);
        return owner;
    }

    static void board(GameTestHelper helper, ServerPlayer player, RustbucketEntity vehicle) {
        player.interactOn(vehicle, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getVehicle() == vehicle, "he couldn't get in");
    }

    /** The watch, with every alien unlocked and the usual time limit. */
    static void wear(ServerPlayer player) {
        var state = OmnitrixSavedData.get(player.serverLevel()).getOrCreate(player);
        state.equip();
        Aliens.DATA.all().keySet().forEach(state::unlock);
    }

    /** Where he ends up after getting out, from the vehicle; he gets back in first if need be. */
    private static Vec3 getOut(GameTestHelper helper, RustbucketEntity vehicle,
            ServerPlayer player) {
        if (player.getVehicle() == null) {
            // forced, or he would have to wait a few seconds after getting out
            player.startRiding(vehicle, true);
        }
        helper.assertTrue(player.getVehicle() == vehicle, "he couldn't get back in");
        player.stopRiding();
        assertOutside(helper, vehicle, player);
        return player.position().subtract(vehicle.position());
    }

    private static void assertOutside(GameTestHelper helper, RustbucketEntity vehicle,
            ServerPlayer player) {
        AABB body = player.getBoundingBox();
        helper.assertTrue(vehicle.boxes().stream().noneMatch(body::intersects),
                "he is inside the vehicle at " + player.position().subtract(vehicle.position()));
        helper.assertTrue(!helper.getLevel().getBlockCollisions(player, body).iterator().hasNext(),
                "he is inside a block at " + player.position().subtract(vehicle.position()));
    }

    private static void assertEyes(GameTestHelper helper, RustbucketEntity vehicle,
            ServerPlayer player, String who) {
        double eyes = player.getEyeY() - vehicle.getY();
        helper.assertTrue(Math.abs(eyes - RustbucketSeats.EYE_HEIGHT) < 1.0E-4,
                who + " has eyes at " + eyes);
    }

    private static void assertShielded(GameTestHelper helper, RustbucketEntity vehicle,
            ServerPlayer player, DamageSource source, float amount) {
        float health = vehicle.health();
        float own = player.getHealth();
        player.invulnerableTime = 0;
        helper.assertFalse(player.hurt(source, amount), source.getMsgId() + " landed");
        helper.assertTrue(player.getHealth() == own, source.getMsgId() + " hurt him");
        assertHealth(helper, vehicle, health - amount);
    }

    private static void assertHurts(GameTestHelper helper, RustbucketEntity vehicle,
            ServerPlayer player, DamageSource source, float amount) {
        float health = vehicle.health();
        player.invulnerableTime = 0;
        player.setHealth(player.getMaxHealth());
        helper.assertTrue(player.hurt(source, amount) && player.getHealth() < player.getMaxHealth(),
                source.getMsgId() + " didn't hurt him");
        assertHealth(helper, vehicle, health);
        player.setHealth(player.getMaxHealth());
    }

    static boolean told(List<Packet<?>> sent, String key) {
        return sent.stream()
            .anyMatch(packet -> packet instanceof ClientboundSystemChatPacket chat
                    && chat.content().getContents() instanceof TranslatableContents text
                    && text.getKey().equals(key));
    }

    private static void command(GameTestHelper helper, String command) {
        MinecraftServer server = helper.getLevel().getServer();
        server.getCommands()
            .performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
                    command);
    }

    private static void ride(GameTestHelper helper, Entity rider, Entity vehicle) {
        command(helper, "ride " + rider.getStringUUID() + " mount " + vehicle.getStringUUID());
    }

    /** What the client sends for the inventory key in a vehicle with storage. */
    private static void pressInventory(ServerPlayer player) {
        player.connection.handlePlayerCommand(new ServerboundPlayerCommandPacket(player,
                ServerboundPlayerCommandPacket.Action.OPEN_INVENTORY));
    }

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to,
            net.minecraft.world.level.block.Block block) {
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
    }

    private static int diamonds(ServerPlayer player) {
        return player.getInventory().countItem(Items.DIAMOND);
    }

    private static void assertClosed(GameTestHelper helper, ServerPlayer player, String after) {
        helper.assertTrue(player.containerMenu == player.inventoryMenu,
                "a menu stayed open after " + after);
    }

    private static Arrow shootAlong(GameTestHelper helper, RustbucketEntity vehicle) {
        Vec3 from = vehicle.position().add(0.0, 1.5, -6.0);
        Arrow arrow = new Arrow(helper.getLevel(), from.x, from.y, from.z);
        arrow.setPierceLevel((byte) 4);
        arrow.shoot(0.0, 0.0, 1.0, 3.0F, 0.0F);
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    private static void assertPierced(GameTestHelper helper, RustbucketEntity vehicle,
            Arrow arrow) {
        helper.assertTrue(
                arrow.getZ() > vehicle.getZ() + RustbucketBoxes.SPACING + RustbucketBoxes.WIDTH / 2,
                "the bolt didn't go through: " + (arrow.getZ() - vehicle.getZ()));
    }

    private static void assertStayed(GameTestHelper helper, BlockPos feet, RustbucketEntity vehicle,
            Vec3 parked) {
        helper.assertTrue(vehicle.position().distanceTo(parked) < 0.01,
                "it moved by " + vehicle.position().subtract(parked));
        done(helper, feet);
    }

    private static BlockPos arena(GameTestHelper helper) {
        BlockPos feet = SecondPowerTestChecks.arena(helper, 6, 8, 8, 6);
        GameTestChecks.atEnd(helper, () -> clear(helper, feet));
        return feet;
    }

    /** Sets the whole width of the floor, from one z offset to another. */
    private static void floor(GameTestHelper helper, BlockPos feet, int from, int to,
            net.minecraft.world.level.block.Block block) {
        for (int x = -6; x <= 6; x++) {
            for (int z = from; z <= to; z++) {
                helper.setBlock(feet.offset(x, -1, z), block);
            }
        }
    }

    static RustbucketEntity park(GameTestHelper helper, BlockPos pos) {
        return GameTestChecks.spawn(helper, EntityTypesInit.RUSTBUCKET.get(), pos);
    }

    private static RustbucketEntity load(GameTestHelper helper, CompoundTag tag) {
        RustbucketEntity vehicle = EntityTypesInit.RUSTBUCKET.get().create(helper.getLevel());
        vehicle.load(tag);
        return vehicle;
    }

    /** A survival player, not added to the level. */
    private static ServerPlayer player(GameTestHelper helper, String name, BlockPos pos) {
        return player(helper, name, pos, new ArrayList<>());
    }

    private static ServerPlayer player(GameTestHelper helper, String name, BlockPos pos,
            List<Packet<?>> sent) {
        ServerPlayer player = GameTestChecks.tickablePlayer(helper, name, sent);
        player.getAbilities().instabuild = false;
        standAt(helper, player, pos);
        return player;
    }

    private static ServerPlayer owner(GameTestHelper helper, RustbucketEntity vehicle,
            BlockPos feet) {
        ServerPlayer owner = player(helper, "rvOwner", feet.offset(3, 0, 0));
        vehicle.setOwner(owner.getUUID());
        return owner;
    }

    private static void standAt(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        Vec3 spot = Vec3.atBottomCenterOf(helper.absolutePos(pos));
        player.moveTo(spot.x, spot.y, spot.z, 0.0F, 0.0F);
    }

    static InteractionResult place(GameTestHelper helper, ServerPlayer player, BlockPos feet) {
        BlockPos ground = helper.absolutePos(feet.below());
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(ground).add(0, 1, 0), Direction.UP,
                ground, false);
        return player.getMainHandItem()
            .useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    private static void assertRefused(GameTestHelper helper, ServerPlayer player,
            List<Packet<?>> sent, BlockPos feet, String why) {
        sent.clear();
        helper.assertTrue(place(helper, player, feet) == InteractionResult.FAIL,
                "placed with " + why);
        helper.assertTrue(vehicles(helper, feet).isEmpty(), "a vehicle appeared with " + why);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the item went with " + why);
        helper.assertTrue(told(sent, "message.bentenmod.rustbucket_no_room"),
                "no message with " + why);
    }

    private static void sneakUse(ServerPlayer player, Entity vehicle) {
        player.setShiftKeyDown(true);
        player.interactOn(vehicle, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
    }

    private static void useBadge(ServerPlayer player, Entity vehicle) {
        ItemStack held = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(ItemInit.PLUMBER_BADGE.get()));
        player.interactOn(vehicle, InteractionHand.MAIN_HAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
    }

    private static void sneakHit(ServerPlayer player, Entity target) {
        player.setShiftKeyDown(true);
        player.attack(target);
    }

    private static DamageSource damage(GameTestHelper helper) {
        // a new source each time, as each explosion or arrow has
        var sources = helper.getLevel().damageSources();
        return new DamageSource(sources.generic().typeHolder());
    }

    /** Vanilla's explosion damage for one entity. */
    private static float blastDamage(Vec3 blast, float radius, Entity entity) {
        double reach = radius * 2.0;
        double exposure = (1.0 - Math.sqrt(entity.distanceToSqr(blast)) / reach)
                * Explosion.getSeenPercent(blast, entity);
        return exposure <= 0 ? 0
                : (int) ((exposure * exposure + exposure) / 2.0 * 7.0 * reach + 1.0);
    }

    private static int count(ServerPlayer player) {
        return player.getInventory().countItem(ItemInit.RUSTBUCKET.get());
    }

    private static void assertHealth(GameTestHelper helper, RustbucketEntity vehicle,
            float health) {
        helper.assertTrue(vehicle.health() == health,
                "health is " + vehicle.health() + ", want " + health);
    }

    private static void assertParts(GameTestHelper helper, RustbucketEntity vehicle, Vec3 ahead) {
        Vec3 front = vehicle.part(RustbucketBoxes.FRONT).position().subtract(vehicle.position());
        Vec3 rear = vehicle.part(RustbucketBoxes.REAR).position().subtract(vehicle.position());
        helper.assertTrue(
                front.distanceTo(ahead) < 1.0E-4 && rear.distanceTo(ahead.scale(-1)) < 1.0E-4,
                "parts at " + front + " and " + rear + " facing " + vehicle.getYRot());
    }

    private static AABB around(GameTestHelper helper, BlockPos feet) {
        return new AABB(helper.absolutePos(feet)).inflate(20.0);
    }

    private static List<RustbucketEntity> vehicles(GameTestHelper helper, BlockPos feet) {
        return helper.getLevel().getEntitiesOfClass(RustbucketEntity.class, around(helper, feet));
    }

    private static RustbucketEntity only(GameTestHelper helper, BlockPos feet) {
        List<RustbucketEntity> found = vehicles(helper, feet);
        helper.assertTrue(found.size() == 1, "want one vehicle, found " + found.size());
        return found.get(0);
    }

    private static List<RustbucketPartEntity> parts(GameTestHelper helper, BlockPos feet) {
        return helper.getLevel()
            .getEntitiesOfClass(RustbucketPartEntity.class, around(helper, feet),
                    part -> part.vehicle() != null);
    }

    private static void assertPartCount(GameTestHelper helper, BlockPos feet, int want) {
        int all = helper.getLevel()
            .getEntitiesOfClass(RustbucketPartEntity.class, around(helper, feet))
            .size();
        helper.assertTrue(all == want, "want " + want + " parts, found " + all);
    }

    private static List<ItemEntity> items(GameTestHelper helper, BlockPos feet, Item item) {
        return helper.getLevel()
            .getEntitiesOfClass(ItemEntity.class, around(helper, feet),
                    entity -> entity.getItem().is(item));
    }

    private static void done(GameTestHelper helper, BlockPos feet) {
        clear(helper, feet);
        GameTestChecks.finish(helper);
    }

    private static void clear(GameTestHelper helper, BlockPos feet) {
        vehicles(helper, feet).forEach(vehicle -> {
            vehicle.storage().clearContent();
            vehicle.discard();
        });
        helper.getLevel()
            .getEntities((Entity) null, around(helper, feet),
                    entity -> entity instanceof ItemEntity || entity instanceof Projectile)
            .forEach(Entity::discard);
    }

    public static void rustbucketAssetsMatchCode(GameTestHelper helper) {
        Map<String, JsonObject> bones = new HashMap<>();
        for (JsonElement bone : asset(helper, "geo/entity/rustbucket.geo.json")
            .getAsJsonArray("minecraft:geometry")
            .get(0)
            .getAsJsonObject()
            .getAsJsonArray("bones")) {
            bones.put(bone.getAsJsonObject().get("name").getAsString(), bone.getAsJsonObject());
        }
        List<String> named = new ArrayList<>(RustbucketStance.WHEELS);
        named.addAll(RustbucketStance.STEERED);
        named.add(RustbucketStance.STEERING_WHEEL);
        named.add(RustbucketStance.MISSILE_POD);
        for (String name : named) {
            helper.assertTrue(bones.containsKey(name), "the model has no bone " + name);
        }

        JsonObject clips = asset(helper, "animations/entity/rustbucket.animation.json")
            .getAsJsonObject("animations");
        for (RawAnimation animation : List.of(RustbucketEntity.IDLE, RustbucketEntity.THRUSTERS_OUT,
                RustbucketEntity.WRECKED, RustbucketEntity.PANELS_OPEN, RustbucketEntity.RAM_OUT)) {
            String clip = animation.getAnimationStages().get(0).animationName();
            helper.assertTrue(clips.has(clip), "there is no clip " + clip);
        }

        Set<String> wrecked = clips.getAsJsonObject("animation.rustbucket.wreck")
            .getAsJsonObject("bones")
            .keySet();
        List<String> moved = RustbucketStance.STEERED.stream().filter(wrecked::contains).toList();
        helper.assertTrue(moved.equals(List.of(RustbucketStance.WRECK_STEERED)),
                "the wreck clip moves the steered bones " + moved);

        for (int wheel = 0; wheel < RustbucketStance.WHEELS.size(); wheel++) {
            JsonArray pivot = bones.get(RustbucketStance.WHEELS.get(wheel)).getAsJsonArray("pivot");
            double axle = wheel < 2 ? RustbucketStance.FRONT_AXLE : RustbucketStance.REAR_AXLE;
            // the file has X the other way round from the model as it is drawn
            double side =
                    wheel % 2 == 0 ? RustbucketStance.HALF_TRACK : -RustbucketStance.HALF_TRACK;
            helper.assertTrue(
                    Math.abs(pivot.get(0).getAsDouble() - side * 16) < 1.0E-6
                            && Math.abs(pivot.get(1).getAsDouble()
                                    - RustbucketStance.WHEEL_RADIUS * 16) < 1.0E-6
                            && Math.abs(pivot.get(2).getAsDouble() + axle * 16) < 1.0E-6,
                    RustbucketStance.WHEELS.get(wheel) + " isn't where the code has it: " + pivot);
        }

        double side = 0;
        double along = 0;
        double top = 0;
        for (JsonObject bone : bones.values()) {
            if (!bone.has("cubes")) {
                continue;
            }
            for (JsonElement cube : bone.getAsJsonArray("cubes")) {
                JsonArray origin = cube.getAsJsonObject().getAsJsonArray("origin");
                JsonArray size = cube.getAsJsonObject().getAsJsonArray("size");
                double x = origin.get(0).getAsDouble();
                double z = origin.get(2).getAsDouble();
                side = Math.max(side,
                        Math.max(Math.abs(x), Math.abs(x + size.get(0).getAsDouble())));
                along = Math.max(along,
                        Math.max(Math.abs(z), Math.abs(z + size.get(2).getAsDouble())));
                top = Math.max(top, origin.get(1).getAsDouble() + size.get(1).getAsDouble());
            }
        }
        JsonArray muzzle = bones.get(RustbucketStance.EMITTER).getAsJsonArray("pivot");
        double slide = lastKey(clips, "panels_open", RustbucketStance.EMITTER, "position", 0);
        // the file has X the other way round, in the clips as in the model
        helper.assertTrue(
                Math.abs(muzzle.get(0).getAsDouble() - RustbucketStance.EMITTER_SIDE * 16) < 1.0E-6
                        && Math.abs(muzzle.get(1).getAsDouble()
                                - RustbucketStance.EMITTER_HEIGHT * 16) < 1.0E-6
                        && Math.abs(muzzle.get(2).getAsDouble()
                                + RustbucketStance.EMITTER_AHEAD * 16) < 1.0E-6
                        && Math.abs(slide - RustbucketStance.EMITTER_SLIDE * 16) < 1.0E-6,
                "the beam doesn't leave from the emitter: " + muzzle + " and " + slide);

        // the side thrusters slide out by 6 and the rear one by 8; the ram slides and the panels
        // swing, at most to their own length beyond their hinges
        double ram = Math.abs(lastKey(clips, "ram_out", "ram", "position", 2));
        double panels = swept(bones.get("panel_left"));
        double reach = Math.hypot(Math.max(side + 6, panels), along + Math.max(8, ram)) / 16;
        RustbucketEntity vehicle = EntityTypesInit.RUSTBUCKET.get().create(helper.getLevel());
        AABB culling = vehicle.getBoundingBoxForCulling();
        helper.assertTrue(
                culling.maxX >= reach && -culling.minX >= reach && culling.maxZ >= reach
                        && -culling.minZ >= reach && culling.maxY >= top / 16 && culling.minY <= -1,
                "the model reaches " + reach + " out and " + top / 16 + " up, past " + culling);
        helper.succeed();
    }

    /** Where a clip leaves a bone, on one axis. */
    private static double lastKey(JsonObject clips, String clip, String bone, String channel,
            int axis) {
        JsonObject keys = clips.getAsJsonObject("animation.rustbucket." + clip)
            .getAsJsonObject("bones")
            .getAsJsonObject(bone)
            .getAsJsonObject(channel);
        String last = keys.keySet()
            .stream()
            .max(java.util.Comparator.comparingDouble(Double::parseDouble))
            .orElseThrow();
        return keys.getAsJsonArray(last).get(axis).getAsDouble();
    }

    /** The furthest to the side any cube of a bone hinged along Z can get as it turns. */
    private static double swept(JsonObject bone) {
        JsonArray pivot = bone.getAsJsonArray("pivot");
        double furthest = 0;
        for (JsonElement cube : bone.getAsJsonArray("cubes")) {
            JsonArray origin = cube.getAsJsonObject().getAsJsonArray("origin");
            JsonArray size = cube.getAsJsonObject().getAsJsonArray("size");
            for (int x = 0; x <= 1; x++) {
                for (int y = 0; y <= 1; y++) {
                    furthest = Math.max(furthest,
                            Math.hypot(
                                    origin.get(0).getAsDouble() + x * size.get(0).getAsDouble()
                                            - pivot.get(0).getAsDouble(),
                                    origin.get(1).getAsDouble() + y * size.get(1).getAsDouble()
                                            - pivot.get(1).getAsDouble()));
                }
            }
        }
        return Math.abs(pivot.get(0).getAsDouble()) + furthest;
    }

    private static JsonObject asset(GameTestHelper helper, String path) {
        try (var stream =
                RustbucketTestChecks.class.getResourceAsStream("/assets/bentenmod/" + path)) {
            helper.assertTrue(stream != null, path + " is not on the classpath");
            return GsonHelper.parse(new InputStreamReader(stream, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void rustbucketStanceLeansWithTheGround(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet);
        Vec3 floor = vehicle.position();
        assertPose(helper, stance(vehicle), 0, 0, 0, "on flat ground");

        // the nose on a ledge a block high, the rear wheels still on the floor
        double wheelbase = RustbucketStance.FRONT_AXLE - RustbucketStance.REAR_AXLE;
        double pitch = Math.asin(1.0 / wheelbase);
        double height = -1 - RustbucketStance.REAR_AXLE / wheelbase;
        put(helper, feet.offset(-3, 0, 1), feet.offset(3, 0, 5), Blocks.STONE.defaultBlockState());
        vehicle.setPos(floor.add(0, 1, 0));
        assertPose(helper, stance(vehicle), height, pitch, 0, "nose on a ledge");

        // afloat there, though its rear wheels could reach down
        put(helper, feet.offset(-3, 1, -4), feet.offset(3, 1, 0), Blocks.WATER.defaultBlockState());
        assertPose(helper, stance(vehicle), 0, 0, 0, "in water");
        fill(helper, feet.offset(-3, 1, -4), feet.offset(3, 1, 0), Blocks.AIR);
        fill(helper, feet.offset(-3, 0, 1), feet.offset(3, 0, 5), Blocks.AIR);

        // +X is on its left
        put(helper, feet.offset(1, 0, -4), feet.offset(3, 0, 5), Blocks.STONE.defaultBlockState());
        assertPose(helper, stance(vehicle), -0.5, 0,
                -Math.asin(1.0 / (2 * RustbucketStance.HALF_TRACK)), "left side on a ledge");
        fill(helper, feet.offset(1, 0, -4), feet.offset(3, 0, 5), Blocks.AIR);

        vehicle.setPos(floor.add(0, 0.5, 0));
        assertPose(helper, stance(vehicle), 0, 0, 0, "in the air");

        vehicle.setPos(floor);
        GameTestChecks.atEnd(helper,
                () -> fill(helper, feet.offset(-3, -1, 2), feet.offset(3, -1, 4), Blocks.STONE));
        fill(helper, feet.offset(-3, -2, 2), feet.offset(3, -1, 4), Blocks.AIR);
        assertPose(helper, stance(vehicle), 0, 0, 0, "nose over a gap");
        // a floor a step further down is ground again
        put(helper, feet.offset(-3, -2, 2), feet.offset(3, -2, 4),
                Blocks.STONE.defaultBlockState());
        assertPose(helper, stance(vehicle), -1 - height, -pitch, 0, "nose over a step down");
        done(helper, feet);
    }

    public static void rustbucketStanceEasesAndSnaps(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet);
        Vec3 floor = vehicle.position();
        RustbucketStance stance = new RustbucketStance();
        stance.tick(vehicle);

        put(helper, feet.offset(-3, 0, -4), feet.offset(3, 0, 5), Blocks.STONE.defaultBlockState());
        vehicle.setPos(floor.add(0, 1, 0));
        stance.tick(vehicle);
        helper.assertTrue(
                Math.abs(stance.pose(0).height()) < 1.0E-6
                        && Math.abs(stance.pose(1).height() + 0.5) < 1.0E-6,
                "a climb left it " + stance.pose(0).height() + " to " + stance.pose(1).height());
        for (int tick = 0; tick < 3; tick++) {
            stance.tick(vehicle);
        }
        helper.assertTrue(Math.abs(stance.pose(1).height()) < 0.1,
                "four ticks left it at " + stance.pose(1).height());

        stance.tick(vehicle);
        vehicle.setPos(floor.add(0, 1, 10));
        stance.tick(vehicle);
        helper.assertTrue(stance.pose(0).equals(stance.pose(1)), "a teleport was eased");
        done(helper, feet);
    }

    public static void rustbucketLeaningSeatsMatchTheModel(GameTestHelper helper) {
        Vec3 at = new Vec3(10, 64, 20);
        float eye = 1.62F;
        // the model's driver's seat, in blocks, and his eyes above its base
        double side = 9.6 / 16;
        double row = 38.4 / 16;
        double up = 36.0 / 16;
        double pitch = 0.2;
        // facing +Z, its left, where the driver sits, is +X
        assertSeat(helper,
                RustbucketStance.seat(at, 0, RustbucketSeats.DRIVER, eye,
                        new RustbucketStance.Pose(-0.5, (float) pitch, 0)),
                at.add(side, up * Math.cos(pitch) + row * Math.sin(pitch) - 0.5 - eye,
                        row * Math.cos(pitch) - up * Math.sin(pitch)),
                "nose up");
        double roll = 0.3;
        assertSeat(helper,
                RustbucketStance.seat(at, 0, RustbucketSeats.DRIVER, eye,
                        new RustbucketStance.Pose(0, 0, (float) roll)),
                at.add(side * Math.cos(roll) + up * Math.sin(roll),
                        up * Math.cos(roll) - side * Math.sin(roll) - eye, row),
                "right side up");
        assertSeat(helper,
                RustbucketStance.seat(at, 90, RustbucketSeats.DRIVER, eye,
                        RustbucketStance.Pose.LEVEL),
                RustbucketSeats.position(at, 90, RustbucketSeats.DRIVER, eye), "level");
        helper.succeed();
    }

    private static void assertSeat(GameTestHelper helper, Vec3 seat, Vec3 want, String when) {
        helper.assertTrue(seat.distanceTo(want) < 1.0E-5,
                when + " the seat is at " + seat + ", want " + want);
    }

    public static void rustbucketWheelsRollAndSteer(GameTestHelper helper) {
        double round = 2 * Math.PI * RustbucketStance.WHEEL_RADIUS;
        double turn = RustbucketStance.rolled(new Vec3(0, 0, round), 0);
        helper.assertTrue(Math.abs(turn - 2 * Math.PI) < 1.0E-6, "a circumference turns " + turn);
        helper.assertTrue(RustbucketStance.rolled(new Vec3(0, 0, -round), 0) == -turn,
                "backwards doesn't turn them back");
        helper.assertTrue(Math.abs(RustbucketStance.rolled(new Vec3(round, 1, 0), 0)) < 1.0E-6,
                "sliding sideways turns them");

        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet);
        RustbucketStance stance = new RustbucketStance();
        stance.tick(vehicle);
        vehicle.setPos(vehicle.position().add(0, 0, 0.25));
        stance.tick(vehicle);
        helper.assertTrue(Math.abs(stance.wheelAngle(1) - 0.5) < 1.0E-5,
                "a quarter block turned them " + stance.wheelAngle(1));
        vehicle.setPos(vehicle.position().add(0.25, 0, 0));
        stance.tick(vehicle);
        helper.assertTrue(Math.abs(stance.wheelAngle(1) - 0.5) < 1.0E-5,
                "sideways turned them to " + stance.wheelAngle(1));
        // yaw shrinking is a turn to the left
        vehicle.setYRot(-RustbucketDrive.TURN);
        stance.tick(vehicle);
        helper.assertTrue(Math.abs(stance.steerAngle(1) - RustbucketStance.MAX_STEER / 2) < 1.0E-5,
                "the first tick of a turn steers " + stance.steerAngle(1));
        helper.assertTrue(
                RustbucketStance.steering(90) == -RustbucketStance.MAX_STEER
                        && RustbucketStance.steering(-RustbucketDrive.PIVOT) > 0,
                "the steering's limit or sign is wrong");
        done(helper, feet);
    }

    public static void rustbucketThrustingFollowsTheEnergy(GameTestHelper helper) {
        BlockPos feet = road(helper);
        RustbucketEntity vehicle = park(helper, feet.offset(0, 0, -8));
        ServerPlayer driver = driverOf(helper, vehicle, "rvFlame", feet, new ArrayList<>()).driver;
        thrust(helper, vehicle, driver);

        keys(driver, 1, false);
        vehicle.tick();
        helper.assertTrue(!vehicle.isThrusting(), "it thrusts with the sprint key let go");

        thrust(helper, vehicle, driver);
        vehicle.setEnergy(RustbucketEntity.THRUST_COST);
        vehicle.tick();
        helper.assertTrue(vehicle.isThrusting(), "the last of the energy burnt unseen");
        vehicle.tick();
        helper.assertTrue(!vehicle.isThrusting(), "it thrusts run dry");

        vehicle.setEnergy(RustbucketEntity.MAX_ENERGY);
        thrust(helper, vehicle, driver);
        driver.stopRiding();
        vehicle.tick();
        helper.assertTrue(!vehicle.isThrusting(), "it thrusts with nobody aboard");

        board(helper, driver, vehicle);
        thrust(helper, vehicle, driver);
        vehicle.setHealth(0);
        vehicle.tick();
        helper.assertTrue(!vehicle.isThrusting(), "a wreck thrusts");
        done(helper, feet);
    }

    private static void thrust(GameTestHelper helper, RustbucketEntity vehicle,
            ServerPlayer driver) {
        keys(driver, 1, true);
        vehicle.tick();
        helper.assertTrue(vehicle.isThrusting(), "it doesn't say it thrusts");
    }

    public static void rustbucketStanceMovesNothing(GameTestHelper helper) {
        BlockPos feet = road(helper);
        put(helper, feet.offset(-3, 0, 1), feet.offset(3, 0, 5), Blocks.STONE.defaultBlockState());
        RustbucketEntity vehicle = park(helper, feet.offset(0, 1, 0));
        ServerPlayer driver = driverOf(helper, vehicle, "rvSlope", feet, new ArrayList<>()).driver;
        Vec3 at = vehicle.position();
        ride(vehicle, 5, driver);
        vehicle.stance().tick(vehicle);
        helper.assertTrue(vehicle.stance().pose(1).pitch() != 0, "it doesn't lean here");
        ride(vehicle, 1, driver);

        helper.assertTrue(vehicle.position().equals(at), "it moved to " + vehicle.position());
        helper.assertTrue(vehicle.boxes().equals(RustbucketBoxes.all(at, vehicle.getYRot())),
                "its boxes moved");
        Vec3 seat = RustbucketSeats.position(at, vehicle.getYRot(), RustbucketSeats.DRIVER,
                driver.getEyeHeight());
        helper.assertTrue(driver.position().equals(seat),
                "the server has him at " + driver.position() + ", not " + seat);
        done(helper, feet);
    }

    private static RustbucketStance.Pose stance(RustbucketEntity vehicle) {
        RustbucketStance stance = new RustbucketStance();
        stance.tick(vehicle);
        return stance.pose(1);
    }

    private static void assertPose(GameTestHelper helper, RustbucketStance.Pose pose, double height,
            double pitch, double roll, String when) {
        helper.assertTrue(
                Math.abs(pose.height() - height) < 1.0E-2 && Math.abs(pose.pitch() - pitch) < 1.0E-2
                        && Math.abs(pose.roll() - roll) < 1.0E-2,
                when + " it is " + pose + ", want " + height + ", " + pitch + ", " + roll);
    }
}
