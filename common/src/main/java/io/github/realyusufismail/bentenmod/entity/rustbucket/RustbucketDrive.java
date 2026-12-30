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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * How the {@link RustbucketEntity} drives, one tick at a time, on whichever side moves it. It knows
 * nothing of the level: the vehicle collides what a step asks for.
 */
public final class RustbucketDrive {
    /** Blocks a tick. */
    public static final double CRUISE = 0.5;
    public static final double THRUST = 0.8;
    public static final double REVERSE = 0.2;
    /** In water or lava, whichever way. */
    public static final double CRAWL = CRUISE / 4;
    /** Degrees a tick, from cruising speed up. */
    public static final float TURN = 4.5F;
    /** Degrees a tick on the spot, so that it can leave a corner. */
    public static final float PIVOT = 1.5F;
    /** How high a ledge it climbs. */
    public static final double STEP_HEIGHT = 1.0;

    private static final double ACCELERATION = 0.02;
    private static final double THRUST_ACCELERATION = 0.03;
    private static final double COASTING = 0.012;
    private static final double BRAKING = 0.04;
    private static final double GRAVITY = 0.04;
    private static final double DRAG = 0.98;

    private RustbucketDrive() {}

    /** The velocity to move by, and the yaw to turn to once it has moved. */
    public record Step(Vec3 velocity, float yRot) {
        /** Where the boxes are when it stands at {@code position} after turning. */
        public List<AABB> boxes(Vec3 position) {
            return RustbucketBoxes.all(position, yRot);
        }
    }

    /**
     * @param throttle from -1, back, to 1, forwards
     * @param steer from -1, right, to 1, left, as a rider's {@code xxa} is
     * @param thrust whether the thrusters are lit, which only counts going forwards
     */
    public static Step step(Vec3 velocity, float yRot, float throttle, float steer, boolean thrust,
            boolean falls) {
        return step(velocity, yRot, throttle, steer, thrust, falls, false);
    }

    /**
     * @param wet whether it is in water or lava, where it crawls and the thrusters do nothing
     */
    public static Step step(Vec3 velocity, float yRot, float throttle, float steer, boolean thrust,
            boolean falls, boolean wet) {
        float ahead = input(throttle);
        Vec3 heading = RustbucketBoxes.heading(yRot);
        double speed = velocity.horizontalDistance();
        if (velocity.x * heading.x + velocity.z * heading.z < 0.0) {
            speed = -speed;
        }
        boolean boost = thrust && !wet;
        double target = ahead < 0.0F ? ahead * (wet ? CRAWL : REVERSE)
                : ahead * (wet ? CRAWL : boost ? THRUST : CRUISE);
        double rate;
        if (speed * ahead < 0.0) {
            rate = BRAKING;
        } else if (Math.abs(target) <= Math.abs(speed)) {
            // the water stops it far sooner than rolling would
            rate = wet ? BRAKING : COASTING;
        } else {
            rate = boost ? THRUST_ACCELERATION : ACCELERATION;
        }
        speed += Mth.clamp(target - speed, -rate, rate);
        float turn = PIVOT + (TURN - PIVOT) * (float) Math.min(Math.abs(speed) / CRUISE, 1.0);
        // kept wrapped, as the server has it, so that both sides snap it to the same heading
        return new Step(
                new Vec3(heading.x * speed, falls ? fall(velocity.y) : 0.0, heading.z * speed),
                Mth.wrapDegrees(yRot - input(steer) * turn));
    }

    /** The next vertical speed of one that is falling at {@code speed}. */
    static double fall(double speed) {
        return (speed - GRAVITY) * DRAG;
    }

    private static float input(float value) {
        return Float.isFinite(value) ? Mth.clamp(value, -1.0F, 1.0F) : 0.0F;
    }
}
