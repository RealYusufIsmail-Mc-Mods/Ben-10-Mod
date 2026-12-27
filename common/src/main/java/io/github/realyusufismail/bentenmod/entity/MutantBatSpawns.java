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
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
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
 * Where Animo's mutant bats spawn, in groups of one to three: in caves all over the overworld, and
 * at night on the surface of dark forests and old-growth taigas. The deep dark and mushroom fields
 * stay free of them, as they do of vanilla's monsters.
 *
 * <p>
 * Every overworld biome lists the bat, and {@link #livesAt} decides which spots it takes. Both
 * loaders read these constants: Forge through the biome modifier the data run writes, Fabric
 * through {@code BiomeModifications}.
 */
public final class MutantBatSpawns {
    public static final TagKey<Biome> BIOMES = BiomeTags.IS_OVERWORLD;
    private static final List<ResourceKey<Biome>> SURFACE_BIOMES = List.of(Biomes.DARK_FOREST,
            Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA);
    private static final List<ResourceKey<Biome>> AVOIDED_BIOMES =
            List.of(Biomes.DEEP_DARK, Biomes.MUSHROOM_FIELDS);
    /** Blocks below the surface that count as a cave, and not as the shade of a tree or a roof. */
    public static final int CAVE_DEPTH = 8;
    public static final int WEIGHT = 4;
    public static final int MIN_GROUP = 1;
    public static final int MAX_GROUP = 3;

    private MutantBatSpawns() {}

    /** Whether a spot this far below the surface suits the bat. */
    public static boolean livesAt(Holder<Biome> biome, int depth) {
        if (AVOIDED_BIOMES.stream().anyMatch(biome::is)) {
            return false;
        }
        return depth >= CAVE_DEPTH || SURFACE_BIOMES.stream().anyMatch(biome::is);
    }

    /** A cave or a haunted forest, and dark enough with solid ground, as for a zombie. */
    public static boolean checkSpawnRules(EntityType<? extends Monster> type,
            ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        int surface =
                level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        return livesAt(level.getBiome(pos), surface - pos.getY())
                && Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random);
    }

    /** Hands this mod's spawn placement to the loader, which registers it its own way. */
    public static void registerPlacements(OmnitrixCowSpawns.SpawnPlacementRegistrar registrar) {
        registrar.register(EntityTypesInit.MUTANT_BAT.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MutantBatSpawns::checkSpawnRules);
    }
}
