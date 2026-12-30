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

import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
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
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests for the parked Rustbucket (#124). Each runs in a batch of its own, on a floor high
 * above the test grid. It is parked facing +Z unless a test turns it.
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

    private static RustbucketEntity park(GameTestHelper helper, BlockPos pos) {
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

    private static InteractionResult place(GameTestHelper helper, ServerPlayer player,
            BlockPos feet) {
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
        helper.assertTrue(
                sent.stream()
                    .anyMatch(packet -> packet instanceof ClientboundSystemChatPacket chat
                            && chat.content().getContents() instanceof TranslatableContents text
                            && text.getKey().equals("message.bentenmod.rustbucket_no_room")),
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
}
