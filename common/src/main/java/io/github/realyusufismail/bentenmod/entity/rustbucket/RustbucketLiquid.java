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
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;

/**
 * The water or lava a {@link RustbucketEntity} floats in, judged by all three boxes, so that it
 * neither pops up nor drops while only part of it is over a shore. Water and lava float it alike.
 * Falling water and lava don't, or it would ride up a fall. Nothing here loads a chunk.
 */
final class RustbucketLiquid {
    /** How far under the surface it sits afloat. Flowing water and lava are never this deep. */
    static final double DRAFT = 0.8;
    /** The fastest it floats up, blocks a tick. */
    static final double RISE = 0.1;
    /** From this deep it only crawls. */
    private static final double WADE = 0.5;
    /**
     * How far above the surface a bank may be for it to drive out, which takes in one a block
     * higher than the water, whose top block stands a little short of full.
     */
    private static final double BANK = 1.2;
    /** Further up than this it rises at full speed whatever is above. */
    private static final int DEEPEST = 5;
    /** Rounding, and the last step to the surface, too short for vanilla to move an entity by. */
    private static final double SLACK = 1.0E-3;
    /** A box let this far into a wall isn't in what is behind it. */
    private static final double TOUCHING = 0.07;

    /** The height of the top of it, or negative infinity when there is none. */
    private final double surface;

    private RustbucketLiquid(double surface) {
        this.surface = surface;
    }

    /** What is under and round boxes whose base is at {@code base}. */
    static RustbucketLiquid around(Level level, List<AABB> boxes, double base) {
        double surface = Double.NEGATIVE_INFINITY;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (AABB box : boxes) {
            AABB inner = box.deflate(TOUCHING, 0.0, TOUCHING);
            for (int x = Mth.floor(inner.minX); x <= Mth.floor(inner.maxX); x++) {
                for (int z = Mth.floor(inner.minZ); z <= Mth.floor(inner.maxZ); z++) {
                    if (RustbucketEdges.isLoaded(level, x, z)) {
                        surface = Math.max(surface, top(level, pos.set(x, Mth.floor(base), z)));
                    }
                }
            }
        }
        return new RustbucketLiquid(surface);
    }

    private static double top(Level level, BlockPos.MutableBlockPos pos) {
        BlockState state = level.getBlockState(pos);
        // standing on a slab or the like, what floats it starts in the block above
        if (!buoys(state.getFluidState()) && !state.getCollisionShape(level, pos).isEmpty()) {
            pos.move(0, 1, 0);
        }
        double top = Double.NEGATIVE_INFINITY;
        FluidState fluid = level.getFluidState(pos);
        for (int up = 0; up < DEEPEST && buoys(fluid); up++) {
            int y = pos.getY();
            FluidState above = level.getFluidState(pos.move(0, 1, 0));
            top = y + (buoys(above) ? 1.0 : fluid.getOwnHeight());
            fluid = above;
        }
        return top;
    }

    private static boolean buoys(FluidState fluid) {
        return (fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA))
                && !(fluid.hasProperty(FlowingFluid.FALLING)
                        && fluid.getValue(FlowingFluid.FALLING));
    }

    /** Whether any of a fluid, falling too, is in any of the boxes. */
    static boolean touches(Level level, List<AABB> boxes, TagKey<Fluid> tag) {
        for (AABB box : boxes) {
            AABB inner = box.deflate(SLACK);
            for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(inner.minX), Mth.floor(inner.minY),
                    Mth.floor(inner.minZ), Mth.floor(inner.maxX), Mth.floor(inner.maxY),
                    Mth.floor(inner.maxZ))) {
                if (!RustbucketEdges.isLoaded(level, pos.getX(), pos.getZ())) {
                    continue;
                }
                FluidState fluid = level.getFluidState(pos);
                if (fluid.is(tag) && pos.getY() + fluid.getHeight(level, pos) > inner.minY) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Deep enough to slow it to a crawl. */
    boolean wet(double base) {
        return this.surface - base >= WADE;
    }

    /** Whether it reaches above the base at all, which is what holds it up. */
    boolean submerges(double base) {
        return this.surface > base;
    }

    /** Whether it floats as high as {@code base} here, and no higher. */
    boolean floatsAt(double base) {
        return base <= this.surface - DRAFT + SLACK;
    }

    /** Whether it is at its draft here, with nowhere to float to. */
    boolean restsAt(double base) {
        return submerges(base) && Math.abs(this.surface - DRAFT - base) <= SLACK;
    }

    /**
     * The highest ledge it gets up from {@code base}: from afloat, one a block above the water. From
     * further under it climbs no more than from afloat.
     */
    double climb(double base) {
        return this.surface - base >= DRAFT - SLACK
                ? Math.max(RustbucketDrive.STEP_HEIGHT,
                        Math.min(this.surface + BANK - base, DRAFT + BANK))
                : RustbucketDrive.STEP_HEIGHT;
    }

    /** The next vertical speed of one at {@code base} that was going at {@code speed}. */
    double vertical(double speed, double base) {
        if (!submerges(base)) {
            return RustbucketDrive.fall(speed);
        }
        double rise = this.surface - DRAFT - base;
        return rise > 0.0 ? Math.min(rise, RISE)
                : Math.max(rise, Math.min(0.0, RustbucketDrive.fall(speed)));
    }
}
