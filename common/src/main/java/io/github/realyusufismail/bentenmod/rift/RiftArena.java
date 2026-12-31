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
package io.github.realyusufismail.bentenmod.rift;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;

/**
 * The arena of the Diagon fight. It is built from code rather than worldgen so that it can be put
 * back together before every fight. All offsets are from the centre column and the floor layer.
 */
public final class RiftArena {
    public static final BlockPos CENTRE = new BlockPos(8, 64, 8);
    public static final int RADIUS = 36;
    public static final int FLOOR_Y = 63;
    /** Nothing stands above the floor this close to the centre, where the boss does. */
    public static final int CLEAR_RADIUS = 7;

    private static final int SHRINE_RADIUS = 26;
    private static final int TOWER_OFFSET = 17;
    private static final int TOWER_HALF = 3;
    private static final int ARRIVAL_DISTANCE = 33;
    private static final int ARRIVAL_HEIGHT = 3;
    private static final int OUTER_RADIUS = 44;
    private static final int DEPTH = 8;
    private static final int HEIGHT = 32;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private RiftArena() {}

    /** Everything inside this box, out to the outer ruins, is put back by {@link #build}. */
    public static BoundingBox volume(BlockPos centre) {
        int floorY = centre.getY() - 1;
        return new BoundingBox(centre.getX() - OUTER_RADIUS, floorY - DEPTH,
                centre.getZ() - OUTER_RADIUS, centre.getX() + OUTER_RADIUS, floorY + HEIGHT,
                centre.getZ() + OUTER_RADIUS);
    }

    /**
     * Builds the arena around {@code centre}, or restores it: only blocks that differ are set, and
     * entities are left alone.
     *
     * @return the number of blocks that were changed
     */
    public static int build(ServerLevel level, BlockPos centre) {
        Plan plan = plan();
        BoundingBox box = volume(centre);
        int floorY = centre.getY() - 1;
        int minY = Math.max(box.minY(), level.getMinBuildHeight());
        int maxY = Math.min(box.maxY(), level.getMaxBuildHeight() - 1);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int changed = 0;
        for (int chunkX = SectionPos.blockToSectionCoord(box.minX()); chunkX <= SectionPos
            .blockToSectionCoord(box.maxX()); chunkX++) {
            for (int chunkZ = SectionPos.blockToSectionCoord(box.minZ()); chunkZ <= SectionPos
                .blockToSectionCoord(box.maxZ()); chunkZ++) {
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                for (int x = chunk.getPos().getMinBlockX(); x <= chunk.getPos()
                    .getMaxBlockX(); x++) {
                    for (int z = chunk.getPos().getMinBlockZ(); z <= chunk.getPos()
                        .getMaxBlockZ(); z++) {
                        int dx = x - centre.getX();
                        int dz = z - centre.getZ();
                        if (dx * dx + dz * dz > OUTER_RADIUS * OUTER_RADIUS) {
                            continue;
                        }
                        for (int y = minY; y <= maxY; y++) {
                            BlockState wanted = plan.get(dx, y - floorY, dz);
                            if (chunk.getBlockState(pos.set(x, y, z)) != wanted) {
                                level.setBlock(pos, wanted, FLAGS);
                                changed++;
                            }
                        }
                    }
                }
            }
        }
        return changed;
    }

    /** Feet positions of the four shrines, north, east, south and west of the centre. */
    public static List<BlockPos> shrineSpots(BlockPos centre) {
        return Direction.Plane.HORIZONTAL.stream()
            .map(side -> centre.relative(side, SHRINE_RADIUS))
            .toList();
    }

    /** Where players land, on the platform at the south rim. */
    public static BlockPos arrival(BlockPos centre) {
        return centre.offset(0, ARRIVAL_HEIGHT, ARRIVAL_DISTANCE);
    }

    /** A feet position under the cover of each of the four towers. */
    public static List<BlockPos> shelterSpots(BlockPos centre) {
        return List.of(centre.offset(TOWER_OFFSET, 0, TOWER_OFFSET),
                centre.offset(-TOWER_OFFSET, 0, TOWER_OFFSET),
                centre.offset(-TOWER_OFFSET, 0, -TOWER_OFFSET),
                centre.offset(TOWER_OFFSET, 0, -TOWER_OFFSET));
    }

    private static Plan plan() {
        Plan plan = new Plan();
        platform(plan);
        for (int sideX = -1; sideX <= 1; sideX += 2) {
            for (int sideZ = -1; sideZ <= 1; sideZ += 2) {
                tower(plan, sideX, sideZ);
            }
        }
        arrivalPlatform(plan);
        spires(plan);
        brokenStairway(plan, 39, -7, Direction.SOUTH, 7);
        brokenStairway(plan, -40, 8, Direction.NORTH, 8);
        brokenStairway(plan, -3, -40, Direction.EAST, 9);
        brokenStairway(plan, -6, 39, Direction.WEST, 6);
        return plan;
    }

    private static void platform(Plan plan) {
        int[] undersideRadii = {RADIUS, 31, 24, 15, 6};
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                if (!inDisc(x, z, RADIUS)) {
                    continue;
                }
                plan.set(x, 0, z, floor(x, z));
                for (int depth = 1; depth <= undersideRadii.length; depth++) {
                    if (inDisc(x, z, undersideRadii[depth - 1])) {
                        plan.set(x, -depth, z, Blocks.DEEPSLATE.defaultBlockState());
                    }
                }
                // a ruined parapet: stretches of wall with gaps between them
                if (!inDisc(x, z, RADIUS - 1) && Math.floorMod(x * 3 + z * 5, 17) > 4) {
                    plan.set(x, 1, z, Blocks.DARK_PRISMARINE.defaultBlockState());
                }
            }
        }
    }

    private static BlockState floor(int x, int z) {
        if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
            return Blocks.VERDANT_FROGLIGHT.defaultBlockState();
        }
        int distance = x * x + z * z;
        boolean ring = (distance >= 49 && distance < 72) || (distance >= 380 && distance < 450);
        if (ring) {
            return Blocks.DARK_PRISMARINE.defaultBlockState();
        }
        if (distance <= 8 || Math.abs(x) <= 1 || Math.abs(z) <= 1) {
            return Blocks.PRISMARINE_BRICKS.defaultBlockState();
        }
        return worn(x, z) ? Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState()
                : Blocks.DEEPSLATE_TILES.defaultBlockState();
    }

    /**
     * A two-storey tower with open sides. The stair runs along the outer side, and both the ground
     * floor and the upper deck have a roof over them.
     */
    private static void tower(Plan plan, int sideX, int sideZ) {
        int centreX = sideX * TOWER_OFFSET;
        int centreZ = sideZ * TOWER_OFFSET;
        for (int u = -TOWER_HALF; u <= TOWER_HALF; u++) {
            for (int v = -TOWER_HALF; v <= TOWER_HALF; v++) {
                int x = centreX + sideX * u;
                int z = centreZ + sideZ * v;
                plan.set(x, 0, z, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                boolean stairwell = v == TOWER_HALF - 1 && u >= -2 && u <= 1;
                if (!stairwell) {
                    plan.set(x, 5, z, Blocks.DARK_PRISMARINE.defaultBlockState());
                }
                if (Math.abs(u) == TOWER_HALF && Math.abs(v) == TOWER_HALF) {
                    for (int y = 1; y <= 8; y++) {
                        plan.set(x, y, z, brick(x + y, z));
                    }
                }
            }
        }
        Direction up = sideX > 0 ? Direction.EAST : Direction.WEST;
        int stairZ = centreZ + sideZ * (TOWER_HALF - 1);
        for (int step = 0; step < 5; step++) {
            int x = centreX + sideX * (step - 2);
            for (int y = 1; y <= step; y++) {
                plan.set(x, y, stairZ, brick(x + y, stairZ));
            }
            plan.set(x, step + 1, stairZ, stairs(up));
        }
        roofLayer(plan, centreX, 9, centreZ, TOWER_HALF + 1);
        roofLayer(plan, centreX, 10, centreZ, 2);
        roofLayer(plan, centreX, 11, centreZ, 1);
        plan.set(centreX, 0, centreZ, Blocks.VERDANT_FROGLIGHT.defaultBlockState());
        plan.set(centreX, 5, centreZ, Blocks.VERDANT_FROGLIGHT.defaultBlockState());
        plan.set(centreX, 9, centreZ, Blocks.VERDANT_FROGLIGHT.defaultBlockState());
    }

    private static void roofLayer(Plan plan, int centreX, int y, int centreZ, int half) {
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                BlockState state = Blocks.DARK_PRISMARINE.defaultBlockState();
                if (Math.abs(x) == half && Math.abs(z) < half) {
                    state = stairs(x < 0 ? Direction.EAST : Direction.WEST);
                } else if (Math.abs(z) == half && Math.abs(x) < half) {
                    state = stairs(z < 0 ? Direction.SOUTH : Direction.NORTH);
                }
                plan.set(centreX + x, y, centreZ + z, state);
            }
        }
    }

    private static void arrivalPlatform(Plan plan) {
        int front = ARRIVAL_DISTANCE - 2;
        // deep enough for the exit gate to stand behind a Way Big on the arrival spot
        int back = ARRIVAL_DISTANCE + 4;
        for (int x = -3; x <= 3; x++) {
            for (int z = front; z <= back; z++) {
                for (int y = 1; y < ARRIVAL_HEIGHT; y++) {
                    plan.set(x, y, z, brick(x + y, z));
                }
                plan.set(x, ARRIVAL_HEIGHT, z,
                        Math.abs(x) <= 1 ? Blocks.PRISMARINE_BRICKS.defaultBlockState()
                                : Blocks.DARK_PRISMARINE.defaultBlockState());
            }
        }
        for (int step = 1; step <= ARRIVAL_HEIGHT; step++) {
            int z = front - ARRIVAL_HEIGHT - 1 + step;
            for (int x = -2; x <= 2; x++) {
                for (int y = 1; y < step; y++) {
                    plan.set(x, y, z, brick(x + y, z));
                }
                plan.set(x, step, z, stairs(Direction.SOUTH));
            }
        }
        for (int x = -3; x <= 3; x += 6) {
            plan.set(x, ARRIVAL_HEIGHT + 1, back, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
            plan.set(x, ARRIVAL_HEIGHT + 2, back, Blocks.SEA_LANTERN.defaultBlockState());
        }
    }

    private static void spires(Plan plan) {
        int[][] spires = {{38, 16, 18}, {16, 38, 11}, {-16, 38, 22}, {-38, 16, 14}, {-38, -16, 9},
                {-16, -38, 20}, {16, -38, 12}, {38, -16, 16}};
        for (int[] spire : spires) {
            int height = spire[2];
            for (int y = -DEPTH + 2; y <= height; y++) {
                for (int x = -1; x <= 1; x++) {
                    for (int z = -1; z <= 1; z++) {
                        int width = y < height / 3 ? 2 : y < height * 2 / 3 ? 1 : 0;
                        if (Math.abs(x) + Math.abs(z) <= width) {
                            plan.set(spire[0] + x, y, spire[1] + z,
                                    brick(spire[0] + x + y, spire[1] + z - y));
                        }
                    }
                }
            }
            plan.set(spire[0], height + 1, spire[1], Blocks.SEA_LANTERN.defaultBlockState());
            plan.set(spire[0], height + 2, spire[1], Blocks.DARK_PRISMARINE.defaultBlockState());
        }
    }

    /** A flight of stairs outside the rim that climbs to nothing, with a step missing. */
    private static void brokenStairway(Plan plan, int startX, int startZ, Direction up,
            int length) {
        for (int step = 0; step < length; step++) {
            if (step == length - 3) {
                continue;
            }
            for (int width = 0; width < 2; width++) {
                Direction side = up.getClockWise();
                int x = startX + up.getStepX() * step + side.getStepX() * width;
                int z = startZ + up.getStepZ() * step + side.getStepZ() * width;
                plan.set(x, step - 2, z, stairs(up));
                plan.set(x, step - 3, z, brick(x, z + step));
                if (step == 0) {
                    for (int y = -DEPTH + 2; y < step - 3; y++) {
                        plan.set(x, y, z, brick(x + y, z));
                    }
                }
            }
        }
    }

    private static boolean inDisc(int x, int z, int radius) {
        return x * x + z * z <= radius * radius + radius;
    }

    private static boolean worn(int x, int z) {
        return Math.floorMod(x * 7341 ^ z * 9127, 11) < 2;
    }

    private static BlockState brick(int x, int z) {
        return worn(x, z) ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState()
                : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    }

    private static BlockState stairs(Direction facing) {
        return Blocks.DARK_PRISMARINE_STAIRS.defaultBlockState()
            .setValue(StairBlock.FACING, facing);
    }

    /** The wanted state of every position in the volume; unset positions are air. */
    private static final class Plan {
        private static final int WIDTH = OUTER_RADIUS * 2 + 1;
        private static final int LAYERS = DEPTH + HEIGHT + 1;
        private final BlockState[] states = new BlockState[WIDTH * WIDTH * LAYERS];

        void set(int x, int y, int z, BlockState state) {
            states[index(x, y, z)] = state;
        }

        BlockState get(int x, int y, int z) {
            BlockState state = states[index(x, y, z)];
            return state == null ? Blocks.AIR.defaultBlockState() : state;
        }

        private static int index(int x, int y, int z) {
            return ((y + DEPTH) * WIDTH + x + OUTER_RADIUS) * WIDTH + z + OUTER_RADIUS;
        }
    }
}
