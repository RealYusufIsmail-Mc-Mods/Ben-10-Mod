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
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Where a rider of a {@link RustbucketEntity} gets out. */
final class RustbucketExits {
    private static final double MAX_EXIT_DROP = 3.0;

    private RustbucketExits() {}

    /**
     * The first side with something safe to stand on, then the surface of deep water beside it,
     * then the roof. Failing those, the vehicle's own floor: its boxes don't hold whoever starts
     * inside them, so he can walk out. A spot beside it over a drop is for when blocks fill that
     * floor too.
     */
    static Vec3 find(RustbucketEntity vehicle, LivingEntity passenger) {
        int seat =
                RustbucketSeats.seatAt(vehicle.position(), vehicle.getYRot(), passenger.position());
        Vec3 drop = null;
        Vec3 water = null;
        for (Vec3 exit : RustbucketSeats.exits(vehicle.position(), vehicle.getYRot(), seat,
                passenger.getBbWidth(), passenger.getBbHeight())) {
            BlockPos base = BlockPos.containing(exit);
            // where it is a block deep he stands on the floor, as on a shore
            if (isWater(vehicle, base) && isWater(vehicle, base.below())) {
                water = water != null ? water : surfaceAt(vehicle, passenger, exit);
                continue;
            }
            Vec3 footing = footing(vehicle, passenger, exit);
            if (footing != null) {
                return footing;
            }
            if (drop == null && isClear(vehicle, passenger, exit)) {
                drop = exit;
            }
        }
        if (water != null) {
            return water;
        }
        Vec3 roof = RustbucketSeats.roof(vehicle.position(), vehicle.getYRot(), seat);
        if (isClear(vehicle, passenger, roof)) {
            return roof;
        }
        List<Vec3> inside = RustbucketSeats.inside(vehicle.position(), vehicle.getYRot(), seat);
        for (Vec3 spot : inside) {
            if (isFreeOfBlocks(vehicle, passenger, spot)) {
                return spot;
            }
        }
        return drop != null ? drop : inside.get(0);
    }

    /** Where he treads water there, or null when there is no room at the top of it. */
    @Nullable
    private static Vec3 surfaceAt(RustbucketEntity vehicle, LivingEntity passenger, Vec3 exit) {
        BlockPos top = BlockPos.containing(exit);
        while (isWater(vehicle, top.above())) {
            top = top.above();
        }
        Vec3 spot = new Vec3(exit.x,
                top.getY() + vehicle.level().getFluidState(top).getHeight(vehicle.level(), top),
                exit.z);
        return isClear(vehicle, passenger, spot) ? spot : null;
    }

    private static boolean isWater(RustbucketEntity vehicle, BlockPos pos) {
        return vehicle.level().getFluidState(pos).is(FluidTags.WATER);
    }

    /**
     * Where he would stand after getting out there, up a block or down a few, or null when that is
     * into a block, into lava or over too long a drop.
     */
    @Nullable
    private static Vec3 footing(RustbucketEntity vehicle, LivingEntity passenger, Vec3 exit) {
        for (int up = 0; up <= 1; up++) {
            Vec3 from = exit.add(0, up, 0);
            if (!isClear(vehicle, passenger, from)) {
                continue;
            }
            double fall = -(up + MAX_EXIT_DROP);
            AABB box = boxAt(passenger, from);
            Vec3 moved = Entity.collideBoundingBox(passenger, new Vec3(0, fall, 0), box,
                    vehicle.level(), List.of());
            AABB swept = box.expandTowards(moved);
            if (vehicle.touches(swept, FluidTags.LAVA)) {
                return null;
            }
            if (moved.y > fall) {
                return from.add(moved);
            }
            return vehicle.touches(swept, FluidTags.WATER) ? from : null;
        }
        return null;
    }

    private static boolean isClear(RustbucketEntity vehicle, LivingEntity passenger, Vec3 feet) {
        AABB box = boxAt(passenger, feet);
        return vehicle.level().noCollision(passenger, box) && !vehicle.touches(box, FluidTags.LAVA);
    }

    private static boolean isFreeOfBlocks(RustbucketEntity vehicle, LivingEntity passenger,
            Vec3 feet) {
        AABB box = boxAt(passenger, feet);
        return !vehicle.level().getBlockCollisions(passenger, box).iterator().hasNext()
                && !vehicle.touches(box, FluidTags.LAVA);
    }

    private static AABB boxAt(LivingEntity passenger, Vec3 feet) {
        return passenger.getBoundingBox().move(feet.subtract(passenger.position()));
    }
}
