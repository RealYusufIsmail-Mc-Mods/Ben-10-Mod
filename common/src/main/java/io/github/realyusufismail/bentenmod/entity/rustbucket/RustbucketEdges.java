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
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where a {@link RustbucketEntity} stops short of anything solid: at chunks that aren't here, at
 * the world border, and at end portals, which would take its riders out from their seats.
 */
final class RustbucketEdges {
    /** A rider's box may poke this far past the vehicle's, or under its own floor. */
    private static final double PORTAL_MARGIN = 0.1;
    private static final double SLACK = 1.0E-3;

    private RustbucketEdges() {}

    /**
     * Asks the chunk source, as a client's level says that every chunk is there.
     */
    static boolean isLoaded(Level level, int x, int z) {
        return level.getChunkSource()
            .hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
    }

    /** By column, for a box narrower than a chunk. One that only touches a chunk isn't in it. */
    static boolean isLoaded(Level level, AABB box) {
        AABB inner = box.deflate(SLACK, 0.0, SLACK);
        int minX = Mth.floor(inner.minX);
        int maxX = Mth.floor(inner.maxX);
        int minZ = Mth.floor(inner.minZ);
        int maxZ = Mth.floor(inner.maxZ);
        return isLoaded(level, minX, minZ) && isLoaded(level, minX, maxZ)
                && isLoaded(level, maxX, minZ) && isLoaded(level, maxX, maxZ);
    }

    static boolean areLoaded(Level level, List<AABB> boxes) {
        return boxes.stream().allMatch(box -> isLoaded(level, box));
    }

    /** Whether a box going from one place to another passes an edge it was on the right side of. */
    static boolean leaves(Level level, AABB from, AABB to) {
        return !isLoaded(level, to) && isLoaded(level, from)
                || isPastBorder(level, to) && !isPastBorder(level, from);
    }

    /** Where the border's own collision shape is, on whole blocks. */
    private static boolean isPastBorder(Level level, AABB box) {
        WorldBorder border = level.getWorldBorder();
        return box.minX < Math.floor(border.getMinX()) - SLACK
                || box.maxX > Math.ceil(border.getMaxX()) + SLACK
                || box.minZ < Math.floor(border.getMinZ()) - SLACK
                || box.maxZ > Math.ceil(border.getMaxZ()) + SLACK;
    }

    /** What the end portals in and next to an area are solid as, to the vehicle alone. */
    static List<VoxelShape> portals(Level level, AABB area) {
        List<VoxelShape> shapes = new ArrayList<>();
        AABB reach = area.inflate(PORTAL_MARGIN);
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(reach.minX), Mth.floor(reach.minY) - 1,
                Mth.floor(reach.minZ), Mth.floor(reach.maxX), Mth.floor(reach.maxY),
                Mth.floor(reach.maxZ))) {
            if (isLoaded(level, pos.getX(), pos.getZ())
                    && level.getBlockState(pos).is(Blocks.END_PORTAL)) {
                shapes.add(Shapes.box(pos.getX() - PORTAL_MARGIN, pos.getY(),
                        pos.getZ() - PORTAL_MARGIN, pos.getX() + 1 + PORTAL_MARGIN,
                        pos.getY() + 1 + PORTAL_MARGIN, pos.getZ() + 1 + PORTAL_MARGIN));
            }
        }
        return shapes;
    }

    static boolean touchesPortal(Level level, AABB box) {
        return portals(level, box).stream().anyMatch(shape -> shape.bounds().intersects(box));
    }
}
