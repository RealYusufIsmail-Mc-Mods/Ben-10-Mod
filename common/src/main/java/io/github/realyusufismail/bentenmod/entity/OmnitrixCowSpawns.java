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
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Where Omnitrix cows spawn. Both loaders read these constants: Forge through the biome modifier
 * the data run writes, Fabric through {@code BiomeModifications}.
 */
public final class OmnitrixCowSpawns {
    /** Plains-like Overworld biomes. */
    public static final List<ResourceKey<Biome>> BIOMES =
            List.of(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW);
    public static final int WEIGHT = 4;
    public static final int MIN_GROUP = 2;
    public static final int MAX_GROUP = 3;

    private OmnitrixCowSpawns() {}

    /** Same rules as a vanilla cow: a grass block below and enough light. */
    public static boolean checkSpawnRules(EntityType<? extends Animal> type, LevelAccessor level,
            MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return Animal.checkAnimalSpawnRules(type, level, spawnType, pos, random);
    }

    /** Hands this mod's spawn placements to the loader, which registers them its own way. */
    public static void registerPlacements(SpawnPlacementRegistrar registrar) {
        registrar.register(EntityTypesInit.OMNITRIX_COW.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, OmnitrixCowSpawns::checkSpawnRules);
    }

    /** A loader's way to register a spawn placement. */
    public interface SpawnPlacementRegistrar {
        <T extends Mob> void register(EntityType<T> type, SpawnPlacements.Type placement,
                Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> predicate);
    }
}
