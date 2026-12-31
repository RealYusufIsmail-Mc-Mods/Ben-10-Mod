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
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How a {@link RustbucketEntity} looks on the ground: the body leans to the plane through what is
 * under its wheels, which roll and steer. A client keeps one for each vehicle and ticks it. The
 * server ticks its own while somebody is at the wheel, for where the beam leaves from; its boxes,
 * position and seats take no notice of any of it.
 */
public final class RustbucketStance {
    /** Wheel bones, the front two first and the left of each pair first. */
    public static final List<String> WHEELS =
            List.of("wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr");
    public static final List<String> STEERED = List.of("steer_fl", "steer_fr");
    /** The one of them that the wreck clip moves. */
    public static final String WRECK_STEERED = "steer_fl";
    public static final String STEERING_WHEEL = "steering_wheel";
    public static final String MISSILE_POD = "missile_pod";
    /** The bone whose pivot is the left beam muzzle; the right one mirrors it. */
    public static final String EMITTER = "emitter_left";
    /** That muzzle: how far to the side, up and ahead of the vehicle's position. */
    public static final double EMITTER_SIDE = 19.3 / 16;
    public static final double EMITTER_HEIGHT = 28.0 / 16;
    public static final double EMITTER_AHEAD = -16.0 / 16;
    /** How much further out it is once the panels are open. */
    public static final double EMITTER_SLIDE = 1.6 / 16;

    /** Where the warheads are in the pod: how far up and ahead. */
    public static final double POD_HEIGHT = 48.8 / 16;
    public static final double POD_AHEAD = -4.5 / 16;
    /** Between the roof and a missile that starts over it. */
    private static final double LAUNCH_CLEARANCE = 0.05;

    public static final double WHEEL_RADIUS = 8.0 / 16;
    public static final double HALF_TRACK = 18.6 / 16;
    /** How far ahead of the vehicle's position each axle is. */
    public static final double FRONT_AXLE = 41.0 / 16;
    public static final double REAR_AXLE = -32.0 / 16;
    public static final float MAX_STEER = 30.0F * Mth.DEG_TO_RAD;

    /** The share of the way to its target it goes in a tick: all but there in four. */
    private static final double EASE = 0.5;
    /** Further than this in a tick is a teleport. */
    private static final double SNAP = 3.0;
    /** The highest climb in one move, out of deep water up a bank. */
    private static final double MAX_CLIMB = 2.0 + RustbucketEntity.SLACK;
    private static final double PROBE = 0.05;

    /**
     * The body's place against the level one: raised by {@code height} blocks, then tipped about
     * its base. A positive pitch lifts the nose and a positive roll the right side.
     */
    public record Pose(double height, float pitch, float roll) {

        public static final Pose LEVEL = new Pose(0.0, 0.0F, 0.0F);

        /** In the model's frame, where the right is +X and the nose is at -Z. */
        public Quaternionf rotation() {
            return new Quaternionf().rotationZ(this.roll).rotateX(this.pitch);
        }

        private Pose towards(Pose target, float share) {
            return new Pose(this.height + (target.height - this.height) * share,
                    Mth.lerp(share, this.pitch, target.pitch),
                    Mth.lerp(share, this.roll, target.roll));
        }
    }

    @Nullable
    private Vec3 position;
    private float yRot;
    private Pose previous = Pose.LEVEL;
    private Pose current = Pose.LEVEL;
    private float previousWheels;
    private float wheels;
    private float previousSteer;
    private float steer;

    /** So that the next tick takes the ground as it finds it, without easing from what it had. */
    void reset() {
        this.position = null;
        this.previous = Pose.LEVEL;
        this.current = Pose.LEVEL;
    }

    public Pose pose(float partialTick) {
        return this.previous.towards(this.current, partialTick);
    }

    /** How far the wheels have rolled, in radians, forwards being positive. */
    public float wheelAngle(float partialTick) {
        return Mth.lerp(partialTick, this.previousWheels, this.wheels);
    }

    /** The angle of the front wheels, in radians, left being positive. */
    public float steerAngle(float partialTick) {
        return Mth.lerp(partialTick, this.previousSteer, this.steer);
    }

    /** Once for each tick of the vehicle, after it has moved. */
    public void tick(RustbucketEntity vehicle) {
        Vec3 now = vehicle.position();
        float facing = vehicle.getYRot();
        Pose target = target(vehicle);
        this.previousWheels = this.wheels;
        this.previousSteer = this.steer;
        if (this.position == null || now.distanceToSqr(this.position) > SNAP * SNAP) {
            this.previous = target;
            this.current = target;
            this.steer = 0.0F;
            this.previousSteer = 0.0F;
        } else {
            // the body stays where it was drawn when the vehicle jumps up a ledge, and eases after
            double climbed = now.y - this.position.y;
            double height = this.current.height;
            if (climbed > 0.0 && climbed <= MAX_CLIMB) {
                height = Math.max(height - climbed, -MAX_CLIMB);
            }
            this.previous = this.current;
            this.current = new Pose(height, this.current.pitch, this.current.roll).towards(target,
                    (float) EASE);
            this.wheels += (float) rolled(now.subtract(this.position), facing);
            // kept small, both together, or the angle loses its precision on a long drive
            float turns = (int) (this.wheels / Mth.TWO_PI) * Mth.TWO_PI;
            this.wheels -= turns;
            this.previousWheels -= turns;
            this.steer += (float) ((steering(facing - this.yRot) - this.steer) * EASE);
        }
        this.position = now;
        this.yRot = facing;
    }

    /** How far a wheel turns, in radians, as the vehicle moves by {@code moved} facing yRot. */
    public static double rolled(Vec3 moved, float yRot) {
        Vec3 ahead = RustbucketSeats.ahead(yRot);
        return (moved.x * ahead.x + moved.z * ahead.z) / WHEEL_RADIUS;
    }

    /** The front wheels' angle for a vehicle turning by so many degrees of yaw a tick. */
    public static float steering(float turn) {
        // yaw grows to the right
        return -Mth.clamp(Mth.wrapDegrees(turn) / RustbucketDrive.TURN, -1.0F, 1.0F) * MAX_STEER;
    }

    /**
     * The pose resting on four wheels, given how far below the vehicle's base the ground under each
     * one is, from 0 to a step.
     */
    public static Pose resting(double frontLeft, double frontRight, double rearLeft,
            double rearRight) {
        double front = -(frontLeft + frontRight) / 2;
        double rear = -(rearLeft + rearRight) / 2;
        double wheelbase = FRONT_AXLE - REAR_AXLE;
        double rise = ((frontLeft + rearLeft) - (frontRight + rearRight)) / 2;
        return new Pose(rear - (front - rear) * REAR_AXLE / wheelbase,
                (float) Math.asin((front - rear) / wheelbase),
                (float) Math.asin(rise / (2 * HALF_TRACK)));
    }

    /** Level when it is afloat or in the air. */
    private static Pose target(RustbucketEntity vehicle) {
        Vec3 at = vehicle.position();
        if (RustbucketLiquid.around(vehicle.level(), vehicle.boxes(), at.y).wet(at.y)
                || !vehicle.isCarried(at, vehicle.getYRot(), 0.1)) {
            return Pose.LEVEL;
        }
        return resting(drop(vehicle, FRONT_AXLE, -HALF_TRACK),
                drop(vehicle, FRONT_AXLE, HALF_TRACK), drop(vehicle, REAR_AXLE, -HALF_TRACK),
                drop(vehicle, REAR_AXLE, HALF_TRACK));
    }

    /** How far below the base the ground under one wheel is, or 0 with none within a step. */
    private static double drop(RustbucketEntity vehicle, double forward, double right) {
        Vec3 wheel = RustbucketSeats.at(vehicle.position(), vehicle.getYRot(), forward, right);
        // from a step up, as a vehicle still on its way up a ledge has its wheels inside it
        double reach = RustbucketDrive.STEP_HEIGHT + RustbucketEntity.SLACK;
        AABB probe = new AABB(wheel.x - PROBE, wheel.y + reach, wheel.z - PROBE, wheel.x + PROBE,
                wheel.y + reach + PROBE, wheel.z + PROBE);
        double fall = -Entity.collideBoundingBox(vehicle, new Vec3(0.0, -2 * reach, 0.0), probe,
                vehicle.level(), List.of()).y;
        return fall < 2 * reach ? Mth.clamp(fall - reach, 0.0, RustbucketDrive.STEP_HEIGHT) : 0.0;
    }

    /** Where the beam is seen to leave from, with the panels open: left, right. */
    public static List<Vec3> muzzles(Vec3 vehicle, float yRot, Pose pose) {
        double side = EMITTER_SIDE + EMITTER_SLIDE;
        return List.of(leaning(vehicle, yRot, -side, EMITTER_HEIGHT, EMITTER_AHEAD, pose),
                leaning(vehicle, yRot, side, EMITTER_HEIGHT, EMITTER_AHEAD, pose));
    }

    /**
     * Where a missile starts: at the pod as the body leans, raised clear of the boxes, which stay
     * level.
     */
    public static Vec3 launch(Vec3 vehicle, float yRot, Pose pose) {
        Vec3 pod = leaning(vehicle, yRot, 0.0, POD_HEIGHT, POD_AHEAD, pose);
        double roof = vehicle.y + RustbucketBoxes.HEIGHT + LAUNCH_CLEARANCE;
        return new Vec3(pod.x, Math.max(pod.y, roof), pod.z);
    }

    /** Where a rider sits on a leaning body: his eyes go where the seat's do. */
    public static Vec3 seat(Vec3 vehicle, float yRot, int seat, float eyeHeight, Pose pose) {
        return leaning(vehicle, yRot, RustbucketSeats.side(seat), RustbucketSeats.EYE_HEIGHT,
                RustbucketSeats.row(seat), pose).add(0.0, -eyeHeight, 0.0);
    }

    /** Where a place on the level body, so far right, up and ahead, is on a leaning one. */
    private static Vec3 leaning(Vec3 vehicle, float yRot, double right, double up, double ahead,
            Pose pose) {
        Vector3f place =
                pose.rotation().transform(new Vector3f((float) right, (float) up, (float) -ahead));
        return RustbucketSeats.at(vehicle, yRot, -place.z, place.x)
            .add(0.0, place.y + pose.height, 0.0);
    }
}
