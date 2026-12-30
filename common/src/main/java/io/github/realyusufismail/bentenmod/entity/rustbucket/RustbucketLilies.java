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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lily pads, which would otherwise be ledges to a {@link RustbucketEntity} afloat. It breaks them as
 * a boat does, whatever {@code mobGriefing} says. A driver's client only takes them out of its own
 * level, so that they don't stop it before the server has heard of the move.
 */
final class RustbucketLilies {
    private static final double SLACK = 1.0E-3;

    private RustbucketLilies() {}

    static void clear(Entity vehicle, List<AABB> areas) {
        Level level = vehicle.level();
        for (AABB area : areas) {
            AABB inner = area.deflate(SLACK);
            for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(inner.minX), Mth.floor(inner.minY),
                    Mth.floor(inner.minZ), Mth.floor(inner.maxX), Mth.floor(inner.maxY),
                    Mth.floor(inner.maxZ))) {
                if (!RustbucketEdges.isLoaded(level, pos.getX(), pos.getZ())
                        || !(level.getBlockState(pos).getBlock() instanceof WaterlilyBlock)) {
                    continue;
                }
                if (level.isClientSide) {
                    level.removeBlock(pos.immutable(), false);
                } else {
                    level.destroyBlock(pos.immutable(), true, vehicle);
                }
            }
        }
    }

    /** Whether a block's collision shape, where it stands in the level, is a lily pad's. */
    static boolean isLily(Level level, VoxelShape shape) {
        return level.getBlockState(BlockPos.containing(shape.bounds().getCenter()))
            .getBlock() instanceof WaterlilyBlock;
    }
}
