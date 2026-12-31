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

import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Where a client that doesn't drive a {@link RustbucketEntity} is bringing it, from the packets it
 * is sent. It knows nothing of the entity or the level.
 */
final class RustbucketFollow {
    /**
     * A turn part of the way stops short of an even share, so that it never lands exactly on a yaw
     * a packet carries, which {@link #aim} would take for a packet that doesn't turn it.
     */
    private static final float TURN_SHARE = 0.999F;

    private Vec3 position = Vec3.ZERO;
    private float yRot;
    private int steps;
    private Vec3 movement = Vec3.ZERO;

    record Pose(Vec3 position, float yRot) {
    }

    /** How a rider who takes the wheel starts off. */
    record Handover(Vec3 position, float yRot, Vec3 velocity) {
    }

    /**
     * A packet that only turns it repeats where it is now, and one that only moves it repeats which
     * way it faces now, so neither of those is somewhere new to head for.
     */
    void aim(Vec3 from, float fromYRot, Vec3 to, float toYRot, int steps) {
        if (this.steps == 0 || !to.equals(from)) {
            this.position = to;
        }
        if (this.steps == 0 || toYRot != fromYRot) {
            this.yRot = toYRot;
        }
        this.steps = steps;
    }

    /** Where it is a tick on, or null when it is where it was sent. */
    @Nullable
    Pose step(Vec3 from, float fromYRot) {
        if (this.steps <= 0) {
            this.movement = Vec3.ZERO;
            return null;
        }
        // the last step lands exactly, or rounding could leave the boxes a heading step short
        Pose next = this.steps == 1 ? new Pose(this.position, this.yRot)
                : new Pose(from.lerp(this.position, 1.0 / this.steps), Mth.wrapDegrees(fromYRot
                        + Mth.wrapDegrees(this.yRot - fromYRot) * TURN_SHARE / this.steps));
        this.steps--;
        this.movement = next.position().subtract(from);
        return next;
    }

    /**
     * Where it was heading and the speed it was going there, or null when it had arrived and stood.
     * Nothing is followed afterwards.
     */
    @Nullable
    Handover handOver(Vec3 from, float fromYRot) {
        double speed = this.movement.horizontalDistance();
        if (this.steps <= 0 && speed == 0.0) {
            return null;
        }
        double kept = speed > RustbucketDrive.THRUST ? RustbucketDrive.THRUST / speed : 1.0;
        Handover handover = new Handover(this.steps > 0 ? this.position : from,
                this.steps > 0 ? this.yRot : fromYRot,
                new Vec3(this.movement.x * kept, 0.0, this.movement.z * kept));
        this.steps = 0;
        this.movement = Vec3.ZERO;
        return handover;
    }
}
