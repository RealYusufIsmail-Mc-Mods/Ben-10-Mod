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
package io.github.realyusufismail.bentenmod;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.ability.AbilityTicker;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.data.CodecJsonReloadListener;
import io.github.realyusufismail.bentenmod.entity.ForeverKnightSpawns;
import io.github.realyusufismail.bentenmod.entity.MutantBatSpawns;
import io.github.realyusufismail.bentenmod.entity.MutantFrogSpawns;
import io.github.realyusufismail.bentenmod.entity.TechadonSpawns;
import io.github.realyusufismail.bentenmod.entity.OmnitrixCowSpawns;
import io.github.realyusufismail.bentenmod.mission.MissionService;
import io.github.realyusufismail.bentenmod.omnitrix.BountyHunt;
import io.github.realyusufismail.bentenmod.omnitrix.DamageHooks;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixService;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixInteractions;
import io.github.realyusufismail.bentenmod.worldgen.ModOrePlacements;
import io.github.realyusufismail.bentenmod.worldgen.OmnitrixCrashSiteWorldgen;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.util.profiling.ProfilerFiller;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.world.level.levelgen.GenerationStep;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Fabric entry point. Game content lives in common code; this wires it to Fabric API. */
public class BenTenModFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        BenTenMod.init();
        BenTenMod.registerEntityAttributes(FabricDefaultAttributeRegistry::register);
        BenTenMod.registerSpawnPlacements(new OmnitrixCowSpawns.SpawnPlacementRegistrar() {
            @Override
            public <T extends net.minecraft.world.entity.Mob> void register(
                    net.minecraft.world.entity.EntityType<T> type,
                    net.minecraft.world.entity.SpawnPlacements.Type placement,
                    net.minecraft.world.level.levelgen.Heightmap.Types heightmap,
                    net.minecraft.world.entity.SpawnPlacements.SpawnPredicate<T> predicate) {
                net.minecraft.world.entity.SpawnPlacements.register(type, placement, heightmap,
                        predicate);
            }
        });
        BenTenMod.commonSetup();
        addOres();
        OmnitrixNetwork.register();
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            return OmnitrixInteractions.scanBlock(player,
                    world.getBlockState(hitResult.getBlockPos()));
        });
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }
            return OmnitrixInteractions.scanEntity(player, entity);
        });

        BenTenMod.reloadListeners().forEach(BenTenModFabric::registerReloadListener);
        ServerTickEvents.END_SERVER_TICK
            .register(server -> server.getPlayerList().getPlayers().forEach(player -> {
                boolean changed = OmnitrixService.tick(player, server.overworld().getGameTime());
                OmnitrixService.tickHunterSpawn(player);
                BountyHunt.tick(player);
                AbilityTicker.tick(player);
                MissionService.tick(player);
                if (changed) {
                    OmnitrixNetwork.syncTrackers(player);
                }
            }));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> OmnitrixNetwork
            .sendToPlayer(handler.player, OmnitrixService.onJoin(handler.player)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            AbilityTicker.forget(handler.player);
            io.github.realyusufismail.bentenmod.worldgen.NullVoidRescue.forget(handler.player);
            OmnitrixService.forgetTransient(handler.player);
        });
        // players are all saved before they are logged out, so riders get out first
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> server.getPlayerList()
            .getPlayers()
            .forEach(RustbucketEntity::leaveBeforeSaving));
        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            if (entity instanceof net.minecraft.server.level.ServerPlayer target) {
                OmnitrixNetwork.sendToPlayer(player, OmnitrixService.trackingSnapshot(target));
            }
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof net.minecraft.server.level.ServerPlayer player
                    && OmnitrixService.tryFailSafe(player, source)) {
                OmnitrixNetwork.sendToPlayer(player, OmnitrixService.snapshot(player));
                OmnitrixNetwork.syncTrackers(player);
                return false;
            }
            return true;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register(MissionService::onDeath);
        ServerLivingEntityEvents.ALLOW_DAMAGE
            .register((entity, source, amount) -> DamageHooks.allowsDamage(entity, source));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            OmnitrixNetwork.sendToPlayer(newPlayer, OmnitrixService.onRespawn(newPlayer, alive));
            OmnitrixNetwork.syncTrackers(newPlayer);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD
            .register((player, origin, destination) -> {
                OmnitrixService.onDimensionChange(player);
                OmnitrixNetwork.syncTrackers(player);
            });
    }

    /** Fabric needs an id on every reload listener; it wraps the shared one. */
    private static void registerReloadListener(CodecJsonReloadListener<?> listener) {
        ResourceLocation id = BenTenMod.getModIdAndName(listener.folder());
        ResourceManagerHelper.get(PackType.SERVER_DATA)
            .registerReloadListener(new IdentifiableResourceReloadListener() {
                @Override
                public ResourceLocation getFabricId() {
                    return id;
                }

                @Override
                public CompletableFuture<Void> reload(
                        PreparableReloadListener.PreparationBarrier barrier,
                        ResourceManager manager, ProfilerFiller prepareProfiler,
                        ProfilerFiller applyProfiler, Executor background, Executor game) {
                    return listener.reload(barrier, manager, prepareProfiler, applyProfiler,
                            background, game);
                }
            });
    }

    /** Same placement as the Forge biome modifiers generated by the data run. */
    private static void addOres() {
        ModOrePlacements.OVERWORLD_ORES
            .forEach(ore -> BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),
                    GenerationStep.Decoration.UNDERGROUND_ORES, ore));
        ModOrePlacements.NETHER_ORES
            .forEach(ore -> BiomeModifications.addFeature(BiomeSelectors.foundInTheNether(),
                    GenerationStep.Decoration.UNDERGROUND_ORES, ore));
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(OmnitrixCowSpawns.BIOMES),
                net.minecraft.world.entity.MobCategory.CREATURE, EntityTypesInit.OMNITRIX_COW.get(),
                OmnitrixCowSpawns.WEIGHT, OmnitrixCowSpawns.MIN_GROUP, OmnitrixCowSpawns.MAX_GROUP);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(ForeverKnightSpawns.BIOMES),
                net.minecraft.world.entity.MobCategory.MONSTER,
                EntityTypesInit.FOREVER_KNIGHT.get(), ForeverKnightSpawns.WEIGHT,
                ForeverKnightSpawns.MIN_GROUP, ForeverKnightSpawns.MAX_GROUP);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(TechadonSpawns.BIOMES),
                net.minecraft.world.entity.MobCategory.MONSTER, EntityTypesInit.TECHADON.get(),
                TechadonSpawns.WEIGHT, TechadonSpawns.MIN_GROUP, TechadonSpawns.MAX_GROUP);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(MutantFrogSpawns.BIOMES),
                net.minecraft.world.entity.MobCategory.MONSTER, EntityTypesInit.MUTANT_FROG.get(),
                MutantFrogSpawns.WEIGHT, MutantFrogSpawns.MIN_GROUP, MutantFrogSpawns.MAX_GROUP);
        BiomeModifications.addSpawn(BiomeSelectors.tag(MutantBatSpawns.BIOMES),
                net.minecraft.world.entity.MobCategory.MONSTER, EntityTypesInit.MUTANT_BAT.get(),
                MutantBatSpawns.WEIGHT, MutantBatSpawns.MIN_GROUP, MutantBatSpawns.MAX_GROUP);
        BiomeModifications.addFeature(BiomeSelectors.tag(OmnitrixCrashSiteWorldgen.BIOMES),
                GenerationStep.Decoration.SURFACE_STRUCTURES,
                OmnitrixCrashSiteWorldgen.PLACED_FEATURE);
    }
}
