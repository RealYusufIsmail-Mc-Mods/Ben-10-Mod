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
package io.github.realyusufismail.bentenmod.entity.rustbucket;

import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.Util;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a driver's client may claim of a {@link RustbucketEntity}, and what it has used up. */
final class RustbucketJudge {
    /** Degrees a tick a driver's client may turn it beyond {@link RustbucketDrive#TURN}. */
    private static final float TURN_HEADROOM = 1.0F;
    /** Blocks a tick along the ground, with room beyond {@link RustbucketDrive#THRUST}. */
    private static final double TRAVEL = 1.0;
    /** In water or lava, with the same room in proportion beyond {@link RustbucketDrive#CRAWL}. */
    private static final double WET_TRAVEL =
            RustbucketDrive.CRAWL * TRAVEL / RustbucketDrive.THRUST;
    /** What a driver who runs into water may lose of his speed a tick, a little under braking. */
    private static final double WET_COAST = 0.03;
    /** Blocks a tick the server lets it float up beyond {@link RustbucketLiquid#RISE}. */
    private static final double BUOYANT_HEADROOM = 0.02;
    /** How far a claimed height may be from where the server's own move ended. */
    private static final double HEIGHT_TOLERANCE = 0.5;

    private final RustbucketEntity vehicle;
    private final RustbucketAllowance travel = new RustbucketAllowance(TRAVEL);
    private final RustbucketAllowance rise = new RustbucketAllowance(RustbucketDrive.STEP_HEIGHT);
    private final RustbucketAllowance turning =
            new RustbucketAllowance(RustbucketDrive.TURN + TURN_HEADROOM);
    /** A rise through water or lava that nothing holds up, hardly faster than it floats. */
    private final RustbucketAllowance buoyant =
            new RustbucketAllowance(RustbucketLiquid.RISE + BUOYANT_HEADROOM);
    /** How fast along the ground the server has last let it go, which it may coast from. */
    double claimedSpeed;
    LongSupplier clock = Util::getNanos;
    /** The highest a driver's client may claim without ground within a step below. */
    double ceiling = Double.NaN;

    record Verdict(boolean refused, float heading, boolean correct) {
    }

    static final class Claim {
        final Vec3 from;
        final float yRot;
        /** What a claim vanilla then takes back may have changed. */
        double fallen;
        float health;
        boolean wreck;
        /** Whether the move to the claimed spot has been judged, so the next one puts it back. */
        boolean judged;

        Claim(Vec3 from, float yRot) {
            this.from = from;
            this.yRot = yRot;
        }
    }

    RustbucketJudge(RustbucketEntity vehicle) {
        this.vehicle = vehicle;
    }

    /** Vanilla finds it short of where the driver's client claimed, and puts that client back. */
    Vec3 withinTravel(Vec3 movement) {
        refillAllowances();
        double across = movement.horizontalDistance();
        if (isHostDriving() || this.travel.covers(across)) {
            return movement;
        }
        double share = this.travel.left() / across;
        return new Vec3(movement.x * share, movement.y, movement.z * share);
    }

    private void refillAllowances() {
        long now = this.clock.getAsLong();
        this.travel.refill(now);
        this.rise.refill(now);
        this.buoyant.refill(now);
        this.turning.refill(now);
    }

    /** The one playing his own world, whose distances vanilla doesn't judge either. */
    private boolean isHostDriving() {
        return this.vehicle.getControllingPassenger() instanceof ServerPlayer driver
                && driver.server.isSingleplayerOwner(driver.getGameProfile());
    }

    /** Spends what the claim costs unless it is refused. Moving the vehicle is left to it. */
    Verdict judge(Claim claim, Vec3 to, float yRot) {
        refillAllowances();
        if (Double.isNaN(this.ceiling)) {
            this.ceiling = claim.from.y;
        }
        double across = to.subtract(claim.from).horizontalDistance();
        double up = Math.max(0.0, to.y - claim.from.y);
        float turn = Mth.wrapDegrees(yRot - claim.yRot);
        float turned = turn;
        if (!this.turning.covers(Math.abs(turn))) {
            turned = Math.copySign((float) this.turning.left(), turn);
        }
        float heading = Mth.wrapDegrees(claim.yRot + turned);
        RustbucketLiquid setOff = RustbucketLiquid.around(this.vehicle.level(),
                RustbucketBoxes.all(claim.from, claim.yRot), claim.from.y);
        // in water or lava each block costs more, unless it is still losing the speed it came with
        double limit =
                setOff.wet(claim.from.y) ? Math.max(WET_TRAVEL, this.claimedSpeed - WET_COAST)
                        : TRAVEL;
        double cost = across * TRAVEL / limit;
        boolean supported = this.vehicle.hasFooting(to, heading);
        boolean floats = floatsUp(setOff, to, heading);
        boolean buoyed = !supported && floats && to.y > this.ceiling + RustbucketEntity.SLACK;
        // the server's own move has just ended where it is now, short of any floor or roof
        boolean refused = !isHostDriving()
                && (!this.travel.covers(cost) || !this.rise.covers(up)
                        || buoyed && !this.buoyant.covers(up))
                || Math.abs(to.y - this.vehicle.getY()) > HEIGHT_TOLERANCE
                || !supported && !floats && to.y > this.ceiling + RustbucketEntity.SLACK
                || entersBlock(claim, to, heading) || passesAnEdge(claim, to, heading)
                || this.vehicle.isBlockedByPlayer(claim.from, claim.yRot, to, heading);
        if (!refused) {
            this.travel.spend(cost);
            this.claimedSpeed = Math.min(across, limit);
            this.rise.spend(up);
            this.turning.spend(Math.abs(turned));
            if (buoyed) {
                this.buoyant.spend(up);
            }
            this.ceiling = supported || floats ? to.y : Math.min(this.ceiling, to.y);
        }
        return new Verdict(refused, heading, refused || turned != turn);
    }

    /**
     * Whether water or lava carries it as high as it claims to be: round where it set off, which
     * its client judged by, or round where it says it is.
     */
    private boolean floatsUp(RustbucketLiquid setOff, Vec3 to, float yRot) {
        return setOff.floatsAt(to.y) || RustbucketLiquid
            .around(this.vehicle.level(), RustbucketBoxes.all(to, yRot), to.y)
            .floatsAt(to.y);
    }

    /** Into an unloaded chunk or past the world border, which a client of its own stops at. */
    private boolean passesAnEdge(Claim claim, Vec3 to, float yRot) {
        List<AABB> before = RustbucketBoxes.all(claim.from, claim.yRot);
        List<AABB> after = RustbucketBoxes.all(to, yRot);
        for (int box = 0; box < after.size(); box++) {
            if (RustbucketEdges.leaves(this.vehicle.level(), before.get(box), after.get(box))) {
                return true;
            }
        }
        return false;
    }

    /** Vanilla asks this of the middle box alone, which would let the ends through a wall. */
    private boolean entersBlock(Claim claim, Vec3 to, float yRot) {
        List<AABB> before = RustbucketBoxes.all(claim.from, claim.yRot);
        List<AABB> after = RustbucketBoxes.all(to, yRot);
        for (int box = 0; box < after.size(); box++) {
            if (holdsBlock(after.get(box)) && !holdsBlock(before.get(box))) {
                return true;
            }
        }
        return false;
    }

    /** A pad is no wall: one a turn brings it into is broken once the turn is accepted. */
    private boolean holdsBlock(AABB box) {
        for (var shape : this.vehicle.level()
            .getBlockCollisions(this.vehicle, box.deflate(RustbucketEntity.TOUCHING))) {
            if (!RustbucketLilies.isLily(this.vehicle.level(), shape)) {
                return true;
            }
        }
        return false;
    }
}
