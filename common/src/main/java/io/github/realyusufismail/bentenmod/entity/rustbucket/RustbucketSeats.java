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

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where riders sit in a {@link RustbucketEntity} and the spots beside it they may get out to. Two
 * seats in front and two in the middle, with the driver's on the front left.
 *
 * <p>
 * These turn with the yaw itself, and not in the steps the boxes take, or a rider's view would
 * judder in a turn.
 */
public final class RustbucketSeats {
    public static final int COUNT = 4;
    /** Kept for someone who may drive; the others take it only when every other seat is full. */
    public static final int DRIVER = 0;
    /** Every rider's eyes are this high above the vehicle's base, whatever his form. */
    public static final double EYE_HEIGHT = 2.25;
    public static final float MAX_RIDER_HEIGHT = 3.0F;
    public static final float MAX_RIDER_WIDTH = 1.7F;

    private static final double SIDE = 0.6;
    private static final double FRONT_ROW = RustbucketBoxes.SPACING;
    private static final double BACK_ROW = 0.0;
    private static final double STEP = 0.1;
    /** A collision check counts a spot that only touches the roof as inside the vehicle. */
    private static final double ROOF_GAP = 0.001;

    private RustbucketSeats() {}

    public static boolean fits(float width, float height) {
        return width <= MAX_RIDER_WIDTH && height <= MAX_RIDER_HEIGHT;
    }

    /**
     * The seat of the rider at {@code index} in the passenger list, where {@code wheel} is the
     * index of the one who has the wheel, or -1.
     */
    public static int seat(int index, int wheel) {
        if (index == wheel) {
            return DRIVER;
        }
        int others = wheel >= 0 && wheel < index ? index - 1 : index;
        return (others + 1) % COUNT;
    }

    public static Vec3 position(Vec3 vehicle, float yRot, int seat, float eyeHeight) {
        return at(vehicle, yRot, row(seat), side(seat)).add(0, EYE_HEIGHT - eyeHeight, 0);
    }

    /** The seat nearest to where a rider is, for one who is no longer in the passenger list. */
    public static int seatAt(Vec3 vehicle, float yRot, Vec3 rider) {
        Vec3 from = rider.subtract(vehicle);
        int row = from.dot(ahead(yRot)) > (FRONT_ROW + BACK_ROW) / 2 ? 0 : 2;
        return from.dot(right(yRot)) > 0 ? row + 1 : row;
    }

    /**
     * Where a rider of this size stands clear of every box, at the vehicle's base: beside his own
     * seat, beside the other side, behind and in front, in the order they are tried.
     */
    public static List<Vec3> exits(Vec3 vehicle, float yRot, int seat, float width, float height) {
        List<AABB> boxes = RustbucketBoxes.all(vehicle, yRot);
        Vec3 ahead = ahead(yRot);
        Vec3 ownSide = right(yRot).scale(Math.signum(side(seat)));
        Vec3 inside = at(vehicle, yRot, row(seat), 0);
        Vec3 aisle = at(vehicle, yRot, 0, side(seat));
        List<Vec3> exits = new ArrayList<>();
        exits.add(outside(inside, ownSide, width, height, boxes));
        exits.add(outside(inside, ownSide.scale(-1), width, height, boxes));
        exits.add(outside(aisle, ahead.scale(-1), width, height, boxes));
        exits.add(outside(aisle, ahead, width, height, boxes));
        return exits;
    }

    public static Vec3 roof(Vec3 vehicle, float yRot, int seat) {
        return at(vehicle, yRot, row(seat), side(seat)).add(0, RustbucketBoxes.HEIGHT + ROOF_GAP,
                0);
    }

    /** Spots on the vehicle's own floor, inside its boxes, his row first. */
    public static List<Vec3> inside(Vec3 vehicle, float yRot, int seat) {
        return List.of(at(vehicle, yRot, row(seat), 0),
                RustbucketBoxes.centre(vehicle, yRot, RustbucketBoxes.MIDDLE),
                RustbucketBoxes.centre(vehicle, yRot, RustbucketBoxes.FRONT),
                RustbucketBoxes.centre(vehicle, yRot, RustbucketBoxes.REAR));
    }

    private static Vec3 outside(Vec3 from, Vec3 direction, float width, float height,
            List<AABB> boxes) {
        Vec3 spot = from;
        while (touches(spot, width, height, boxes)) {
            spot = spot.add(direction.scale(STEP));
        }
        return spot.add(direction.scale(STEP));
    }

    private static boolean touches(Vec3 feet, float width, float height, List<AABB> boxes) {
        AABB rider = AABB.ofSize(feet.add(0, height / 2, 0), width, height, width);
        return boxes.stream().anyMatch(rider::intersects);
    }

    private static Vec3 at(Vec3 vehicle, float yRot, double forward, double right) {
        return vehicle.add(ahead(yRot).scale(forward)).add(right(yRot).scale(right));
    }

    private static Vec3 ahead(float yRot) {
        return Vec3.directionFromRotation(0.0F, yRot);
    }

    private static Vec3 right(float yRot) {
        Vec3 ahead = ahead(yRot);
        return new Vec3(-ahead.z, 0, ahead.x);
    }

    private static double row(int seat) {
        return seat < 2 ? FRONT_ROW : BACK_ROW;
    }

    private static double side(int seat) {
        return seat % 2 == 0 ? -SIDE : SIDE;
    }
}
