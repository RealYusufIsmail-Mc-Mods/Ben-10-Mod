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
package io.github.realyusufismail.bentenmod.worldgen;

import io.github.realyusufismail.bentenmod.core.init.BlockInit;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.entity.PlumberEntity;
import io.github.realyusufismail.bentenmod.mission.MissionSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * The Plumbers of the wrecked outposts. New outposts are generated with one. An outpost from before
 * Plumbers is known by its chest on a hull floor, and is given one the first time a player comes
 * near. Either way the post is written down, so it happens once and a fallen Plumber stays fallen.
 */
public final class PlumberOutposts {
    private static final int CHUNK_RADIUS = 2;
    /** Hull blocks the 15 by 15 floor under the chest must still have; it was built with more. */
    private static final int MIN_FLOOR = 120;
    /** Another chest this near is inside the same outpost, whose floor is 15 across. */
    private static final int SAME_OUTPOST_ACROSS = 14;
    private static final int SAME_OUTPOST_UP = 4;

    private PlumberOutposts() {}

    /** Puts a new Plumber beside an outpost's chest. */
    static void spawn(ServerLevel level, ServerLevelAccessor into, BlockPos chest, BlockPos spot) {
        PlumberEntity plumber = EntityTypesInit.PLUMBER.get().create(level);
        if (plumber == null) {
            return;
        }
        plumber.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.0F, 0.0F);
        plumber.setPost(chest);
        plumber.setPersistenceRequired();
        into.addFreshEntity(plumber);
    }

    /** Looks for outpost chests in the loaded chunks around a player in the Null Void. */
    public static void tick(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (!level.dimension().equals(NullVoidWorldgen.DIMENSION)) {
            return;
        }
        ChunkPos centre = player.chunkPosition();
        for (int x = -CHUNK_RADIUS; x <= CHUNK_RADIUS; x++) {
            for (int z = -CHUNK_RADIUS; z <= CHUNK_RADIUS; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(centre.x + x, centre.z + z);
                if (chunk == null) {
                    continue;
                }
                // adopting can add to the map being read
                List.copyOf(chunk.getBlockEntities().values())
                    .stream()
                    .filter(ChestBlockEntity.class::isInstance)
                    .forEach(chest -> adopt(level, chest.getBlockPos()));
            }
        }
    }

    /** Whether two chests or posts belong to one outpost. */
    public static boolean sameOutpost(BlockPos first, BlockPos second) {
        return Math.abs(first.getX() - second.getX()) <= SAME_OUTPOST_ACROSS
                && Math.abs(first.getZ() - second.getZ()) <= SAME_OUTPOST_ACROSS
                && Math.abs(first.getY() - second.getY()) <= SAME_OUTPOST_UP;
    }

    /** Gives the outpost around this chest its Plumber, if it is one and has never had one. */
    public static void adopt(ServerLevel level, BlockPos chest) {
        MissionSavedData data = MissionSavedData.get(level);
        // entities load after blocks, so wait until one already there would be seen
        if (data.hasOutpost(chest) || !isLoaded(level, chest) || !isOutpost(level, chest)) {
            return;
        }
        boolean staffed =
                !level
                    .getEntitiesOfClass(PlumberEntity.class, new AABB(chest).inflate(24),
                            plumber -> plumber.getPost() != null
                                    && sameOutpost(chest, plumber.getPost()))
                    .isEmpty();
        if (!staffed) {
            spawn(level, level, chest, PlumberEntity.standingSpot(level, chest));
        }
        data.addOutpost(chest);
    }

    /** A Plumber may have strayed into the next chunk, whose entities load on their own. */
    private static boolean isLoaded(ServerLevel level, BlockPos chest) {
        return level.isPositionEntityTicking(chest) && ChunkPos.rangeClosed(new ChunkPos(chest), 1)
            .allMatch(chunk -> level.areEntitiesLoaded(chunk.toLong()));
    }

    private static boolean isOutpost(ServerLevel level, BlockPos chest) {
        if (!level.getBlockState(chest.below()).is(BlockInit.PLUMBER_HULL.get())) {
            return false;
        }
        long floor = BlockPos.betweenClosedStream(chest.offset(-7, -1, -7), chest.offset(7, -1, 7))
            .filter(pos -> level.getBlockState(pos).is(BlockInit.PLUMBER_HULL.get()))
            .count();
        return floor >= MIN_FLOOR;
    }
}
