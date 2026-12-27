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

import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.worldgen.NullVoidWorldgen;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Where Techadon spawns, and rarely. In the Overworld it is a low-weight night monster of deserts
 * and badlands (the loaders add it through a biome modifier on Forge and {@code
 * BiomeModifications} on Fabric, both reading these constants). In the Null Void it is listed in
 * {@code worldgen/biome/null_void.json} with weight 1. Wrecked Plumber outposts are a Null Void
 * feature there, so the Null Void entry covers them.
 */
public final class TechadonSpawns {
    public static final List<ResourceKey<Biome>> BIOMES =
            List.of(Biomes.DESERT, Biomes.BADLANDS, Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS);
    public static final int WEIGHT = 1;
    public static final int MIN_GROUP = 1;
    public static final int MAX_GROUP = 1;

    private TechadonSpawns() {}

    /**
     * Solid ground (the ON_GROUND placement) and, in the Overworld, the same darkness rule as a
     * zombie. The Null Void is always dim, so it only needs ground and a non-peaceful difficulty.
     */
    public static boolean checkSpawnRules(EntityType<? extends Monster> type,
            ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (level.getLevel().dimension() == NullVoidWorldgen.DIMENSION) {
            return Monster.checkAnyLightMonsterSpawnRules(type, level, spawnType, pos, random);
        }
        return Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random);
    }

    /** Hands this mod's spawn placement to the loader, which registers it its own way. */
    public static void registerPlacements(OmnitrixCowSpawns.SpawnPlacementRegistrar registrar) {
        registrar.register(EntityTypesInit.TECHADON.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, TechadonSpawns::checkSpawnRules);
    }
}
