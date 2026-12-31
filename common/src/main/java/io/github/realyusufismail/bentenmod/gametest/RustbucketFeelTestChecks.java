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

import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.arena;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.board;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.done;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.keys;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.park;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.rider;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.seatedOwner;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.wear;

import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketMissileEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketNoise;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketReadout;
import io.github.realyusufismail.bentenmod.util.CameraDistance;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/**
 * GameTests for what can be decided of the Rustbucket's HUD, sounds and camera (#124) without a
 * client: what the gauges read and where they sit, when a loop should play, and how far back the
 * camera goes.
 */
public final class RustbucketFeelTestChecks {
    private RustbucketFeelTestChecks() {}

    public static void rustbucketHudReadsTheVehicle(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        discardMissilesAtEnd(helper, vehicle);
        ServerPlayer driver = seatedOwner(helper, vehicle, feet);
        vehicle.tick();
        vehicle.setOldPosAndRot();

        RustbucketReadout fresh = RustbucketReadout.of(vehicle);
        helper.assertTrue(fresh.health() == 1.0F && fresh.energy() == 1.0F && !fresh.wreck()
                && !fresh.runDry() && fresh.speed() == 0, "a new one reads " + fresh);
        helper.assertTrue(
                fresh.missile() == RustbucketReadout.Missile.NOT_FITTED && fresh.rows() == 3,
                "a missile gauge without a pod: " + fresh);
        vehicle.setHealth(50.0F);
        helper.assertTrue(RustbucketReadout.of(vehicle).health() == 0.25F, "health");
        vehicle.setOldPosAndRot();
        vehicle.setPos(vehicle.position().add(0.0, 0.0, 0.8));
        helper.assertTrue(RustbucketReadout.of(vehicle).speed() == 16,
                "on the thrusters it reads " + RustbucketReadout.of(vehicle).speed());
        vehicle.setOldPosAndRot();
        vehicle.setPos(vehicle.position().add(-0.3, 0.0, -0.4));
        helper.assertTrue(RustbucketReadout.of(vehicle).speed() == 10, "speed on a slant");
        vehicle.setOldPosAndRot();

        vehicle.setMissilePod(true);
        assertMissile(helper, vehicle, RustbucketReadout.Missile.READY, 0);
        helper.assertTrue(RustbucketReadout.of(vehicle).rows() == 4, "no missile gauge");
        vehicle.setEnergy(34.0F);
        assertMissile(helper, vehicle, RustbucketReadout.Missile.NO_ENERGY, 0);
        vehicle.setEnergy(100.0F);
        vehicle.useWeapon(driver, true);
        assertMissile(helper, vehicle, RustbucketReadout.Missile.WAITING, 5);
        tick(vehicle, 19);
        assertMissile(helper, vehicle, RustbucketReadout.Missile.WAITING, 5);
        tick(vehicle, 1);
        assertMissile(helper, vehicle, RustbucketReadout.Missile.WAITING, 4);
        tick(vehicle, 80);
        assertMissile(helper, vehicle, RustbucketReadout.Missile.READY, 0);

        // as loaded from a save or an item, part way through the wait
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("MissilePod", true);
        tag.putInt("MissileWait", 41);
        vehicle.readState(tag);
        assertMissile(helper, vehicle, RustbucketReadout.Missile.WAITING, 3);

        vehicle.setEnergy(0.0F);
        vehicle.tick();
        helper.assertTrue(RustbucketReadout.of(vehicle).runDry(), "not shown as run dry");
        vehicle.setHealth(0.0F);
        helper.assertTrue(RustbucketReadout.of(vehicle).wreck(), "a wreck isn't shown as one");
        done(helper, feet);
    }

    /**
     * Against vanilla's own places for the hotbar, the chat and the boss bars, and the mod's for
     * the Omnitrix's timer and the alien panel, at every width a window can have.
     */
    public static void rustbucketHudKeepsClear(GameTestHelper helper) {
        RustbucketReadout with =
                new RustbucketReadout(1, 1, false, false, 0, RustbucketReadout.Missile.READY, 0);
        for (int width = 320; width <= 1920; width++) {
            for (int height : new int[] {240, 270, 360, 540, 1080}) {
                RustbucketReadout.Place at = with.place(width, height);
                AABB panel = flat(at.x(), at.y(), at.x() + at.width(), at.y() + at.height());
                int middle = width / 2;
                String size = " at " + width + "x" + height;
                helper.assertTrue(at.x() >= 0 && at.y() >= 0 && at.x() + at.width() <= width
                        && at.y() + at.height() <= height, "off the screen" + size);
                // the offhand slot and the attack indicator, on either side
                assertClear(helper, panel, flat(middle - 120, height - 23, middle + 120, height),
                        "the hotbar" + size);
                assertClear(helper, panel, flat(middle + 96, height - 22, middle + 152, height),
                        "the Omnitrix's timer" + size);
                assertClear(helper, panel, flat(0, height - 130, 332, height - 40),
                        "the chat" + size);
                assertClear(helper, panel, flat(middle - 91, 0, middle + 91, height / 3 + 5),
                        "the boss bars" + size);
                assertClear(helper, panel, flat(width - 174, 4, width, 160),
                        "the alien panel" + size);
                if (width >= 427) {
                    helper.assertTrue(at.x() == middle + 154 && at.y() > height - 50,
                            "not beside the timer" + size);
                }
            }
        }
        helper.succeed();
    }

    public static void rustbucketLoopsPlayOnlyWhenDriven(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        vehicle.tick();
        assertLoops(helper, vehicle, false, false, "parked");
        ServerPlayer driver = seatedOwner(helper, vehicle, feet);
        vehicle.tick();
        assertLoops(helper, vehicle, true, false, "with a driver");
        keys(driver, 1.0F, true);
        vehicle.tick();
        assertLoops(helper, vehicle, true, true, "on the thrusters");

        // the thrusters' flag is only put right on the next tick
        driver.stopRiding();
        assertLoops(helper, vehicle, false, false, "with the driver just out");
        driver.startRiding(vehicle, true);
        vehicle.tick();
        keys(driver, 1.0F, true);
        vehicle.tick();
        assertLoops(helper, vehicle, true, true, "back at the wheel");
        vehicle.setHealth(0.0F);
        assertLoops(helper, vehicle, false, false, "as a wreck");
        vehicle.setHealth(RustbucketEntity.MAX_HEALTH);
        assertLoops(helper, vehicle, true, true, "repaired");
        // gone, as when packed or unloaded
        vehicle.discard();
        assertLoops(helper, vehicle, false, false, "gone");

        for (RustbucketNoise noise : RustbucketNoise.values()) {
            helper.assertTrue(
                    noise.volume(0.8) > noise.volume(0.4) && noise.volume(0.4) > noise.volume(0.0),
                    noise + " doesn't grow with speed");
            helper.assertTrue(noise.pitch(0.8) > noise.pitch(0.0), noise + " doesn't rise");
            helper.assertTrue(noise.volume(0.0) > 0.0F && noise.volume(5.0) <= 1.0F,
                    noise + " leaves the range of a volume");
            helper.assertTrue(noise.pitch(0.0) >= 0.5F && noise.pitch(5.0) <= 2.0F,
                    noise + " leaves the range of a pitch");
        }
        done(helper, feet);
    }

    public static void rustbucketCameraSitsBack(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer driver = seatedOwner(helper, vehicle, feet);
        ServerPlayer guest = rider(helper, "rvGuest", feet.offset(-3, 0, 0), new ArrayList<>());
        helper.assertTrue(CameraDistance.extraBehind(guest) == 0.0, "pulled back on foot");
        board(helper, guest, vehicle);
        helper.assertTrue(CameraDistance.extraBehind(driver) == 6.0
                && CameraDistance.extraBehind(guest) == 6.0, "not 6 further back aboard");
        guest.stopRiding();
        helper.assertTrue(CameraDistance.extraBehind(guest) == 0.0,
                "stayed back after getting out");
        wear(guest);
        helper.assertTrue(GameTestChecks.turnInto(guest, "waybig"), "could not transform");
        helper.assertTrue(CameraDistance.extraBehind(guest) == 10.0, "a giant's camera moved");
        done(helper, feet);
    }

    private static void assertMissile(GameTestHelper helper, RustbucketEntity vehicle,
            RustbucketReadout.Missile state, int seconds) {
        RustbucketReadout readout = RustbucketReadout.of(vehicle);
        helper.assertTrue(readout.missile() == state && readout.missileSeconds() == seconds,
                "the missile reads " + readout.missile() + " " + readout.missileSeconds()
                        + ", want " + state + " " + seconds);
    }

    private static void assertLoops(GameTestHelper helper, RustbucketEntity vehicle, boolean engine,
            boolean thrusters, String when) {
        helper.assertTrue(RustbucketNoise.ENGINE.plays(vehicle) == engine, "engine " + when);
        helper.assertTrue(RustbucketNoise.THRUSTERS.plays(vehicle) == thrusters,
                "thrusters " + when);
    }

    private static void assertClear(GameTestHelper helper, AABB panel, AABB taken, String what) {
        helper.assertFalse(panel.intersects(taken), "over " + what);
    }

    /** A patch of the screen. */
    private static AABB flat(int left, int top, int right, int bottom) {
        return new AABB(left, top, 0, right, bottom, 1);
    }

    private static void tick(RustbucketEntity vehicle, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            vehicle.tick();
        }
    }

    private static void discardMissilesAtEnd(GameTestHelper helper, RustbucketEntity vehicle) {
        AABB around = new AABB(vehicle.blockPosition()).inflate(60.0);
        GameTestChecks.atEnd(helper,
                () -> helper.getLevel()
                    .getEntitiesOfClass(RustbucketMissileEntity.class, around)
                    .forEach(RustbucketMissileEntity::discard));
    }
}
