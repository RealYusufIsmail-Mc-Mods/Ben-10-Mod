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

import static io.github.realyusufismail.bentenmod.gametest.GameTestChecks.turnInto;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.board;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.claim;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.keys;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.park;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.rider;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.told;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.wear;

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.TagsInit;
import io.github.realyusufismail.bentenmod.entity.DiagonTentacleEntity;
import io.github.realyusufismail.bentenmod.entity.PlumberEntity;
import io.github.realyusufismail.bentenmod.entity.part.HitboxPartEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketBoxes;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketStance;
import io.github.realyusufismail.bentenmod.mission.MissionService;
import io.github.realyusufismail.bentenmod.omnitrix.ClientOmnitrixState;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixPowerService;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixService;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Rustbucket's beam and ram. The vehicle faces +Z in every test, so that a spot's x is to the
 * driver's left and its z is ahead. A tick of driving is the vehicle moved on and then ticked,
 * which is what the server sees of a driver's client.
 */
public final class RustbucketWeaponTestChecks {
    private static final double TOP = 0.8;
    private static final float BEAM = 8.0F;
    private static final float RAM = 18.0F;
    /** The driver's eyes, ahead of the vehicle and to its left. */
    private static final double EYE_AHEAD = 2.4;
    private static final double EYE_LEFT = 0.6;
    /** Long enough from rest to reach the top speed the ram counts. */
    private static final int RUN_UP = 30;

    private RustbucketWeaponTestChecks() {}

    private record Gun(RustbucketEntity vehicle, ServerPlayer driver, List<Packet<?>> sent) {
    }

    public static void rustbucketBeamHitsWhereHeLooks(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        Husk left = dummy(helper, feet, spot(gun, 4.0, 10.0));
        Husk right = dummy(helper, feet, spot(gun, -4.0, 10.0));
        aim(gun.driver(), left.position().add(0.0, 1.0, 0.0));
        gun.sent().clear();
        fire(helper, gun.driver());
        assertDamage(helper, left, BEAM, "the one he looks at");
        assertDamage(helper, right, 0.0F, "the other");
        helper.assertTrue(gun.vehicle().energy() == 92.0F, "energy " + gun.vehicle().energy());
        helper.assertTrue(gun.vehicle().arePanelsOpen(), "the panels stayed shut");
        for (Vec3 muzzle : RustbucketStance.muzzles(gun.vehicle().position(),
                gun.vehicle().getYRot(), gun.vehicle().stance().pose(1.0F))) {
            helper.assertTrue(gun.sent()
                .stream()
                .anyMatch(packet -> packet instanceof ClientboundLevelParticlesPacket particles
                        && muzzle.distanceTo(new Vec3(particles.getX(), particles.getY(),
                                particles.getZ())) < 1.0E-6),
                    "no beam from " + muzzle.subtract(gun.vehicle().position()));
        }
        assertSource(helper, left, gun);
        done(helper, feet);
    }

    public static void rustbucketBeamSparesItsOwn(GameTestHelper helper) {
        BlockPos feet = range(helper);
        allowPvp(helper, true);
        Gun gun = gun(helper, feet);
        ServerPlayer beside = aboard(helper, feet, gun.vehicle(), "rvBeside");
        ServerPlayer behind = aboard(helper, feet, gun.vehicle(), "rvBehind");
        helper.assertTrue(gun.vehicle().seatOf(behind) == 2, "he doesn't sit behind the driver");

        Husk past = dummy(helper, feet, spot(gun, EYE_LEFT, -6.0));
        Vec3 target = past.position().add(0.0, 1.5, 0.0);
        helper.assertTrue(
                behind.getBoundingBox().clip(gun.driver().getEyePosition(), target).isPresent(),
                "the rider isn't in the way");
        aim(gun.driver(), target);
        fire(helper, gun.driver());
        assertDamage(helper, past, BEAM, "one behind the vehicle");
        assertUnhurt(helper, behind, "the rider behind him");

        cool(gun.vehicle());
        aim(gun.driver(), beside.getBoundingBox().getCenter());
        fire(helper, gun.driver());
        assertUnhurt(helper, beside, "the rider beside him");
        assertUnhurt(helper, gun.driver(), "the driver");
        helper.assertTrue(gun.vehicle().health() == RustbucketEntity.MAX_HEALTH,
                "it shot itself: " + gun.vehicle().health());

        Wolf wolf = GameTestChecks.pet(helper, gun.driver(), feet);
        wolf.setPos(spot(gun, -3.0, 9.0));
        Husk mate = dummy(helper, feet, spot(gun, 3.0, 9.0));
        team(helper, gun.driver(), mate);
        for (LivingEntity spared : List.of(wolf, mate)) {
            cool(gun.vehicle());
            aim(gun.driver(), spared.getBoundingBox().getCenter());
            float health = spared.getHealth();
            fire(helper, gun.driver());
            helper.assertTrue(spared.getHealth() == health, "it shot " + spared.getType());
        }

        cool(gun.vehicle());
        ServerPlayer watcher = rider(helper, "rvWatcher", feet.offset(3, 0, 0), new ArrayList<>());
        watcher.setGameMode(GameType.SPECTATOR);
        watcher.setPos(spot(gun, EYE_LEFT, 7.0).add(0.0, 1.0, 0.0));
        Husk unseen = dummy(helper, feet, spot(gun, EYE_LEFT, 10.0).add(0.0, 1.0, 0.0));
        aim(gun.driver(), gun.driver().getEyePosition().add(0.0, 0.0, 10.0));
        fire(helper, gun.driver());
        assertDamage(helper, unseen, BEAM, "one behind a spectator");
        done(helper, feet);
    }

    public static void rustbucketBeamStopsAtBlocks(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        // up against the far face of a pane seven blocks ahead
        Husk target = dummy(helper, feet, spot(gun, EYE_LEFT, 7.3725));
        aim(gun.driver(), target.position().add(0.0, 1.0, 0.0));

        row(helper, feet, 7, Blocks.STONE.defaultBlockState());
        fire(helper, gun.driver());
        assertDamage(helper, target, 0.0F, "one behind a wall");

        cool(gun.vehicle());
        row(helper, feet, 7,
                Blocks.GLASS_PANE.defaultBlockState()
                    .setValue(IronBarsBlock.EAST, true)
                    .setValue(IronBarsBlock.WEST, true));
        fire(helper, gun.driver());
        assertDamage(helper, target, 0.0F, "one against the back of a pane");

        cool(gun.vehicle());
        row(helper, feet, 7, Blocks.AIR.defaultBlockState());
        row(helper, feet, 5, Blocks.WATER.defaultBlockState());
        fire(helper, gun.driver());
        assertDamage(helper, target, BEAM, "one past water");
        row(helper, feet, 5, Blocks.AIR.defaultBlockState());
        done(helper, feet);
    }

    public static void rustbucketBeamHasARange(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        gun.driver().setYRot(0.0F);
        gun.driver().setXRot(0.0F);
        // a block up, so that a level look meets it; its near face is 0.3 short of its middle
        Husk far = dummy(helper, feet, spot(gun, EYE_LEFT, EYE_AHEAD + 39.8).add(0.0, 1.0, 0.0));
        fire(helper, gun.driver());
        assertDamage(helper, far, BEAM, "one at 39.5 blocks");

        cool(gun.vehicle());
        far.setHealth(far.getMaxHealth());
        far.invulnerableTime = 0;
        far.setPos(spot(gun, EYE_LEFT, EYE_AHEAD + 40.8).add(0.0, 1.0, 0.0));
        fire(helper, gun.driver());
        assertDamage(helper, far, 0.0F, "one at 40.5 blocks");
        done(helper, feet);
    }

    public static void rustbucketBeamIsPaced(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        Husk target = dummy(helper, feet, spot(gun, EYE_LEFT, 8.0));
        aim(gun.driver(), target.position().add(0.0, 1.0, 0.0));
        holdKey(helper, gun, target, 40);
        assertDamage(helper, target, 4 * BEAM, "forty ticks of the key");
        helper.assertTrue(vehicle.energy() == 68.0F, "energy " + vehicle.energy());

        target.setHealth(target.getMaxHealth());
        vehicle.setEnergy(20.0F);
        gun.sent().clear();
        holdKey(helper, gun, target, 40);
        assertDamage(helper, target, 2 * BEAM, "twenty energy");
        helper.assertTrue(vehicle.energy() == 4.0F, "energy " + vehicle.energy());
        long refusals = count(gun.sent(), "message.bentenmod.rustbucket_no_energy");
        helper.assertTrue(refusals == 1, refusals + " messages in a second");

        // the wait before energy comes back starts again with a shot
        rest(vehicle, 50);
        vehicle.setEnergy(50.0F);
        fire(helper, gun.driver());
        rest(vehicle, 40);
        helper.assertTrue(vehicle.energy() == 42.0F, "it came back early: " + vehicle.energy());
        rest(vehicle, 1);
        helper.assertTrue(vehicle.energy() == 42.5F, "it didn't come back: " + vehicle.energy());
        done(helper, feet);
    }

    public static void rustbucketBeamNeedsAWorkingVehicle(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        Husk target = dummy(helper, feet, spot(gun, EYE_LEFT, 8.0));
        aim(gun.driver(), target.position().add(0.0, 1.0, 0.0));
        vehicle.setHealth(0.0F);
        gun.sent().clear();
        for (int press = 0; press < 3; press++) {
            fire(helper, gun.driver());
        }
        assertDamage(helper, target, 0.0F, "a wreck's shot");
        helper.assertTrue(
                vehicle.energy() == RustbucketEntity.MAX_ENERGY && !vehicle.arePanelsOpen(),
                "a wreck spent energy or opened up");
        long refusals = count(gun.sent(), "message.bentenmod.rustbucket_wreck");
        helper.assertTrue(refusals == 1, refusals + " messages for three presses");

        vehicle.setHealth(RustbucketEntity.MAX_HEALTH);
        gun.driver().stopRiding();
        vehicle.useWeapon(gun.driver(), false);
        assertDamage(helper, target, 0.0F, "a shot with nobody at the wheel");
        helper.assertTrue(
                vehicle.energy() == RustbucketEntity.MAX_ENERGY && !vehicle.arePanelsOpen(),
                "it fired with no driver");
        done(helper, feet);
    }

    public static void rustbucketKeysAreTheDrivers(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        List<Packet<?>> sent = new ArrayList<>();
        ServerPlayer passenger = rider(helper, "rvPassenger", feet.offset(3, 0, 0), sent);
        board(helper, passenger, vehicle);
        vehicle.positionRider(passenger);
        Husk target = dummy(helper, feet, spot(gun, -EYE_LEFT, 8.0));

        aim(passenger, target.position().add(0.0, 1.0, 0.0));
        fire(helper, passenger);
        helper.assertFalse(OmnitrixService.useSecondaryPower(passenger), "a second power");
        assertDamage(helper, target, 0.0F, "a passenger's shot");
        wear(passenger);
        helper.assertTrue(turnInto(passenger, "heatblast"), "he couldn't transform");
        sent.clear();
        fire(helper, passenger);
        helper.assertTrue(told(sent, "message.bentenmod.rustbucket_no_powers"), "no message");
        helper.assertTrue(fireballs(helper, feet) == 0, "a passenger's power fired");
        helper.assertTrue(
                vehicle.energy() == RustbucketEntity.MAX_ENERGY && !vehicle.arePanelsOpen(),
                "a passenger worked the weapons");

        aim(gun.driver(), target.position().add(0.0, 1.0, 0.0));
        helper.assertFalse(OmnitrixService.useSecondaryPower(gun.driver()), "state was sent");
        assertDamage(helper, target, 0.0F, "the second key");
        helper.assertTrue(vehicle.energy() == RustbucketEntity.MAX_ENERGY, "the second key drew");
        wear(gun.driver());
        helper.assertTrue(turnInto(gun.driver(), "heatblast"), "he couldn't transform");
        vehicle.positionRider(gun.driver());
        aim(gun.driver(), target.position().add(0.0, 1.0, 0.0));
        fire(helper, gun.driver());
        assertDamage(helper, target, BEAM, "a transformed driver's shot");
        helper.assertTrue(fireballs(helper, feet) == 0, "his alien's power fired too");
        helper.assertTrue(OmnitrixPowerService.cooldownUntil(gun.driver()) == 0,
                "his power started to cool down");

        passenger.stopRiding();
        helper.assertTrue(OmnitrixService.usePower(passenger), "no power on foot");
        helper.assertTrue(fireballs(helper, feet) == 1, "no fireball on foot");
        done(helper, feet);
    }

    public static void rustbucketPowerKeysAreSentFromTheWheel(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        ServerPlayer passenger = aboard(helper, feet, gun.vehicle(), "rvPassenger");
        ServerPlayer walker = rider(helper, "rvWalker", feet.offset(3, 0, 0), new ArrayList<>());
        helper.assertTrue(ClientOmnitrixState.sendsPowerKeys(gun.driver()), "not from the wheel");
        helper.assertFalse(ClientOmnitrixState.sendsPowerKeys(passenger), "from a passenger seat");
        helper.assertFalse(ClientOmnitrixState.sendsPowerKeys(walker), "on foot, as a human");
        gun.vehicle().setHealth(0.0F);
        helper.assertTrue(ClientOmnitrixState.sendsPowerKeys(gun.driver()),
                "a wreck's driver is told nothing");
        gun.driver().stopRiding();
        helper.assertFalse(ClientOmnitrixState.sendsPowerKeys(gun.driver()), "after getting out");
        done(helper, feet);
    }

    public static void rustbucketBeamHitsALimb(GameTestHelper helper) {
        BlockPos feet = range(helper);
        DiagonTentacleEntity tentacle = tentacle(helper, feet.offset(0, 0, 14));
        helper.runAtTickTime(30, () -> {
            Gun gun = gun(helper, feet);
            List<HitboxPartEntity> parts = partsOf(helper, tentacle);
            Vec3 limb = parts.get(2).getBoundingBox().getCenter();
            helper.assertTrue(tentacle.getBoundingBox()
                .inflate(0.3)
                .clip(gun.driver().getEyePosition(), limb)
                .isEmpty(), "the limb isn't apart from its owner");
            aim(gun.driver(), limb);
            fire(helper, gun.driver());
            assertDamage(helper, tentacle, BEAM, "a hit on a limb");
            done(helper, feet);
        });
    }

    public static void rustbucketBeamAndOtherRustbuckets(GameTestHelper helper) {
        BlockPos feet = range(helper);
        allowPvp(helper, true);
        Gun gun = gun(helper, feet);
        RustbucketEntity empty = park(helper, feet.offset(0, 0, 9));
        Husk past = dummy(helper, feet, spot(gun, EYE_LEFT, 16.0));
        aim(gun.driver(), past.position().add(0.0, 1.0, 0.0));
        fire(helper, gun.driver());
        assertDamage(helper, past, BEAM, "one past an empty vehicle");
        helper.assertTrue(empty.health() == RustbucketEntity.MAX_HEALTH,
                "an empty one was hurt: " + empty.health());
        empty.discard();
        past.discard();

        cool(gun.vehicle());
        RustbucketEntity other = park(helper, feet.offset(0, 0, 14));
        ServerPlayer theirs = rider(helper, "rvTheirs", feet.offset(3, 0, 14), new ArrayList<>());
        other.setOwner(theirs.getUUID());
        board(helper, theirs, other);
        other.positionRider(theirs);
        aim(gun.driver(), theirs.getBoundingBox().getCenter());
        fire(helper, gun.driver());
        assertUnhurt(helper, theirs, "the other vehicle's rider");
        helper.assertTrue(other.health() == RustbucketEntity.MAX_HEALTH - BEAM,
                "their vehicle didn't take it: " + other.health());

        cool(gun.vehicle());
        helper.getLevel().getServer().setPvpAllowed(false);
        fire(helper, gun.driver());
        assertUnhurt(helper, theirs, "with PvP off, the rider");
        helper.assertTrue(other.health() == RustbucketEntity.MAX_HEALTH - BEAM,
                "with PvP off their vehicle was hurt: " + other.health());
        done(helper, feet);
    }

    public static void rustbucketWeaponFlagsClear(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        vehicle.setEnergy(0.0F);
        fire(helper, gun.driver());
        helper.assertFalse(vehicle.arePanelsOpen(), "a refused shot opened the panels");

        vehicle.setEnergy(RustbucketEntity.MAX_ENERGY);
        fire(helper, gun.driver());
        rest(vehicle, 39);
        helper.assertTrue(vehicle.arePanelsOpen(), "the panels shut early");
        rest(vehicle, 1);
        helper.assertFalse(vehicle.arePanelsOpen(), "the panels stayed out");

        keys(gun.driver(), 1.0F, true);
        fire(helper, gun.driver());
        rest(vehicle, 1);
        helper.assertTrue(vehicle.arePanelsOpen() && vehicle.isThrusting(), "nothing is out");
        vehicle.setHealth(0.0F);
        rest(vehicle, 1);
        helper.assertFalse(vehicle.arePanelsOpen() || vehicle.isThrusting(), "out on a wreck");
        keys(gun.driver(), 0.0F, false);

        vehicle.setHealth(RustbucketEntity.MAX_HEALTH);
        cool(vehicle);
        fire(helper, gun.driver());
        gun.driver().stopRiding();
        rest(vehicle, 1);
        helper.assertFalse(vehicle.arePanelsOpen(), "out with nobody at the wheel");

        gun.driver().startRiding(vehicle, true);
        ServerPlayer next = aboard(helper, feet, vehicle, "rvNext");
        cool(vehicle);
        fire(helper, gun.driver());
        helper.assertTrue(vehicle.arePanelsOpen(), "no shot");
        vehicle.setOwner(next.getUUID());
        rest(vehicle, 1);
        helper.assertTrue(vehicle.driver() == next, "the wheel didn't pass on");
        helper.assertFalse(vehicle.arePanelsOpen(), "the next driver got them out");
        done(helper, feet);
    }

    public static void rustbucketRamNeedsThrusters(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        keys(gun.driver(), 1.0F, false);
        drive(gun, 0.5, 20);
        Husk aside = dummy(helper, feet, spot(gun, 0.2, 40.0));
        double across = gun.vehicle().getX() + 0.2;
        ramInto(gun, aside, 0.2, 0.5);
        assertDamage(helper, aside, 0.0F, "at cruising speed");
        helper.assertTrue(aside.getX() > across + 0.5, "it wasn't pushed aside");
        // as fast as the thrusters go, but with them out
        drive(gun, TOP, 8);
        assertDamage(helper, ramNew(helper, feet, gun, TOP), 0.0F, "with the thrusters out");

        keys(gun.driver(), 1.0F, true);
        rest(gun.vehicle(), 4);
        drive(gun, 0.28, RUN_UP);
        assertDamage(helper, ramNew(helper, feet, gun, 0.28), 0.0F, "at 0.28 blocks a tick");
        drive(gun, 0.32, 8);
        assertDamage(helper, ramNew(helper, feet, gun, 0.32), RAM * 0.4F, "at 0.32 blocks a tick");
        done(helper, feet);
    }

    public static void rustbucketRamGrowsWithSpeed(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        keys(gun.driver(), 1.0F, true);
        drive(gun, 0.4, 18);
        assertDamage(helper, ramNew(helper, feet, gun, 0.4), RAM / 2, "at 0.4");
        drive(gun, 0.6, 12);
        assertDamage(helper, ramNew(helper, feet, gun, 0.6), RAM * 0.75F, "at 0.6");
        drive(gun, TOP, 12);
        Husk last = ramNew(helper, feet, gun, TOP);
        assertDamage(helper, last, RAM, "at the top speed");
        assertSource(helper, last, gun);
        // two packets in one tick and none in the next, as they arrive
        for (int pair = 0; pair < 3; pair++) {
            drive(gun, 0.0, 1);
            drive(gun, 2 * TOP, 1);
        }
        drive(gun, 0.0, 1);
        assertDamage(helper, ramNew(helper, feet, gun, 2 * TOP), RAM, "with uneven packets");
        helper.assertTrue(gun.vehicle().health() == RustbucketEntity.MAX_HEALTH,
                "ramming cost it " + gun.vehicle().health());
        done(helper, feet);
    }

    public static void rustbucketRamHitsOnceASecond(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        keys(gun.driver(), 1.0F, true);
        drive(gun, 0.4, 18);
        Husk target = dummy(helper, feet, spot(gun, 0.0, 40.0));
        for (int tick = 0; tick < 40; tick++) {
            gun.vehicle().setEnergy(RustbucketEntity.MAX_ENERGY);
            ramInto(gun, target, 0.4);
        }
        assertDamage(helper, target, RAM, "two hits of half in forty ticks");
        ramInto(gun, target, 0.4);
        assertDamage(helper, target, RAM * 1.5F, "and a third after");
        done(helper, feet);
    }

    public static void rustbucketRamOnlyGoingForwards(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        keys(gun.driver(), 1.0F, true);
        vehicle.setPos(spot(gun, 0.0, 24.0));
        rest(vehicle, 8);
        drive(gun, -TOP, 12);
        assertDamage(helper, ramNew(helper, feet, gun, -TOP), 0.0F, "backing into it");
        Husk behind = dummy(helper, feet, spot(gun, 0.0, -2.4 - TOP));
        drive(gun, -TOP, 1);
        assertDamage(helper, behind, 0.0F, "one behind, backing up");
        behind.discard();

        rest(vehicle, 4);
        drive(gun, TOP, RUN_UP);
        assertDamage(helper, ramNew(helper, feet, gun, 0.0), 0.0F, "standing still after a run");
        done(helper, feet);
    }

    /** What a client says it did is only what the server has let it move. */
    public static void rustbucketRamTakesNoClaimedSpeed(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        long[] now = {System.nanoTime()};
        vehicle.setClock(() -> now[0]);
        keys(gun.driver(), 1.0F, true);
        rest(vehicle, 1);

        Husk hopped = dummy(helper, feet, spot(gun, 0.0, 4.0 + EYE_AHEAD));
        send(helper, gun, now, 4.0);
        assertDamage(helper, hopped, 0.0F, "a hop from rest");
        hopped.discard();
        Husk jittered = dummy(helper, feet, spot(gun, 0.0, 40.0));
        for (int times = 0; times < 4; times++) {
            send(helper, gun, now, -1.6);
            jittered.setPos(spot(gun, 0.0, EYE_AHEAD + 1.6));
            send(helper, gun, now, 1.6);
        }
        assertDamage(helper, jittered, 0.0F, "jittering");
        jittered.discard();

        rest(vehicle, 4);
        for (int tick = 0; tick < RUN_UP; tick++) {
            vehicle.setEnergy(RustbucketEntity.MAX_ENERGY);
            send(helper, gun, now, TOP);
        }
        Husk target = dummy(helper, feet, spot(gun, 0.0, EYE_AHEAD + 1.9));
        send(helper, gun, now, 1.9);
        assertDamage(helper, target, RAM, "claiming more than the top speed");
        target.discard();

        // stopped after a run, it has nothing left of that run to hop with
        for (int tick = 0; tick < 8; tick++) {
            vehicle.setEnergy(RustbucketEntity.MAX_ENERGY);
            send(helper, gun, now, TOP);
        }
        rest(vehicle, 5);
        now[0] += 500_000_000L;
        Husk stopped = dummy(helper, feet, spot(gun, 0.0, EYE_AHEAD + 1.9));
        send(helper, gun, now, 1.9);
        assertDamage(helper, stopped, 0.0F, "a hop after stopping");
        stopped.discard();

        // at a run, one big step back and three short ones forward, which is still behind; the run
        // is fast enough that the step back counted as no bigger than a run would leave some of it
        for (int tick = 0; tick < 8; tick++) {
            vehicle.setEnergy(RustbucketEntity.MAX_ENERGY);
            send(helper, gun, now, 1.0);
        }
        now[0] += 500_000_000L;
        send(helper, gun, now, -4.0);
        Husk behind = dummy(helper, feet, spot(gun, 0.0, 40.0));
        for (int step = 0; step < 3; step++) {
            vehicle.setEnergy(RustbucketEntity.MAX_ENERGY);
            behind.setPos(spot(gun, 0.0, EYE_AHEAD + 1.0));
            behind.invulnerableTime = 0;
            send(helper, gun, now, 1.0);
        }
        assertDamage(helper, behind, 0.0F, "going back and forth");
        done(helper, feet);
    }

    public static void rustbucketRamSparesFriends(GameTestHelper helper) {
        BlockPos feet = range(helper);
        allowPvp(helper, false);
        Gun gun = gun(helper, feet);
        keys(gun.driver(), 1.0F, true);
        drive(gun, TOP, RUN_UP);

        Wolf wolf = GameTestChecks.pet(helper, gun.driver(), feet);
        float health = wolf.getHealth();
        ramInto(gun, wolf, TOP);
        helper.assertTrue(wolf.getHealth() == health, "it ran down his wolf");
        wolf.discard();

        Husk mate = dummy(helper, feet, spot(gun, 0.0, 40.0));
        team(helper, gun.driver(), mate);
        ramInto(gun, mate, TOP);
        assertDamage(helper, mate, 0.0F, "a team-mate");
        mate.discard();

        Boat boat = GameTestChecks.spawn(helper, EntityType.BOAT, feet.offset(5, 0, 0));
        Husk seated = dummy(helper, feet, spot(gun, 0.0, 40.0));
        helper.assertTrue(seated.startRiding(boat, true), "not in the boat");
        ramInto(gun, seated, TOP);
        assertDamage(helper, seated, 0.0F, "one who is riding");
        seated.discard();
        boat.discard();

        ServerPlayer friend = rider(helper, "rvFriend", feet.offset(5, 0, 0), new ArrayList<>());
        friend.setDeltaMovement(Vec3.ZERO);
        ramInto(gun, friend, TOP);
        assertUnhurt(helper, friend, "with PvP off, a player");
        // pushed out of the way to the side, as at a cruise, and neither forwards nor up
        Vec3 motion = friend.getDeltaMovement();
        helper.assertTrue(
                Math.abs(motion.x) > 0.0 && Math.abs(motion.x) <= 0.5 && motion.y <= 0.0
                        && Math.abs(motion.z) < 1.0E-6,
                "with PvP off he was thrown, or not pushed: " + motion);
        friend.setPos(spot(gun, 5.0, -8.0));

        helper.getLevel().getServer().setPvpAllowed(true);
        ServerPlayer foe = rider(helper, "rvFoe", feet.offset(5, 0, 0), new ArrayList<>());
        ramInto(gun, foe, TOP);
        assertDamage(helper, foe, RAM, "with PvP on, a player");
        done(helper, feet);
    }

    public static void rustbucketRamThrowsAside(GameTestHelper helper) {
        BlockPos feet = range(helper);
        allowPvp(helper, true);
        Gun gun = gun(helper, feet);
        keys(gun.driver(), 1.0F, true);
        drive(gun, TOP, RUN_UP);

        for (double side : new double[] {0.5, -0.5}) {
            Husk thrown = dummy(helper, feet, spot(gun, side, 40.0));
            ramInto(gun, thrown, side, TOP);
            Vec3 motion = thrown.getDeltaMovement();
            helper.assertTrue(motion.z > TOP && motion.x * side > 0.0 && motion.y > 0.0,
                    "not thrown ahead and aside: " + motion);
            thrown.discard();
        }

        var fixed = GameTestChecks.still(helper, EntityTypesInit.CRAB_ENTITY.get(),
                feet.offset(5, 0, -5));
        fixed.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500.0);
        fixed.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        // unshakable by its tag alone
        fixed.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0);
        fixed.setHealth(fixed.getMaxHealth());
        fixed.setPos(spot(gun, 0.0, 40.0));
        fixed.setDeltaMovement(Vec3.ZERO);
        helper.assertTrue(fixed.getType().is(TagsInit.EntityTypes.UNSHAKABLE),
                "a crab is no longer unshakable");
        Vec3 stood = spot(gun, 0.0, EYE_AHEAD + TOP);
        ramInto(gun, fixed, TOP);
        assertDamage(helper, fixed, RAM, "an unshakable one");
        helper.assertTrue(
                fixed.getDeltaMovement().equals(Vec3.ZERO)
                        && fixed.position().distanceTo(stood) < 1.0E-6,
                "it moved: " + fixed.getDeltaMovement() + " " + fixed.position().subtract(stood));
        fixed.discard();

        Husk proof = dummy(helper, feet, spot(gun, 0.0, 40.0));
        proof.setInvulnerable(true);
        proof.setDeltaMovement(Vec3.ZERO);
        ramInto(gun, proof, TOP);
        assertDamage(helper, proof, 0.0F, "an invulnerable one");
        helper.assertTrue(proof.getDeltaMovement().equals(Vec3.ZERO),
                "thrown by a hit that was turned away: " + proof.getDeltaMovement());
        proof.discard();

        ServerPlayer foe = rider(helper, "rvFoe", feet.offset(5, 0, 0), new ArrayList<>());
        ramInto(gun, foe, TOP);
        for (int tick = 0; tick < 2; tick++) {
            helper.assertTrue(foe.getDeltaMovement().z > TOP,
                    "his throw was overwritten: " + foe.getDeltaMovement());
            drive(gun, TOP, 1);
        }
        done(helper, feet);
    }

    public static void rustbucketRamCountsABossOnce(GameTestHelper helper) {
        BlockPos feet = range(helper);
        DiagonTentacleEntity tentacle = tentacle(helper, feet.offset(0, 0, 40));
        helper.runAtTickTime(30, () -> {
            Gun gun = gun(helper, feet);
            keys(gun.driver(), 1.0F, true);
            drive(gun, TOP, RUN_UP);
            tentacle.setPos(spot(gun, 0.0, EYE_AHEAD + TOP));
            tentacle.parts().tick();
            AABB front = RustbucketBoxes.box(spot(gun, 0.0, TOP), 0.0F, RustbucketBoxes.FRONT);
            long within = partsOf(helper, tentacle).stream()
                .filter(part -> part.getBoundingBox().intersects(front))
                .count();
            helper.assertTrue(within > 0, "no part is in the way");
            drive(gun, TOP, 1);
            assertDamage(helper, tentacle, RAM, "a boss with " + within + " parts in the way");
            done(helper, feet);
        });
    }

    public static void rustbucketKillsCountForTheDriver(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        BlockPos post = feet.offset(-4, 0, 0);
        PlumberEntity plumber = GameTestChecks.spawn(helper, EntityTypesInit.PLUMBER.get(), post);
        plumber.setNoAi(true);
        plumber.setPost(helper.absolutePos(post));
        var mission = BenTenMod.getModIdAndName("clear_the_landing");
        helper.assertTrue(MissionService.accept(gun.driver(), mission) == MissionService.Result.OK,
                "not accepted");

        LivingEntity shot = prey(helper, feet, spot(gun, EYE_LEFT, 8.0));
        aim(gun.driver(), shot.getBoundingBox().getCenter());
        fire(helper, gun.driver());
        helper.assertTrue(shot.isDeadOrDying(), "the beam didn't kill it");
        helper.assertTrue(MissionService.progress(gun.driver(), mission)[0] == 1,
                "the beam's kill didn't count");
        shot.discard();

        keys(gun.driver(), 1.0F, true);
        drive(gun, TOP, RUN_UP);
        LivingEntity rammed = prey(helper, feet, spot(gun, 0.0, 40.0));
        ramInto(gun, rammed, TOP);
        helper.assertTrue(rammed.isDeadOrDying(), "the ram didn't kill it");
        helper.assertTrue(MissionService.progress(gun.driver(), mission)[0] == 2,
                "the ram's kill didn't count");
        done(helper, feet);
    }

    public static void rustbucketWeaponsAreNoAlienPunch(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        Vec3 parked = gun.vehicle().position();
        wear(gun.driver());
        helper.assertTrue(turnInto(gun.driver(), "fourarms"), "he couldn't transform");
        gun.vehicle().positionRider(gun.driver());
        // Four Arms counts one punch a tick, and a fourth within a combo hits half as hard again,
        // so each of the four has a tick of its own
        helper.runAtTickTime(2, () -> {
            Husk target = dummy(helper, feet, spot(gun, EYE_LEFT, 8.0));
            aim(gun.driver(), target.position().add(0.0, 1.0, 0.0));
            fire(helper, gun.driver());
            assertDamage(helper, target, BEAM, "Four Arms' beam");
            target.discard();
        });
        for (int hit = 1; hit <= 3; hit++) {
            int number = hit;
            helper.runAtTickTime(2 + 10 * hit, () -> {
                gun.vehicle().setPos(parked);
                keys(gun.driver(), 1.0F, true);
                drive(gun, TOP, RUN_UP);
                Husk rammed = ramNew(helper, feet, gun, TOP);
                assertDamage(helper, rammed, RAM, "Four Arms' ram, hit " + number);
                rammed.discard();
            });
        }
        helper.runAtTickTime(40, () -> done(helper, feet));
    }

    public static void rustbucketBeamSparesMounts(GameTestHelper helper) {
        BlockPos feet = range(helper);
        allowPvp(helper, false);
        Gun gun = gun(helper, feet);
        ServerPlayer on = rider(helper, "rvOnHorse", feet.offset(5, 0, 0), new ArrayList<>());

        Horse theirs = mount(helper, feet, on, spot(gun, EYE_LEFT, 12.0));
        shootLow(helper, gun, theirs);
        assertUntouched(helper, theirs, "with PvP off, a player's horse");
        on.stopRiding();
        theirs.discard();

        helper.getLevel().getServer().setPvpAllowed(true);
        team(helper, gun.driver(), on);
        Horse mates = mount(helper, feet, on, spot(gun, EYE_LEFT, 12.0));
        shootLow(helper, gun, mates);
        assertUntouched(helper, mates, "a team-mate's horse");
        on.stopRiding();
        mates.discard();

        ServerPlayer foe = rider(helper, "rvFoeOnHorse", feet.offset(5, 0, 0), new ArrayList<>());
        Horse foes = mount(helper, feet, foe, spot(gun, EYE_LEFT, 12.0));
        shootLow(helper, gun, foes);
        assertDamage(helper, foes, BEAM, "an enemy's horse");
        helper.assertTrue(!foes.getDeltaMovement().equals(Vec3.ZERO), "it felt nothing");
        done(helper, feet);
    }

    public static void rustbucketRamSparesMounts(GameTestHelper helper) {
        BlockPos feet = range(helper);
        allowPvp(helper, false);
        Gun gun = gun(helper, feet);
        keys(gun.driver(), 1.0F, true);
        drive(gun, TOP, RUN_UP);
        ServerPlayer on = rider(helper, "rvOnHorse", feet.offset(5, 0, 0), new ArrayList<>());

        Horse theirs = mount(helper, feet, on, spot(gun, 0.0, 40.0));
        ramInto(gun, theirs, TOP);
        assertUntouched(helper, theirs, "with PvP off, a player's horse");
        on.stopRiding();
        theirs.discard();

        helper.getLevel().getServer().setPvpAllowed(true);
        team(helper, gun.driver(), on);
        Horse mates = mount(helper, feet, on, spot(gun, 0.0, 40.0));
        ramInto(gun, mates, TOP);
        assertUntouched(helper, mates, "a team-mate's horse");
        on.stopRiding();
        mates.discard();

        ServerPlayer foe = rider(helper, "rvFoeOnHorse", feet.offset(5, 0, 0), new ArrayList<>());
        Horse foes = mount(helper, feet, foe, spot(gun, 0.0, 40.0));
        ramInto(gun, foes, TOP);
        assertDamage(helper, foes, RAM, "an enemy's horse");
        Vec3 motion = foes.getDeltaMovement();
        helper.assertTrue(motion.z > TOP && motion.y > 0.0, "it wasn't thrown: " + motion);
        done(helper, feet);
    }

    public static void rustbucketBeamPassesSparedPlayers(GameTestHelper helper) {
        BlockPos feet = range(helper);
        allowPvp(helper, false);
        Gun gun = gun(helper, feet);
        ServerPlayer between = rider(helper, "rvBetween", feet.offset(5, 0, 0), new ArrayList<>());
        between.setPos(spot(gun, EYE_LEFT, 8.0));
        Husk behind = dummy(helper, feet, spot(gun, EYE_LEFT, 12.0));
        Vec3 chest = behind.position().add(0.0, 1.0, 0.0);
        helper.assertTrue(
                between.getBoundingBox().clip(gun.driver().getEyePosition(), chest).isPresent(),
                "he isn't in the way");
        aim(gun.driver(), chest);
        fire(helper, gun.driver());
        assertUnhurt(helper, between, "with PvP off, a player");
        assertDamage(helper, behind, BEAM, "the mob behind him");
        done(helper, feet);
    }

    public static void rustbucketRamNeedsItsRunLit(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        Vec3 parked = gun.vehicle().position();
        // as a client that drives at the top speed for nothing, and lights them to hit
        keys(gun.driver(), 1.0F, false);
        drive(gun, TOP, RUN_UP);
        keys(gun.driver(), 1.0F, true);
        // a cruise, and the one tick of the thrusters on top of it
        assertDamage(helper, ramNew(helper, feet, gun, TOP), (float) (RAM * 0.53 / TOP),
                "a run lit only at the end");

        gun.vehicle().setPos(parked);
        drive(gun, TOP, RUN_UP);
        assertDamage(helper, ramNew(helper, feet, gun, TOP), RAM, "a lit run");

        // letting go for two ticks costs what coasting does, and no more
        keys(gun.driver(), 1.0F, false);
        drive(gun, TOP - 0.012, 1);
        drive(gun, TOP - 0.024, 1);
        keys(gun.driver(), 1.0F, true);
        float dealt = lost(ramNew(helper, feet, gun, TOP - 0.012));
        helper.assertTrue(dealt >= RAM * (TOP - 0.024) / TOP - 0.01,
                "letting go cost too much: " + dealt);
        done(helper, feet);
    }

    public static void rustbucketBeamFollowsTheLeanNoseUp(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        dig(helper, gun, -2.0, 2.0, -2.5, -1.5);
        rest(gun.vehicle(), 12);
        helper.assertTrue(gun.vehicle().stance().pose(1.0F).pitch() > 0.1F, "its nose isn't up");
        assertLeaningShot(helper, feet, gun);
        done(helper, feet);
    }

    public static void rustbucketBeamFollowsTheLeanNoseDown(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        dig(helper, gun, -2.0, 2.0, 2.0, 3.0);
        rest(gun.vehicle(), 12);
        helper.assertTrue(gun.vehicle().stance().pose(1.0F).pitch() < -0.1F,
                "its nose isn't down");
        assertLeaningShot(helper, feet, gun);
        done(helper, feet);
    }

    public static void rustbucketBeamFollowsTheLeanOnItsSide(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        dig(helper, gun, 1.0, 1.3, -2.5, 3.0);
        rest(gun.vehicle(), 12);
        helper.assertTrue(gun.vehicle().stance().pose(1.0F).roll() > 0.1F, "it isn't rolled");
        assertLeaningShot(helper, feet, gun);
        done(helper, feet);
    }

    public static void rustbucketBeamFiresBesideAWall(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        RustbucketEntity vehicle = gun.vehicle();
        // its side just short of a block, which the eye of a body rolled that way goes into
        vehicle.setPos(Math.floor(vehicle.getX()) + 0.55, vehicle.getY(), vehicle.getZ());
        int wall = (int) Math.floor(vehicle.getX() + 1.45 + 0.5);
        for (int y = 0; y < 4; y++) {
            for (int z = -3; z <= 5; z++) {
                helper.getLevel()
                    .setBlockAndUpdate(BlockPos.containing(wall, vehicle.getY() + y,
                            vehicle.getZ() + z), Blocks.STONE.defaultBlockState());
            }
        }
        dig(helper, gun, 1.0, 1.3, -2.5, 3.0);
        rest(vehicle, 12);
        vehicle.positionRider(gun.driver());
        Vec3 level = gun.driver().getEyePosition();
        Vec3 leaning = leaningEye(gun);
        helper.assertTrue(level.x < wall && leaning.x > wall,
                "the eye doesn't lean into the wall: " + leaning.x + " by " + wall);

        Husk target = dummy(helper, feet, new Vec3(level.x, level.y - 1.0, level.z + 10.0));
        lookAhead(gun.driver());
        fire(helper, gun.driver());
        assertDamage(helper, target, BEAM, "beside a wall");
        done(helper, feet);
    }

    public static void rustbucketBeamLoadsNothing(GameTestHelper helper) {
        BlockPos feet = range(helper);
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
        gun.sent().clear();
        fire(helper, gun.driver());
        helper.assertTrue(vehicle.arePanelsOpen(), "no shot");
        helper.assertFalse(chunks.hasChunk(away, z), "the beam loaded a chunk");
        vehicle.setPos(home);
        done(helper, feet);
    }

    public static void rustbucketWeaponsBreakNothing(GameTestHelper helper) {
        BlockPos feet = range(helper);
        Gun gun = gun(helper, feet);
        List<BlockState> blocks = List.of(Blocks.GLASS.defaultBlockState(),
                Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true),
                Blocks.TNT.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(),
                Blocks.ICE.defaultBlockState(), Blocks.COBWEB.defaultBlockState());
        List<BlockPos> placed = new ArrayList<>();
        for (int i = 0; i < blocks.size(); i++) {
            // either side of its way, close enough to brush past
            for (int x : new int[] {-3, 3}) {
                placed.add(feet.offset(x, 0, 6 + 2 * i));
                helper.setBlock(feet.offset(x, 0, 6 + 2 * i), blocks.get(i));
            }
        }
        List<BlockState> before = states(helper, feet);
        for (BlockPos block : placed) {
            cool(gun.vehicle());
            gun.vehicle().setEnergy(RustbucketEntity.MAX_ENERGY);
            aim(gun.driver(), Vec3.atCenterOf(helper.absolutePos(block)));
            fire(helper, gun.driver());
        }
        keys(gun.driver(), 1.0F, true);
        drive(gun, TOP, RUN_UP);
        assertDamage(helper, ramNew(helper, feet, gun, TOP), RAM, "a ram past the blocks");
        rest(gun.vehicle(), 5);
        helper.assertTrue(states(helper, feet).equals(before), "a block changed");
        done(helper, feet);
    }

    private static BlockPos range(GameTestHelper helper) {
        BlockPos feet = SecondPowerTestChecks.arena(helper, 6, 12, 46, 10);
        GameTestChecks.atEnd(helper, () -> sweep(helper, feet));
        return feet;
    }

    private static void sweep(GameTestHelper helper, BlockPos feet) {
        AABB area = new AABB(helper.absolutePos(feet)).inflate(60.0, 12.0, 60.0);
        helper.getLevel()
            .getEntities((Entity) null, area, entity -> !(entity instanceof Player))
            .forEach(Entity::discard);
    }

    private static void done(GameTestHelper helper, BlockPos feet) {
        sweep(helper, feet);
        GameTestChecks.finish(helper);
    }

    /** A vehicle with its owner at the wheel. */
    private static Gun gun(GameTestHelper helper, BlockPos feet) {
        RustbucketEntity vehicle = park(helper, feet);
        List<Packet<?>> sent = new ArrayList<>();
        ServerPlayer driver = rider(helper, "rvGunner", feet.offset(5, 0, 0), sent);
        vehicle.setOwner(driver.getUUID());
        board(helper, driver, vehicle);
        vehicle.tick();
        vehicle.positionRider(driver);
        helper.assertTrue(vehicle.driver() == driver && vehicle.getYRot() == 0.0F,
                "he isn't at the wheel, facing +Z");
        return new Gun(vehicle, driver, sent);
    }

    private static ServerPlayer aboard(GameTestHelper helper, BlockPos feet,
            RustbucketEntity vehicle, String name) {
        ServerPlayer player = rider(helper, name, feet.offset(5, 0, 0), new ArrayList<>());
        board(helper, player, vehicle);
        vehicle.positionRider(player);
        return player;
    }

    private static Vec3 spot(Gun gun, double left, double ahead) {
        return gun.vehicle().position().add(left, 0.0, ahead);
    }

    /** A husk that stays put, with health to spare and no armour, so damage can be read off it. */
    private static Husk dummy(GameTestHelper helper, BlockPos feet, Vec3 at) {
        Husk husk = GameTestChecks.still(helper, EntityType.HUSK, feet.offset(5, 0, -5));
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500.0);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        husk.setHealth(husk.getMaxHealth());
        husk.setPos(at);
        return husk;
    }

    /** What the first mission counts, a breath from death. */
    private static LivingEntity prey(GameTestHelper helper, BlockPos feet, Vec3 at) {
        var prey = GameTestChecks.still(helper, EntityTypesInit.LEPIDOPTERAN.get(),
                feet.offset(5, 0, -5));
        prey.setHealth(0.5F);
        prey.setPos(at);
        return prey;
    }

    private static DiagonTentacleEntity tentacle(GameTestHelper helper, BlockPos pos) {
        DiagonTentacleEntity tentacle =
                GameTestChecks.spawn(helper, EntityTypesInit.DIAGON_TENTACLE.get(), pos);
        // no picking its own targets
        tentacle.setControlled(true);
        tentacle.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        return tentacle;
    }

    private static List<HitboxPartEntity> partsOf(GameTestHelper helper, LivingEntity owner) {
        return helper.getLevel()
            .getEntitiesOfClass(HitboxPartEntity.class, owner.getBoundingBox().inflate(16.0),
                    part -> part.owner() == owner)
            .stream()
            .sorted(java.util.Comparator.comparingInt(HitboxPartEntity::index))
            .toList();
    }

    private static void aim(ServerPlayer player, Vec3 at) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, at);
    }

    /** The first power key, as both loaders hand it on; it must never ask for state to be sent. */
    private static void fire(GameTestHelper helper, ServerPlayer player) {
        helper.assertFalse(OmnitrixService.usePower(player), "state was sent");
    }

    /** The key held, asking twice a tick, on a target that can be hurt every time. */
    private static void holdKey(GameTestHelper helper, Gun gun, LivingEntity target, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            fire(helper, gun.driver());
            target.invulnerableTime = 0;
            fire(helper, gun.driver());
            gun.vehicle().tick();
        }
    }

    private static void rest(RustbucketEntity vehicle, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            vehicle.tick();
        }
    }

    /** Past the wait between shots. */
    private static void cool(RustbucketEntity vehicle) {
        rest(vehicle, 10);
    }

    private static void drive(Gun gun, double speed, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            gun.vehicle().setEnergy(RustbucketEntity.MAX_ENERGY);
            gun.vehicle().setPos(spot(gun, 0.0, speed));
            gun.vehicle().tick();
        }
    }

    /** One tick of driving that brings the front box onto the target. */
    private static void ramInto(Gun gun, Entity target, double speed) {
        ramInto(gun, target, 0.0, speed);
    }

    private static void ramInto(Gun gun, Entity target, double left, double speed) {
        target.setPos(spot(gun, left, EYE_AHEAD + speed));
        target.invulnerableTime = 0;
        drive(gun, speed, 1);
    }

    private static Husk ramNew(GameTestHelper helper, BlockPos feet, Gun gun, double speed) {
        Husk husk = dummy(helper, feet, spot(gun, 5.0, 0.0));
        ramInto(gun, husk, speed);
        return husk;
    }

    /** A move packet from the driver's client, a tick after the last, which must be let through. */
    private static void send(GameTestHelper helper, Gun gun, long[] now, double ahead) {
        now[0] += 50_000_000L;
        Vec3 to = spot(gun, 0.0, ahead);
        claim(gun.vehicle(), gun.driver(), to, gun.vehicle().getYRot());
        helper.assertTrue(gun.vehicle().position().distanceTo(to) < 1.0E-6,
                "the server refused " + ahead);
        gun.vehicle().tick();
    }

    private static float lost(LivingEntity target) {
        return target.getMaxHealth() - target.getHealth();
    }

    private static Horse mount(GameTestHelper helper, BlockPos feet, ServerPlayer player,
            Vec3 at) {
        Horse horse = GameTestChecks.still(helper, EntityType.HORSE, feet.offset(5, 0, -5));
        horse.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500.0);
        horse.setHealth(horse.getMaxHealth());
        horse.setPos(at);
        helper.assertTrue(player.startRiding(horse, true), "he couldn't mount");
        horse.positionRider(player);
        horse.setDeltaMovement(Vec3.ZERO);
        return horse;
    }

    /** At its legs, under whoever sits on it. */
    private static void shootLow(GameTestHelper helper, Gun gun, Horse horse) {
        cool(gun.vehicle());
        aim(gun.driver(), horse.position().add(0.0, 0.2, 0.0));
        fire(helper, gun.driver());
    }

    private static void assertUntouched(GameTestHelper helper, Horse horse, String who) {
        assertUnhurt(helper, horse, who);
        helper.assertTrue(horse.getDeltaMovement().equals(Vec3.ZERO),
                who + " was thrown: " + horse.getDeltaMovement());
    }

    /** A drop of one block under part of it, in the vehicle's own blocks to its left and ahead. */
    private static void dig(GameTestHelper helper, Gun gun, double left, double toLeft,
            double ahead, double toAhead) {
        Vec3 at = gun.vehicle().position();
        for (double x = left; x <= toLeft; x += 0.1) {
            for (double z = ahead; z <= toAhead; z += 0.1) {
                BlockPos floor = BlockPos.containing(at.x + x, at.y - 0.5, at.z + z);
                helper.getLevel().setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
                helper.getLevel()
                    .setBlockAndUpdate(floor.below(), Blocks.STONE.defaultBlockState());
            }
        }
    }

    private static Vec3 leaningEye(Gun gun) {
        RustbucketEntity vehicle = gun.vehicle();
        return RustbucketStance.seat(vehicle.position(), vehicle.getYRot(),
                vehicle.seatOf(gun.driver()), 0.0F, vehicle.stance().pose(1.0F));
    }

    private static void lookAhead(ServerPlayer player) {
        player.setYRot(0.0F);
        player.setYHeadRot(0.0F);
        player.setXRot(0.0F);
    }

    /**
     * A level shot at one that the eye of the leaning body sees, and the eye of a level one looks
     * over or past.
     */
    private static void assertLeaningShot(GameTestHelper helper, BlockPos feet, Gun gun) {
        gun.vehicle().positionRider(gun.driver());
        Vec3 level = gun.driver().getEyePosition();
        Vec3 leaning = leaningEye(gun);
        helper.assertTrue(level.y - leaning.y > 0.05, "the eyes are as high: " + leaning.y);
        // a ray takes 0.3 more than the box, a husk being 1.95 high and 0.6 wide
        double aside = leaning.x - level.x;
        double height = Math.abs(aside) < 0.5 ? (level.y + leaning.y) / 2 - 2.25
                : leaning.y - 1.0;
        double x = Math.abs(aside) < 0.5 ? leaning.x : leaning.x + Math.signum(aside) * 0.2;
        Husk target = dummy(helper, feet, new Vec3(x, height, level.z + 10.0));
        lookAhead(gun.driver());
        gun.sent().clear();
        fire(helper, gun.driver());
        assertDamage(helper, target, BEAM, "the one the leaning eye sees");
        for (Vec3 muzzle : RustbucketStance.muzzles(gun.vehicle().position(),
                gun.vehicle().getYRot(), gun.vehicle().stance().pose(1.0F))) {
            helper.assertTrue(gun.sent()
                .stream()
                .anyMatch(packet -> packet instanceof ClientboundLevelParticlesPacket particles
                        && muzzle.distanceTo(new Vec3(particles.getX(), particles.getY(),
                                particles.getZ())) < 1.0E-6),
                    "no beam from the leaning muzzle");
        }
    }

    private static void assertDamage(GameTestHelper helper, LivingEntity target, float damage,
            String what) {
        float dealt = target.getMaxHealth() - target.getHealth();
        helper.assertTrue(Math.abs(dealt - damage) < 0.01F,
                what + " took " + dealt + ", not " + damage);
    }

    private static void assertUnhurt(GameTestHelper helper, LivingEntity target, String who) {
        assertDamage(helper, target, 0.0F, who);
    }

    private static void assertSource(GameTestHelper helper, LivingEntity target, Gun gun) {
        DamageSource source = target.getLastDamageSource();
        helper.assertTrue(source != null && source.is(RustbucketEntity.DAMAGE_TYPE)
                && source.getDirectEntity() == gun.vehicle() && source.getEntity() == gun.driver(),
                "the wrong source: " + source);
        helper.assertTrue(
                source.getLocalizedDeathMessage(target)
                    .getContents() instanceof TranslatableContents text
                        && text.getKey().equals("death.attack.bentenmod.rustbucket"),
                "the wrong death message");
    }

    private static long count(List<Packet<?>> sent, String key) {
        return sent.stream()
            .filter(packet -> packet instanceof ClientboundSystemChatPacket chat
                    && chat.content().getContents() instanceof TranslatableContents text
                    && text.getKey().equals(key))
            .count();
    }

    private static int fireballs(GameTestHelper helper, BlockPos feet) {
        return helper.getLevel()
            .getEntitiesOfClass(SmallFireball.class,
                    new AABB(helper.absolutePos(feet)).inflate(30.0))
            .size();
    }

    private static void allowPvp(GameTestHelper helper, boolean allowed) {
        var server = helper.getLevel().getServer();
        boolean before = server.isPvpAllowed();
        server.setPvpAllowed(allowed);
        GameTestChecks.atEnd(helper, () -> server.setPvpAllowed(before));
    }

    private static void team(GameTestHelper helper, ServerPlayer player, Entity other) {
        var scoreboard = helper.getLevel().getScoreboard();
        var team = scoreboard.addPlayerTeam("rvTeam");
        scoreboard.addPlayerToTeam(player.getScoreboardName(), team);
        scoreboard.addPlayerToTeam(other.getScoreboardName(), team);
        GameTestChecks.atEnd(helper, () -> scoreboard.removePlayerTeam(team));
    }

    /** A wall across the arena, four high. */
    private static void row(GameTestHelper helper, BlockPos feet, int ahead, BlockState state) {
        for (int x = -4; x <= 4; x++) {
            for (int y = 0; y < 4; y++) {
                helper.setBlock(feet.offset(x, y, ahead), state);
            }
        }
    }

    private static List<BlockState> states(GameTestHelper helper, BlockPos feet) {
        return BlockPos
            .betweenClosedStream(helper.absolutePos(feet.offset(-6, -1, -6)),
                    helper.absolutePos(feet.offset(6, 4, 40)))
            .map(helper.getLevel()::getBlockState)
            .toList();
    }
}
