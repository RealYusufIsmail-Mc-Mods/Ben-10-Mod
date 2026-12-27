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
package io.github.realyusufismail.bentenmod.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;

/**
 * Spawn rule shared by the Null Void's natural spawns. Entity types without a registered spawn
 * placement may spawn in any air, and the monster spawner picks a random height from the world
 * floor up to the surface, so without this the Null Void's mobs appeared in empty space under the
 * islands.
 */
public final class NullVoidSpawns {

    /** How far above solid ground a flying mob may spawn. */
    public static final int FLYER_HEIGHT = 6;

    private NullVoidSpawns() {}

    /**
     * Whether a solid block lies within {@code maxDrop} blocks below {@code pos}: 1 for a mob that
     * stands, more for one that hovers.
     */
    public static boolean hasGroundBelow(LevelAccessor level, BlockPos pos, int maxDrop) {
        for (int drop = 1; drop <= maxDrop; drop++) {
            BlockPos below = pos.below(drop);
            if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                return true;
            }
        }
        return false;
    }
}
