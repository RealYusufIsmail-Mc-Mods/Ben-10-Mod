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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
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
        ServerPlayer player = player(helper, "rvPlacer", feet.offset(0, 0, -7));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.RUSTBUCKET.get()));

        for (int wall : new int[] {4, -4}) {
            helper.setBlock(feet.offset(0, 0, wall), Blocks.STONE);
            assertRefused(helper, player, feet, "a wall at " + wall);
            helper.setBlock(feet.offset(0, 0, wall), Blocks.AIR);
        }
        floor(helper, feet, 1, 6, Blocks.AIR);
        assertRefused(helper, player, feet, "no ground under the nose");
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

        RustbucketEntity loaded = load(helper, vehicle.saveWithoutId(new CompoundTag()));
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
        server.setPvpAllowed(true);
        try {
            sneakUse(stranger, vehicle);
            helper.assertFalse(stranger.containerMenu instanceof ChestMenu,
                    "a stranger opened a locked vehicle");
            useBadge(stranger, vehicle);
            helper.assertFalse(vehicle.isShared(), "a stranger shared it");
            sneakHit(stranger, vehicle);
            helper.assertTrue(!vehicle.isRemoved() && count(stranger) == 0, "a stranger packed it");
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
            helper.assertTrue(owner.containerMenu.stillValid(owner), "the owner's menu is invalid");
            standAt(helper, owner, feet.offset(3, 0, 16));
            helper.assertFalse(owner.containerMenu.stillValid(owner),
                    "the menu stayed usable from far away");

            stranger.getAbilities().instabuild = true;
            stranger.closeContainer();
            sneakUse(stranger, vehicle);
            helper.assertTrue(stranger.containerMenu instanceof ChestMenu,
                    "a creative player couldn't open it");
        } finally {
            server.setPvpAllowed(pvp);
        }
        done(helper, feet);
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

    private static BlockPos arena(GameTestHelper helper) {
        return SecondPowerTestChecks.arena(helper, 6, 8, 8, 6);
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
        ServerPlayer player = GameTestChecks.tickablePlayer(helper, name, new ArrayList<>());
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

    private static void assertRefused(GameTestHelper helper, ServerPlayer player, BlockPos feet,
            String why) {
        helper.assertTrue(place(helper, player, feet) == InteractionResult.FAIL,
                "placed with " + why);
        helper.assertTrue(vehicles(helper, feet).isEmpty(), "a vehicle appeared with " + why);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the item went with " + why);
    }

    private static void sneakUse(ServerPlayer player, RustbucketEntity vehicle) {
        player.setShiftKeyDown(true);
        player.interactOn(vehicle, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
    }

    private static void useBadge(ServerPlayer player, RustbucketEntity vehicle) {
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
        vehicles(helper, feet).forEach(vehicle -> {
            vehicle.storage().clearContent();
            vehicle.discard();
        });
        helper.getLevel()
            .getEntitiesOfClass(ItemEntity.class, around(helper, feet))
            .forEach(Entity::discard);
        GameTestChecks.finish(helper);
    }
}
