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

import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.board;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.park;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.place;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.rider;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.told;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.aboard;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.aim;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.allowPvp;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.assertDamage;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.assertUnhurt;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.assertUntouched;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.count;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.dig;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.done;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.dummy;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.gun;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.lookAhead;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.mount;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.partsOf;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.prey;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.range;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.rest;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.spot;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.states;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.sweep;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.team;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.tentacle;

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.entity.DiagonTentacleEntity;
import io.github.realyusufismail.bentenmod.entity.PlumberEntity;
import io.github.realyusufismail.bentenmod.entity.SixSixMissileEntity;
import io.github.realyusufismail.bentenmod.entity.part.HitboxPartEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketBoxes;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketMissileEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketStance;
import io.github.realyusufismail.bentenmod.gametest.RustbucketWeaponTestChecks.Gun;
import io.github.realyusufismail.bentenmod.mission.MissionService;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixService;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Rustbucket's Missile Pod and missiles. As in the weapon tests, the vehicle faces +Z, so that
 * a spot's x is to the driver's left and its z is ahead. A missile is ticked by hand, as the level
 * would tick it, so that a whole flight happens between two things a test does.
 */
public final class RustbucketMissileTestChecks {
    private static final float MISSILE = 14.0F;
    private static final float COST = 35.0F;
    private static final int WAIT = 100;
    private static final double EYE_AHEAD = 2.4;
    private static final double EYE_LEFT = 0.6;
    private static final float FULL = RustbucketEntity.MAX_ENERGY;

    private RustbucketMissileTestChecks() {}

    public static void rustbucketMissileNeedsThePod(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        Husk target = dummy(helper, feet, spot(gun, EYE_LEFT, 12.0));
        lookAhead(gun.driver());
        gun.sent().clear();
        for (int press = 0; press < 3; press++) {
            press(helper, gun.driver());
        }
        helper.assertTrue(missiles(helper, vehicle).isEmpty(), "fired without a pod");
        helper.assertTrue(vehicle.energy() == FULL, "energy " + vehicle.energy());
        long refusals = count(gun.sent(), "message.bentenmod.rustbucket_no_pod");
        helper.assertTrue(refusals == 1, refusals + " messages for three presses");

        vehicle.setMissilePod(true);
        ServerPlayer passenger = aboard(helper, feet, vehicle, "rvPassenger");
        press(helper, passenger);
        vehicle.useWeapon(passenger, true);
        helper.assertTrue(missiles(helper, vehicle).isEmpty(), "a passenger fired");

        rest(vehicle, 30);
        vehicle.setHealth(0.0F);
        gun.sent().clear();
        press(helper, gun.driver());
        helper.assertTrue(missiles(helper, vehicle).isEmpty(), "a wreck fired");
        helper.assertTrue(told(gun.sent(), "message.bentenmod.rustbucket_wreck"), "no message");

        vehicle.setHealth(RustbucketEntity.MAX_HEALTH);
        gun.driver().stopRiding();
        passenger.stopRiding();
        vehicle.useWeapon(gun.driver(), true);
        helper.assertTrue(missiles(helper, vehicle).isEmpty() && vehicle.energy() == FULL,
                "it fired with nobody at the wheel");
        assertUnhurt(helper, target, "the target");
        done(helper, feet);
    }

    public static void rustbucketMissileIsSpecialDelivery(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        lookAhead(gun.driver());

        press(helper, gun.driver());
        AdvancementTestChecks.assertNotEarned(helper, gun.driver(), "missile_away",
                "a press with no pod");
        vehicle.useWeapon(gun.driver(), false);
        AdvancementTestChecks.assertNotEarned(helper, gun.driver(), "missile_away", "the beam");

        vehicle.setMissilePod(true);
        ServerPlayer passenger = aboard(helper, feet, vehicle, "rvPassenger");
        vehicle.useWeapon(passenger, true);
        AdvancementTestChecks.assertNotEarned(helper, passenger, "missile_away",
                "a passenger's press");

        vehicle.setEnergy(0.0F);
        press(helper, gun.driver());
        helper.assertTrue(missiles(helper, vehicle).isEmpty(), "fired with no energy");
        AdvancementTestChecks.assertNotEarned(helper, gun.driver(), "missile_away",
                "a press with no energy");

        launch(helper, gun);
        AdvancementTestChecks.assertEarned(helper, gun.driver(), "missile_away");
        AdvancementTestChecks.assertNotEarned(helper, gun.driver(), "second_power",
                "the pod's key");
        done(helper, feet);
    }

    public static void rustbucketMissilePodFits(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        RustbucketEntity vehicle = park(helper, feet);
        List<Packet<?>> sent = new ArrayList<>();
        List<Packet<?>> theirs = new ArrayList<>();
        ServerPlayer owner = rider(helper, "rvOwner", feet.offset(5, 0, 0), sent);
        ServerPlayer other = rider(helper, "rvOther", feet.offset(5, 0, 3), theirs);
        vehicle.setOwner(owner.getUUID());

        use(other, vehicle, pod());
        assertNotFitted(helper, vehicle, other, "someone else");
        helper.assertTrue(told(theirs, "message.bentenmod.rustbucket_pod_not_owner"), "no message");
        use(owner, vehicle, new ItemStack(ItemInit.PLUMBER_BADGE.get()));
        helper.assertTrue(vehicle.isShared(), "it isn't shared");
        use(other, vehicle, pod());
        assertNotFitted(helper, vehicle, other, "someone it is shared with");

        owner.setShiftKeyDown(true);
        use(owner, vehicle, pod());
        owner.setShiftKeyDown(false);
        owner.closeContainer();
        assertNotFitted(helper, vehicle, owner, "a sneaking owner");

        use(owner, vehicle, pod());
        helper.assertTrue(vehicle.hasMissilePod(), "the owner couldn't fit it");
        helper.assertTrue(owner.getMainHandItem().isEmpty(), "the pod wasn't used up");
        helper.assertTrue(owner.getVehicle() == null, "he got in instead");
        sent.clear();
        use(owner, vehicle, pod());
        helper.assertTrue(owner.getMainHandItem().getCount() == 1, "a second pod was used up");
        helper.assertTrue(told(sent, "message.bentenmod.rustbucket_has_pod"), "no message");

        // it stays with the vehicle through an item and back
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        owner.setShiftKeyDown(true);
        owner.attack(vehicle);
        owner.setShiftKeyDown(false);
        helper.assertTrue(vehicle.isRemoved(), "it wasn't packed");
        ItemStack packed = owner.getInventory().items.stream()
            .filter(stack -> stack.is(ItemInit.RUSTBUCKET.get()))
            .findFirst()
            .orElse(ItemStack.EMPTY);
        owner.getInventory().clearContent();
        owner.setItemInHand(InteractionHand.MAIN_HAND, packed);
        place(helper, owner, feet.offset(0, 0, 14));
        List<RustbucketEntity> parked = helper.getLevel()
            .getEntitiesOfClass(RustbucketEntity.class,
                    new AABB(helper.absolutePos(feet.offset(0, 0, 14))).inflate(8.0));
        helper.assertTrue(parked.size() == 1 && parked.get(0).hasMissilePod(),
                "the pod didn't come back with it");

        RustbucketEntity fresh = park(helper, feet.offset(0, 0, 30));
        fresh.setOwner(owner.getUUID());
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        owner.setItemInHand(InteractionHand.OFF_HAND, pod());
        owner.interactOn(fresh, InteractionHand.MAIN_HAND);
        helper.assertTrue(owner.getVehicle() == null, "he got in past the pod in his other hand");
        owner.interactOn(fresh, InteractionHand.OFF_HAND);
        helper.assertTrue(fresh.hasMissilePod() && owner.getOffhandItem().isEmpty(),
                "not fitted from the other hand");

        RustbucketEntity last = park(helper, feet.offset(0, 0, 38));
        last.setOwner(owner.getUUID());
        owner.getAbilities().instabuild = true;
        use(owner, last, pod());
        helper.assertTrue(last.hasMissilePod() && owner.getMainHandItem().getCount() == 1,
                "in creative it should fit and stay in hand");

        RustbucketEntity theirOwn = park(helper, feet.offset(0, 0, 22));
        theirOwn.setOwner(owner.getUUID());
        ServerPlayer operator =
                rider(helper, "rvOperator", feet.offset(5, 0, 6), new ArrayList<>());
        op(helper, operator);
        use(operator, theirOwn, pod());
        helper.assertTrue(theirOwn.hasMissilePod(), "an operator couldn't fit it");
        done(helper, feet);
    }

    public static void rustbucketMissileHomesAndHits(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        Husk near = dummy(helper, feet, spot(gun, 3.0, 18.0));
        Husk off = dummy(helper, feet, spot(gun, -5.0, 18.0));
        lookAhead(gun.driver());
        RustbucketMissileEntity missile = launch(helper, gun);
        helper.assertTrue(gun.vehicle().energy() == FULL - COST,
                "energy " + gun.vehicle().energy());
        assertHeadsAt(helper, missile, near.getBoundingBox().getCenter(),
                "not at the one nearest the crosshair");
        fly(helper, missile);
        assertDamage(helper, near, MISSILE, "the one homed on");
        assertUnhurt(helper, off, "the other");
        DamageSource source = near.getLastDamageSource();
        helper.assertTrue(source != null && source.is(RustbucketEntity.DAMAGE_TYPE)
                && source.getDirectEntity() == missile && source.getEntity() == gun.driver(),
                "the wrong source: " + source);
        near.discard();
        off.discard();

        // one that walks across is followed, far off and near
        chase(helper, gun, feet, spot(gun, EYE_LEFT, 18.0), 0.35);
        chase(helper, gun, feet, spot(gun, 2.0, 6.0), -0.28);

        BlockPos post = feet.offset(-4, 0, 0);
        PlumberEntity plumber = GameTestChecks.spawn(helper, EntityTypesInit.PLUMBER.get(), post);
        plumber.setNoAi(true);
        plumber.setPost(helper.absolutePos(post));
        var mission = BenTenMod.getModIdAndName("clear_the_landing");
        helper.assertTrue(MissionService.accept(gun.driver(), mission) == MissionService.Result.OK,
                "not accepted");
        LivingEntity shot = prey(helper, feet, spot(gun, EYE_LEFT, 12.0));
        aim(gun.driver(), shot.getBoundingBox().getCenter());
        fly(helper, launch(helper, gun));
        helper.assertTrue(shot.isDeadOrDying(), "the missile didn't kill it");
        helper.assertTrue(MissionService.progress(gun.driver(), mission)[0] == 1,
                "the kill didn't count");
        done(helper, feet);
    }

    /** Fires at one that then walks sideways, so many blocks a tick, until it is hit. */
    private static void chase(GameTestHelper helper, Gun gun, BlockPos feet, Vec3 from,
            double pace) {
        Husk walker = dummy(helper, feet, from);
        aim(gun.driver(), walker.getBoundingBox().getCenter());
        RustbucketMissileEntity missile = launch(helper, gun);
        while (!missile.isRemoved()) {
            walker.setPos(walker.position().add(pace, 0.0, 0.0));
            step(missile);
        }
        assertDamage(helper, walker, MISSILE, "one walking " + pace + " a tick");
        walker.discard();
    }

    public static void rustbucketMissileHomesOnWhatHeSees(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        allowPvp(helper, true);
        Gun gun = gun(helper, feet);
        lookAhead(gun.driver());

        wall(helper, feet, 9, -1, 2, 4, Blocks.STONE);
        Husk hidden = dummy(helper, feet, spot(gun, EYE_LEFT, 12.0));
        Husk open = dummy(helper, feet, spot(gun, 6.0, 18.0));
        assertHeadsAt(helper, launch(helper, gun), open.getBoundingBox().getCenter(),
                "not at the one he can see");
        hidden.discard();
        open.discard();
        wall(helper, feet, 9, -1, 2, 4, Blocks.AIR);

        wall(helper, feet, 5, -1, 2, 2, Blocks.STONE);
        Husk peeking = dummy(helper, feet, spot(gun, EYE_LEFT, 12.0));
        AABB box = peeking.getBoundingBox();
        assertHeadsAt(helper, launch(helper, gun),
                new Vec3(box.getCenter().x, box.maxY - 0.1, box.getCenter().z),
                "not at the head over a wall");
        peeking.discard();
        wall(helper, feet, 5, -1, 2, 2, Blocks.AIR);

        Husk unseen = dummy(helper, feet, spot(gun, EYE_LEFT, 12.0));
        unseen.setInvisible(true);
        assertStraight(helper, gun, launch(helper, gun), "at an invisible one");
        unseen.discard();

        ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, feet.offset(0, 0, 12));
        stand.setPos(spot(gun, EYE_LEFT, 12.0));
        assertStraight(helper, gun, launch(helper, gun), "at an armour stand");
        stand.discard();

        Husk far = dummy(helper, feet, spot(gun, EYE_LEFT, EYE_AHEAD + 32.8));
        assertStraight(helper, gun, launch(helper, gun), "at one 32.5 blocks off");
        far.setPos(spot(gun, EYE_LEFT, EYE_AHEAD + 31.8));
        assertHeadsAt(helper, launch(helper, gun), far.getBoundingBox().getCenter(),
                "not at one 31.5 blocks off");
        far.discard();

        Husk wide = dummy(helper, feet, spot(gun, EYE_LEFT + 4.9, EYE_AHEAD + 7.0));
        assertStraight(helper, gun, launch(helper, gun), "at one 33 degrees off");
        wide.setPos(spot(gun, EYE_LEFT + 3.56, EYE_AHEAD + 7.0));
        assertHeadsAt(helper, launch(helper, gun), wide.getBoundingBox().getCenter(),
                "not at one 25 degrees off");
        wide.discard();

        Wolf wolf = GameTestChecks.pet(helper, gun.driver(), feet);
        wolf.setPos(spot(gun, EYE_LEFT, 12.0));
        assertStraight(helper, gun, launch(helper, gun), "at his pet");
        wolf.discard();
        Husk mate = dummy(helper, feet, spot(gun, EYE_LEFT, 12.0));
        team(helper, gun.driver(), mate);
        assertStraight(helper, gun, launch(helper, gun), "at a team-mate");
        mate.discard();
        ServerPlayer player = rider(helper, "rvFoe", feet.offset(5, 0, 8), new ArrayList<>());
        player.setPos(spot(gun, EYE_LEFT, 12.0));
        helper.getLevel().getServer().setPvpAllowed(false);
        assertStraight(helper, gun, launch(helper, gun), "at a player with PvP off");
        done(helper, feet);
    }

    public static void rustbucketMissileHomesOnALimb(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        DiagonTentacleEntity tentacle = tentacle(helper, feet.offset(0, 0, 14));
        helper.runAtTickTime(30, () -> {
            Gun gun = gun(helper, feet);
            List<HitboxPartEntity> parts = partsOf(helper, tentacle);
            Vec3 limb = parts.get(2).getBoundingBox().getCenter();
            aim(gun.driver(), limb.add(1.2, 0.0, 0.0));
            RustbucketMissileEntity missile = launch(helper, gun);
            helper.assertTrue(
                    parts.stream()
                        .anyMatch(part -> headsAt(missile, part.getBoundingBox().getCenter())),
                    "not at a limb: " + missile.getDeltaMovement());
            fly(helper, missile);
            assertDamage(helper, tentacle, MISSILE, "a hit on a limb");
            done(helper, feet);
        });
    }

    public static void rustbucketMissileBlast(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        allowPvp(helper, true);
        Gun gun = gun(helper, feet);
        Vec3 ground = spot(gun, 0.0, 14.0);
        aim(gun.driver(), ground);
        // nothing is there yet for it to home on, so it goes off where he looks
        RustbucketMissileEntity missile = launch(helper, gun);
        Husk inside = dummy(helper, feet, ground.add(2.9, 0.0, 0.0));
        Husk outside = dummy(helper, feet, ground.add(2.6, 0.0, 2.6));
        wall(helper, feet, 14, -2, -2, 3, Blocks.STONE);
        Husk walled = dummy(helper, feet, ground.add(-2.85, 0.0, 0.0));
        Husk heavy = dummy(helper, feet, ground.add(1.2, 0.0, 1.5));
        heavy.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        heavy.setDeltaMovement(Vec3.ZERO);
        Wolf wolf = GameTestChecks.pet(helper, gun.driver(), feet);
        wolf.setPos(ground.add(0.0, 0.0, 1.5));
        Husk mate = dummy(helper, feet, ground.add(1.5, 0.0, -1.0));
        team(helper, gun.driver(), mate);
        float wolfHealth = wolf.getHealth();
        fly(helper, missile);
        assertDamage(helper, inside, MISSILE, "one 2.6 blocks from it");
        assertUnhurt(helper, outside, "one 3.3 blocks from it");
        assertUnhurt(helper, walled, "one behind a wall");
        assertDamage(helper, heavy, MISSILE, "an unshakable one");
        helper.assertTrue(heavy.getDeltaMovement().equals(Vec3.ZERO),
                "it moved an unshakable one: " + heavy.getDeltaMovement());
        helper.assertTrue(wolf.getHealth() == wolfHealth, "it hurt his pet");
        assertUnhurt(helper, mate, "a team-mate");
        done(helper, feet);
    }

    public static void rustbucketMissileSparesItsRiders(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        allowPvp(helper, true);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        ServerPlayer beside = aboard(helper, feet, vehicle, "rvBeside");
        ServerPlayer behind = aboard(helper, feet, vehicle, "rvBehind");
        Vec3 ground = spot(gun, 3.0, 1.0);
        aim(gun.driver(), ground);
        RustbucketMissileEntity missile = launch(helper, gun);
        Husk witness = dummy(helper, feet, ground.add(1.0, 0.0, 0.0));
        for (ServerPlayer player : List.of(gun.driver(), behind)) {
            helper.assertTrue(player.getBoundingBox().distanceToSqr(ground) < 9.0,
                    player.getScoreboardName() + " is out of the blast's reach");
        }
        fly(helper, missile);
        assertDamage(helper, witness, MISSILE, "one beside the vehicle");
        for (ServerPlayer player : List.of(gun.driver(), beside, behind)) {
            assertUnhurt(helper, player, player.getScoreboardName());
        }
        helper.assertTrue(vehicle.health() == RustbucketEntity.MAX_HEALTH,
                "it hurt itself: " + vehicle.health());
        done(helper, feet);
    }

    public static void rustbucketMissileAndOtherRustbuckets(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        allowPvp(helper, true);
        Gun gun = gun(helper, feet);
        RustbucketEntity empty = park(helper, feet.offset(0, 0, 14));
        empty.setYRot(90.0F);
        empty.tick();
        aim(gun.driver(), empty.position().add(0.0, 1.5, -1.4));
        fly(helper, launch(helper, gun));
        helper.assertTrue(empty.health() == RustbucketEntity.MAX_HEALTH,
                "an empty one was hurt: " + empty.health());
        empty.discard();

        Crew crew = crewed(helper, feet);
        RustbucketEntity other = crew.vehicle();
        ServerPlayer theirs = crew.driver();
        ServerPlayer second = crew.passenger();
        aim(gun.driver(), other.position().add(0.0, 1.5, -1.4));
        fly(helper, launch(helper, gun));
        assertUnhurt(helper, theirs, "their driver");
        assertUnhurt(helper, second, "their passenger");
        helper.assertTrue(other.health() == RustbucketEntity.MAX_HEALTH - MISSILE,
                "their vehicle should take it once: " + other.health());

        helper.getLevel().getServer().setPvpAllowed(false);
        fly(helper, launch(helper, gun));
        helper.assertTrue(other.health() == RustbucketEntity.MAX_HEALTH - MISSILE,
                "with PvP off their vehicle was hurt: " + other.health());
        done(helper, feet);
    }

    public static void rustbucketMissileWrecksOverBothRiders(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        allowPvp(helper, true);
        Gun gun = gun(helper, feet);
        Crew crew = crewed(helper, feet);
        crew.vehicle().setHealth(10.0F);
        aim(gun.driver(), crew.vehicle().position().add(0.0, 1.5, -1.4));
        fly(helper, launch(helper, gun));
        helper.assertTrue(crew.vehicle().isWreck(), "one missile didn't wreck it");
        assertUnhurt(helper, crew.driver(), "their driver");
        assertUnhurt(helper, crew.passenger(), "their passenger");

        // another in the same tick is a blow of its own, and a wreck shields nobody from it
        fly(helper, launch(helper, gun));
        assertDamage(helper, crew.driver(), MISSILE, "their driver, from a second");
        assertDamage(helper, crew.passenger(), MISSILE, "their passenger, from a second");
        done(helper, feet);
    }

    public static void rustbucketSixSixMissileWrecksOverBothRiders(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Crew crew = crewed(helper, feet);
        // his does 6, and less on an easy server
        crew.vehicle().setHealth(3.0F);
        Husk shooter = dummy(helper, feet, crew.vehicle().position().add(-6.0, 0.0, -6.0));
        Vec3 between = crew.driver()
            .position()
            .add(crew.passenger().position())
            .scale(0.5)
            .add(0.0, 1.0, 0.0);
        rocket(helper, shooter, between, crew.driver());
        helper.assertTrue(crew.vehicle().isWreck(), "one missile didn't wreck it");
        assertUnhurt(helper, crew.driver(), "their driver");
        assertUnhurt(helper, crew.passenger(), "their passenger");

        rocket(helper, shooter, between, crew.driver());
        for (ServerPlayer rider : List.of(crew.driver(), crew.passenger())) {
            helper.assertTrue(rider.getHealth() < rider.getMaxHealth(),
                    "a second spared " + rider.getScoreboardName());
        }
        done(helper, feet);
    }

    public static void rustbucketMissilePassesOverTheUntouchable(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        allowPvp(helper, true);
        Gun gun = gun(helper, feet);
        lookAhead(gun.driver());
        Husk foe = dummy(helper, feet, spot(gun, EYE_LEFT + 2.0, 12.0));
        Vec3 atFoe = foe.getBoundingBox().getCenter();

        ServerPlayer builder = rider(helper, "rvBuilder", feet.offset(5, 0, 8), new ArrayList<>());
        builder.setGameMode(GameType.CREATIVE);
        builder.setPos(spot(gun, EYE_LEFT, 12.0));
        assertHeadsAt(helper, launch(helper, gun), atFoe, "not past a creative player");
        builder.setPos(spot(gun, -5.0, -5.0));

        Husk untouchable = dummy(helper, feet, spot(gun, EYE_LEFT, 12.0));
        untouchable.setInvulnerable(true);
        assertHeadsAt(helper, launch(helper, gun), atFoe, "not past an invulnerable mob");
        untouchable.discard();
        foe.discard();

        Cow cow = GameTestChecks.still(helper, EntityType.COW, feet.offset(5, 0, -5));
        cow.setPos(spot(gun, EYE_LEFT, 12.0));
        assertHeadsAt(helper, launch(helper, gun), cow.getBoundingBox().getCenter(),
                "not at an animal");
        done(helper, feet);
    }

    public static void rustbucketMissileSparesMounts(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        allowPvp(helper, false);
        Gun gun = gun(helper, feet);
        ServerPlayer on = rider(helper, "rvOnHorse", feet.offset(5, 0, 0), new ArrayList<>());

        Horse theirs = blastBeside(helper, gun, feet, on);
        assertUntouched(helper, theirs, "with PvP off, a player's horse");
        assertUnhurt(helper, on, "its rider");
        on.stopRiding();
        theirs.discard();

        helper.getLevel().getServer().setPvpAllowed(true);
        team(helper, gun.driver(), on);
        Horse mates = blastBeside(helper, gun, feet, on);
        assertUntouched(helper, mates, "a team-mate's horse");
        assertUnhurt(helper, on, "the team-mate on it");
        on.stopRiding();
        mates.discard();

        ServerPlayer foe = rider(helper, "rvFoeOnHorse", feet.offset(5, 0, 0), new ArrayList<>());
        Horse foes = blastBeside(helper, gun, feet, foe);
        assertDamage(helper, foes, MISSILE, "an enemy's horse");
        done(helper, feet);
    }

    /** Fires at the ground beside where a mounted player then comes to be. */
    private static Horse blastBeside(GameTestHelper helper, Gun gun, BlockPos feet,
            ServerPlayer player) {
        Vec3 ground = spot(gun, EYE_LEFT + 1.6, 12.0);
        aim(gun.driver(), ground);
        RustbucketMissileEntity missile = launch(helper, gun);
        Horse horse = mount(helper, feet, player, spot(gun, EYE_LEFT, 12.0));
        Husk witness = dummy(helper, feet, ground.add(1.2, 0.0, 0.0));
        fly(helper, missile);
        assertDamage(helper, witness, MISSILE, "one beside the horse");
        witness.discard();
        return horse;
    }

    public static void rustbucketMissileTripsNothing(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        List<BlockPos> triggers = new ArrayList<>();
        for (int z = 8; z < 18; z++) {
            BlockPos pos = feet.offset(-3, 0, z);
            helper.setBlock(pos, z < 13 ? Blocks.OAK_PRESSURE_PLATE : Blocks.TRIPWIRE);
            triggers.add(pos);
        }
        lookAhead(gun.driver());
        RustbucketMissileEntity missile = launch(helper, gun);
        // flat along them, low enough to be in what each of them feels for
        missile.setPos(Vec3.atBottomCenterOf(helper.absolutePos(feet.offset(-3, 0, 6)))
            .add(0.0, 0.05, 0.0));
        missile.setDeltaMovement(0.0, 0.0, 1.2);
        fly(helper, missile);
        for (BlockPos pos : triggers) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            helper.assertFalse(state.getValue(BlockStateProperties.POWERED),
                    "it set off " + state.getBlock() + " at " + pos);
        }
        done(helper, feet);
    }

    public static void rustbucketMissileBreaksNothing(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        List<BlockState> blocks = List.of(Blocks.GLASS.defaultBlockState(),
                Blocks.OAK_PLANKS.defaultBlockState(), Blocks.TNT.defaultBlockState(),
                Blocks.TARGET.defaultBlockState(), Blocks.BIG_DRIPLEAF.defaultBlockState(),
                Blocks.DECORATED_POT.defaultBlockState());
        List<BlockPos> placed = new ArrayList<>();
        for (int i = 0; i < blocks.size(); i++) {
            BlockPos pos = feet.offset(i % 2 == 0 ? -3 : 3, 0, 9 + 3 * i);
            helper.setBlock(pos.below(), Blocks.CLAY);
            helper.setBlock(pos, blocks.get(i));
            placed.add(pos);
        }
        List<BlockState> before = states(helper, feet);
        for (BlockPos pos : placed) {
            Vec3 top = Vec3.atCenterOf(helper.absolutePos(pos)).add(0.0, 0.4, 0.0);
            aim(gun.driver(), top);
            RustbucketMissileEntity missile = launch(helper, gun);
            assertHeadsNear(helper, missile, top);
            helper.assertTrue(fly(helper, missile) < 35, "it missed the block");
        }
        helper.assertTrue(states(helper, feet).equals(before), "a block changed");
        done(helper, feet);
    }

    public static void rustbucketMissileIsPaced(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        vehicle.setMissilePod(true);
        lookAhead(gun.driver());
        int shots = 0;
        for (int tick = 0; tick < 2 * WAIT; tick++) {
            vehicle.setEnergy(FULL);
            press(helper, gun.driver());
            press(helper, gun.driver());
            List<RustbucketMissileEntity> flying = missiles(helper, vehicle);
            shots += flying.size();
            flying.forEach(Entity::discard);
            vehicle.tick();
        }
        helper.assertTrue(shots == 2, shots + " missiles in two hundred ticks of the key");

        vehicle.setEnergy(COST - 1.0F);
        gun.sent().clear();
        press(helper, gun.driver());
        helper.assertTrue(missiles(helper, vehicle).isEmpty(), "fired without the energy");
        helper.assertTrue(told(gun.sent(), "message.bentenmod.rustbucket_no_energy"), "no message");
        vehicle.setEnergy(50.0F);
        press(helper, gun.driver());
        helper.assertTrue(missiles(helper, vehicle).size() == 1, "not fired");
        helper.assertTrue(vehicle.energy() == 50.0F - COST, "energy " + vehicle.energy());
        rest(vehicle, 40);
        helper.assertTrue(vehicle.energy() == 15.0F, "it came back early: " + vehicle.energy());
        rest(vehicle, 1);
        helper.assertTrue(vehicle.energy() == 15.5F, "it didn't come back: " + vehicle.energy());

        // the wait goes with the vehicle, into an item or a saved chunk
        missiles(helper, vehicle).forEach(Entity::discard);
        rest(vehicle, WAIT);
        vehicle.setEnergy(FULL);
        press(helper, gun.driver());
        CompoundTag saved = vehicle.saveWithoutId(new CompoundTag());
        rest(vehicle, WAIT);
        missiles(helper, vehicle).forEach(Entity::discard);
        vehicle.readState(saved);
        vehicle.setEnergy(FULL);
        press(helper, gun.driver());
        helper.assertTrue(missiles(helper, vehicle).isEmpty(), "loading it readied the pod");
        rest(vehicle, WAIT - 1);
        press(helper, gun.driver());
        helper.assertTrue(missiles(helper, vehicle).isEmpty(), "ready a tick early");
        rest(vehicle, 1);
        press(helper, gun.driver());
        helper.assertTrue(missiles(helper, vehicle).size() == 1, "never ready again");
        done(helper, feet);
    }

    public static void rustbucketMissileStartsClear(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        for (float yRot : new float[] {0.0F, 37.0F, 90.0F, 200.0F}) {
            for (float pitch : new float[] {-0.4F, 0.0F, 0.4F}) {
                for (float roll : new float[] {-0.4F, 0.0F, 0.4F}) {
                    Vec3 from = RustbucketStance.launch(vehicle.position(), yRot,
                            new RustbucketStance.Pose(-1.0, pitch, roll));
                    assertClear(helper, from, vehicle.position(), yRot);
                }
            }
        }
        lookAhead(gun.driver());
        RustbucketMissileEntity missile = launch(helper, gun);
        assertClear(helper, missile.position(), vehicle.position(), vehicle.getYRot());
        Vec3 pod = missile.position().subtract(vehicle.position());
        helper.assertTrue(Math.abs(pod.x) < 0.1
                && Math.abs(pod.z - RustbucketStance.POD_AHEAD) < 0.1 && pod.y < 3.4,
                "not from the pod: " + pod);

        Vec3 from = missile.position();
        Vec3 eye = gun.driver().getEyePosition();
        for (Vec3 in : List.of(from.add(0.0, 0.1, 0.0), eye.lerp(from, 0.5))) {
            missiles(helper, vehicle).forEach(Entity::discard);
            rest(vehicle, WAIT);
            vehicle.setEnergy(FULL);
            vehicle.positionRider(gun.driver());
            BlockPos block = BlockPos.containing(in);
            helper.getLevel().setBlockAndUpdate(block, Blocks.STONE.defaultBlockState());
            gun.sent().clear();
            press(helper, gun.driver());
            helper.getLevel().setBlockAndUpdate(block, Blocks.AIR.defaultBlockState());
            helper.assertTrue(missiles(helper, vehicle).isEmpty(), "fired into a block at " + in);
            helper.assertTrue(vehicle.energy() == FULL, "a refused shot cost energy");
            helper.assertTrue(told(gun.sent(), "message.bentenmod.rustbucket_pod_blocked"),
                    "no message");
        }

        dig(helper, gun, -2.0, 2.0, 2.0, 3.0);
        rest(vehicle, 12);
        helper.assertTrue(vehicle.stance().pose(1.0F).pitch() < -0.1F, "its nose isn't down");
        assertClear(helper, launch(helper, gun).position(), vehicle.position(), vehicle.getYRot());
        done(helper, feet);
    }

    public static void rustbucketMissileJudgesAtTheBlast(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        allowPvp(helper, true);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        ServerPlayer driver = gun.driver();
        lookAhead(driver);
        Vec3 mark = spot(gun, EYE_LEFT, 14.0);

        // out of the vehicle, and standing in his own blast
        Husk target = dummy(helper, feet, mark);
        RustbucketMissileEntity missile = launch(helper, gun);
        driver.stopRiding();
        driver.setPos(mark.add(1.2, 0.0, 0.0));
        fly(helper, missile);
        assertDamage(helper, target, MISSILE, "one hit after he got out");
        assertUnhurt(helper, driver, "he himself");
        helper.assertTrue(target.getLastDamageSource().getEntity() == driver, "not his doing");
        target.discard();
        getIn(helper, gun);

        ServerPlayer foe = rider(helper, "rvFoe", feet.offset(5, 0, 8), new ArrayList<>());
        foe.setPos(mark);
        fly(helper, launch(helper, gun));
        helper.assertTrue(foe.getHealth() == 20.0F - MISSILE, "PvP on: " + foe.getHealth());
        foe.setHealth(20.0F);
        foe.invulnerableTime = 0;
        missile = launch(helper, gun);
        helper.getLevel().getServer().setPvpAllowed(false);
        fly(helper, missile);
        helper.assertTrue(foe.getHealth() == 20.0F, "PvP turned off in flight: " + foe.getHealth());
        helper.getLevel().getServer().setPvpAllowed(true);
        foe.setPos(spot(gun, -5.0, -5.0));

        target = dummy(helper, feet, mark);
        missile = launch(helper, gun);
        driver.setHealth(0.0F);
        fly(helper, missile);
        assertDamage(helper, target, MISSILE, "one hit after he died");
        driver.setHealth(20.0F);
        target.discard();

        // he respawns: the same player, as another object
        target = dummy(helper, feet, mark);
        missile = launch(helper, gun);
        helper.getLevel().removePlayerImmediately(driver, Entity.RemovalReason.KILLED);
        ServerPlayer again =
                GameTestChecks.tickablePlayer(helper, driver.getGameProfile(), new ArrayList<>());
        again.setGameMode(GameType.SURVIVAL);
        GameTestChecks.skipSpawnProtection(again);
        again.setPos(mark.add(1.2, 0.0, 0.0));
        helper.getLevel().addNewPlayer(again);
        fly(helper, missile);
        assertDamage(helper, target, MISSILE, "one hit after he respawned");
        assertUnhurt(helper, again, "he, respawned");
        helper.assertTrue(target.getLastDamageSource().getEntity() == again,
                "not judged for him as he is now");
        target.discard();

        // and then he logs out
        Gun back = new Gun(vehicle, again, gun.sent());
        getIn(helper, back);
        lookAhead(again);
        target = dummy(helper, feet, mark);
        missile = launch(helper, back);
        Wolf wolf = GameTestChecks.pet(helper, again, feet);
        wolf.setPos(mark.add(-1.2, 0.0, 0.0));
        Husk mate = dummy(helper, feet, mark.add(1.2, 0.0, 0.0));
        float wolfHealth = wolf.getHealth();
        team(helper, again, mate);
        helper.getLevel().removePlayerImmediately(again, Entity.RemovalReason.UNLOADED_WITH_PLAYER);
        fly(helper, missile);
        assertDamage(helper, target, MISSILE, "one hit after he left");
        helper.assertTrue(target.getLastDamageSource().getEntity() == again, "not his doing");
        helper.assertTrue(wolf.getHealth() == wolfHealth, "it hurt the pet of one who left");
        assertUnhurt(helper, mate, "the team-mate of one who left");
        done(helper, feet);
    }

    public static void rustbucketMissileFollowsItsFirer(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        ServerPlayer driver = gun.driver();
        lookAhead(driver);
        Vec3 mark = spot(gun, EYE_LEFT, 14.0);

        // one who joins his team while it is on the way
        Husk target = dummy(helper, feet, mark);
        RustbucketMissileEntity missile = launch(helper, gun);
        team(helper, driver, target);
        fly(helper, missile);
        assertUnhurt(helper, target, "one who joined his team in flight");
        target.discard();

        // and he goes to the Nether with another on the way
        target = dummy(helper, feet, mark);
        missile = launch(helper, gun);
        Husk mate = dummy(helper, feet, mark.add(1.2, 0.0, 0.0));
        var scoreboard = helper.getLevel().getScoreboard();
        scoreboard.addPlayerToTeam(mate.getScoreboardName(), scoreboard.getPlayerTeam("rvTeam"));
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        driver.teleportTo(nether, 0.5, 100.0, 0.5, 0.0F, 0.0F);
        helper.assertTrue(driver.level() == nether, "he didn't leave");
        fly(helper, missile);
        assertDamage(helper, target, MISSILE, "one hit after he left for the Nether");
        assertUnhurt(helper, mate, "his team-mate");
        helper.assertTrue(target.getLastDamageSource().getEntity() == driver, "not his doing");
        done(helper, feet);
    }

    public static void rustbucketMissileFindsItsFirerRespawned(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        ServerPlayer driver = gun.driver();
        lookAhead(driver);
        Husk target = dummy(helper, feet, spot(gun, EYE_LEFT, 14.0));
        RustbucketMissileEntity missile = launch(helper, gun);

        // he dies and respawns in the Nether, where only the server's player list finds him
        helper.getLevel().removePlayerImmediately(driver, Entity.RemovalReason.KILLED);
        ServerPlayer again =
                GameTestChecks.tickablePlayer(helper, driver.getGameProfile(), new ArrayList<>());
        again.setGameMode(GameType.SURVIVAL);
        helper.getLevel().addNewPlayer(again);
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        again.teleportTo(nether, 0.5, 100.0, 0.5, 0.0F, 0.0F);
        listById(helper, again);
        fly(helper, missile);
        assertDamage(helper, target, MISSILE, "one hit after he respawned elsewhere");
        helper.assertTrue(target.getLastDamageSource().getEntity() == again,
                "not judged for him as he is now");
        done(helper, feet);
    }

    public static void rustbucketMissileSurvivesASave(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        ServerPlayer driver = gun.driver();
        lookAhead(driver);
        Vec3 mark = spot(gun, EYE_LEFT, 16.0);
        Husk target = dummy(helper, feet, mark);
        RustbucketMissileEntity missile = launch(helper, gun);
        step(missile);
        step(missile);
        CompoundTag saved = new CompoundTag();
        helper.assertTrue(missile.save(saved), "it wasn't saved");
        missile.discard();

        driver.stopRiding();
        driver.setPos(mark.add(1.2, 0.0, 0.0));
        fly(helper, load(helper, saved));
        assertDamage(helper, target, MISSILE, "one hit after a load");
        assertUnhurt(helper, driver, "its owner");
        helper.assertTrue(vehicle.health() == RustbucketEntity.MAX_HEALTH, "it hurt the vehicle");
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;

        CompoundTag stranger = saved.copy();
        stranger.putUUID("Owner", UUID.randomUUID());
        CompoundTag nobody = saved.copy();
        nobody.remove("Owner");
        CompoundTag fromNowhere = saved.copy();
        fromNowhere.remove("Vehicle");
        for (CompoundTag tag : List.of(stranger, nobody, fromNowhere)) {
            fly(helper, load(helper, tag));
            assertUnhurt(helper, target, "one hit with nobody to judge it for");
        }

        CompoundTag stale = saved.copy();
        stale.putLong("FiredAt", helper.getLevel().getGameTime() - 200);
        helper.assertTrue(fly(helper, load(helper, stale)) == 1, "an old one flew on");
        assertUnhurt(helper, target, "one hit by an old missile");
        done(helper, feet);
    }

    public static void rustbucketMissileFliesByItself(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        Husk target = dummy(helper, feet, spot(gun, 3.0, 18.0));
        lookAhead(gun.driver());
        launch(helper, gun);
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(missiles(helper, gun.vehicle()).isEmpty(), "it is still flying");
            assertDamage(helper, target, MISSILE, "the one it was fired at");
            done(helper, feet);
        });
    }

    public static void rustbucketMissileLoadsNothing(GameTestHelper helper) {
        BlockPos feet = clearRange(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        var chunks = helper.getLevel().getChunkSource();
        int z = SectionPos.blockToSectionCoord(Mth.floor(vehicle.getZ() + EYE_AHEAD));
        int away = SectionPos.blockToSectionCoord(Mth.floor(vehicle.getX()));
        for (int step = 0; step < 100 && chunks.hasChunk(away, z); step++) {
            away++;
        }
        helper.assertFalse(chunks.hasChunk(away, z), "every chunk that way is loaded");
        double edge = SectionPos.sectionToBlockCoord(away);
        Vec3 home = vehicle.position();
        // twenty blocks short of the chunk that isn't there, looking at it
        vehicle.setPos(edge - 20.0, home.y, home.z);
        vehicle.positionRider(gun.driver());
        gun.driver().setYRot(-90.0F);
        gun.driver().setYHeadRot(-90.0F);
        gun.driver().setXRot(0.0F);
        RustbucketMissileEntity missile = launch(helper, gun);
        helper.assertFalse(chunks.hasChunk(away, z), "the search loaded a chunk");
        int ticks = fly(helper, missile);
        helper.assertTrue(ticks > 5 && ticks < 30, "gone after " + ticks + " ticks");
        helper.assertFalse(chunks.hasChunk(away, z), "the missile loaded a chunk");
        vehicle.setPos(home);
        done(helper, feet);
    }

    private record Crew(RustbucketEntity vehicle, ServerPlayer driver, ServerPlayer passenger) {
    }

    /** Another one across the way, side on, with its owner at the wheel and one more aboard. */
    private static Crew crewed(GameTestHelper helper, BlockPos feet) {
        RustbucketEntity other = park(helper, feet.offset(0, 0, 14));
        other.setYRot(90.0F);
        ServerPlayer theirs = rider(helper, "rvTheirs", feet.offset(5, 0, 14), new ArrayList<>());
        other.setOwner(theirs.getUUID());
        board(helper, theirs, other);
        ServerPlayer second = aboard(helper, feet, other, "rvSecond");
        other.tick();
        other.positionRider(theirs);
        other.positionRider(second);
        return new Crew(other, theirs, second);
    }

    /**
     * One of SixSix's at the end of its flight, which goes off within a tick of where it is. A
     * projectile doesn't meet a box that it starts inside, so it could not be flown into one.
     */
    private static void rocket(GameTestHelper helper, LivingEntity owner, Vec3 from,
            LivingEntity target) {
        SixSixMissileEntity missile = new SixSixMissileEntity(owner, from, target);
        missile.launch(new Vec3(0.0, 0.0, 1.0));
        missile.tickCount = 59;
        helper.assertTrue(helper.getLevel().addFreshEntity(missile), "it wasn't added");
        fly(helper, missile);
    }

    /** Made an operator as /op makes one, though this server's own level for them is none. */
    private static void op(GameTestHelper helper, ServerPlayer player) {
        var ops = helper.getLevel().getServer().getPlayerList().getOps();
        ops.add(new ServerOpListEntry(player.getGameProfile(), 2, false));
        GameTestChecks.atEnd(helper, () -> ops.remove(player.getGameProfile()));
        helper.assertTrue(player.hasPermissions(2), "not an operator");
    }

    /**
     * Puts a mock player where the server looks one up by id, and nowhere else: he is not among its
     * players, so nothing ticks him, saves him or sends to him. The map is found by its type, as
     * its name depends on the mappings.
     */
    @SuppressWarnings("unchecked")
    private static void listById(GameTestHelper helper, ServerPlayer player) {
        PlayerList players = helper.getLevel().getServer().getPlayerList();
        for (Field field : PlayerList.class.getDeclaredFields()) {
            if (Map.class.isAssignableFrom(field.getType())
                    && field.getGenericType() instanceof ParameterizedType type
                    && type.getActualTypeArguments()[1] == ServerPlayer.class) {
                Map<UUID, ServerPlayer> byId;
                try {
                    field.setAccessible(true);
                    byId = (Map<UUID, ServerPlayer>) field.get(players);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
                byId.put(player.getUUID(), player);
                GameTestChecks.atEnd(helper, () -> byId.remove(player.getUUID(), player));
                helper.assertTrue(players.getPlayer(player.getUUID()) == player, "not looked up");
                return;
            }
        }
        helper.fail("no map of players by id");
    }

    /** The arena, rid of whatever an earlier test left near it, which a missile would home on. */
    private static BlockPos clearRange(GameTestHelper helper) {
        BlockPos feet = range(helper);
        sweep(helper, feet);
        return feet;
    }

    /** The second power key, as both loaders hand it on; it must never ask for state to be sent. */
    private static void press(GameTestHelper helper, ServerPlayer player) {
        helper.assertFalse(OmnitrixService.useSecondaryPower(player), "state was sent");
    }

    /** A shot from a fitted pod, rested and full, and the only missile there then is. */
    private static RustbucketMissileEntity launch(GameTestHelper helper, Gun gun) {
        RustbucketEntity vehicle = gun.vehicle();
        missiles(helper, vehicle).forEach(Entity::discard);
        rest(vehicle, WAIT);
        vehicle.setMissilePod(true);
        vehicle.setEnergy(FULL);
        vehicle.positionRider(gun.driver());
        press(helper, gun.driver());
        List<RustbucketMissileEntity> flying = missiles(helper, vehicle);
        helper.assertTrue(flying.size() == 1, flying.size() + " missiles");
        return flying.get(0);
    }

    private static List<RustbucketMissileEntity> missiles(GameTestHelper helper,
            RustbucketEntity vehicle) {
        return helper.getLevel()
            .getEntitiesOfClass(RustbucketMissileEntity.class,
                    new AABB(vehicle.blockPosition()).inflate(60.0));
    }

    /** One tick of it, as the level gives. */
    private static void step(SixSixMissileEntity missile) {
        missile.setOldPosAndRot();
        missile.tickCount++;
        missile.tick();
    }

    /** Ticks it until it is gone, and says how many ticks that took. */
    private static int fly(GameTestHelper helper, SixSixMissileEntity missile) {
        for (int tick = 1; tick <= 60; tick++) {
            step(missile);
            if (missile.isRemoved()) {
                return tick;
            }
        }
        helper.fail("it never went off");
        return 0;
    }

    private static RustbucketMissileEntity load(GameTestHelper helper, CompoundTag tag) {
        Entity loaded = EntityType.create(tag, helper.getLevel()).orElse(null);
        helper.assertTrue(loaded instanceof RustbucketMissileEntity, "it didn't load: " + loaded);
        helper.assertTrue(helper.getLevel().addFreshEntity(loaded), "it wasn't added");
        return (RustbucketMissileEntity) loaded;
    }

    private static void getIn(GameTestHelper helper, Gun gun) {
        helper.assertTrue(gun.driver().startRiding(gun.vehicle(), true), "he couldn't get back in");
        gun.vehicle().tick();
        gun.vehicle().positionRider(gun.driver());
        lookAhead(gun.driver());
    }

    private static boolean headsAt(RustbucketMissileEntity missile, Vec3 point) {
        return missile.getDeltaMovement()
            .normalize()
            .distanceTo(point.subtract(missile.position()).normalize()) < 1.0E-3;
    }

    private static void assertHeadsAt(GameTestHelper helper, RustbucketMissileEntity missile,
            Vec3 point, String what) {
        helper.assertTrue(headsAt(missile, point),
                what + ": " + missile.getDeltaMovement().normalize() + " for "
                        + point.subtract(missile.position()).normalize());
    }

    /** Toward the block under the crosshair, to within what its near face allows. */
    private static void assertHeadsNear(GameTestHelper helper, RustbucketMissileEntity missile,
            Vec3 point) {
        helper.assertTrue(
                missile.getDeltaMovement()
                    .normalize()
                    .distanceTo(point.subtract(missile.position()).normalize()) < 0.1,
                "not at the block: " + missile.getDeltaMovement());
    }

    /** At the end of the crosshair's line, having found nothing to home on. */
    private static void assertStraight(GameTestHelper helper, Gun gun,
            RustbucketMissileEntity missile, String what) {
        Vec3 end = gun.driver().getEyePosition().add(gun.driver().getLookAngle().scale(40.0));
        helper.assertTrue(headsAt(missile, end),
                "it homed " + what + ": " + missile.getDeltaMovement());
    }

    private static void assertClear(GameTestHelper helper, Vec3 from, Vec3 vehicle, float yRot) {
        AABB missile =
                EntityTypesInit.RUSTBUCKET_MISSILE.get().getDimensions().makeBoundingBox(from);
        helper.assertTrue(
                RustbucketBoxes.all(vehicle, yRot).stream().noneMatch(missile::intersects),
                "it starts inside a box, " + from.subtract(vehicle) + " at " + yRot);
    }

    private static ItemStack pod() {
        return new ItemStack(ItemInit.MISSILE_POD.get());
    }

    private static void use(ServerPlayer player, RustbucketEntity vehicle, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.interactOn(vehicle, InteractionHand.MAIN_HAND);
    }

    private static void assertNotFitted(GameTestHelper helper, RustbucketEntity vehicle,
            ServerPlayer player, String who) {
        helper.assertFalse(vehicle.hasMissilePod(), who + " fitted it");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, who + " lost the pod");
    }

    /** A wall across the way at one distance, from the floor up. */
    private static void wall(GameTestHelper helper, BlockPos feet, int ahead, int from, int to,
            int height, net.minecraft.world.level.block.Block block) {
        for (int x = from; x <= to; x++) {
            for (int y = 0; y < height; y++) {
                helper.setBlock(feet.offset(x, y, ahead), block);
            }
        }
    }
}
