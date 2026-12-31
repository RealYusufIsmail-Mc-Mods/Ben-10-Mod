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

import net.minecraftforge.event.server.ServerStoppingEvent;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.ability.AbilityTicker;
import io.github.realyusufismail.bentenmod.data.DataGenerators;
import io.github.realyusufismail.bentenmod.mission.MissionService;
import io.github.realyusufismail.bentenmod.omnitrix.DamageHooks;
import io.github.realyusufismail.bentenmod.omnitrix.BountyHunt;
import io.github.realyusufismail.bentenmod.omnitrix.GiantForm;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixService;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixInteractions;
import io.github.realyusufismail.bentenmod.omnitrix.AlienEyeHeight;
import io.github.realyusufismail.bentenmod.omnitrix.ClientOmnitrixState;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSnapshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import io.github.realyusufismail.bentenmod.entity.OmnitrixCowSpawns;
import io.github.realyusufismail.bentenmod.recipebook.RecipeBookTypeInit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import software.bernie.geckolib.GeckoLib;

/** Forge entry point. Game content lives in common code; this wires it to Forge's events. */
@Mod(BenTenMod.MOD_ID)
public class BenTenModForge {
    private static final UUID BLOCK_REACH_ID =
            UUID.fromString("6f0f3a52-5b3b-4c6a-9a53-1b7f6a1a2e10");
    private static final UUID ENTITY_REACH_ID =
            UUID.fromString("6f0f3a52-5b3b-4c6a-9a53-1b7f6a1a2e11");


    @SuppressWarnings("removal")
    public BenTenModForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BenTenMod.init();
        OmnitrixNetwork.register();
        RecipeBookTypeInit.init();

        bus.addListener(this::commonSetup);
        bus.addListener(this::onEntityAttributes);
        bus.addListener(this::onSpawnPlacements);
        bus.addListener(DataGenerators::gatherData);

        MinecraftForge.EVENT_BUS.addListener(this::onAddReloadListeners);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedOut);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopping);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerRespawn);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, this::onLivingDeath);
        MinecraftForge.EVENT_BUS.addListener(this::onLivingHurt);
        MinecraftForge.EVENT_BUS.addListener(this::onLivingAttack);
        MinecraftForge.EVENT_BUS.addListener(this::onProjectileImpact);
        // last, so a death that something called off is never counted
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDeathForMissions);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerChangedDimension);
        MinecraftForge.EVENT_BUS.addListener(this::onStartTracking);
        MinecraftForge.EVENT_BUS.addListener(this::onEntitySize);
        MinecraftForge.EVENT_BUS.addListener(this::onOmnitrixEntityInteractSpecific);
        MinecraftForge.EVENT_BUS.addListener(this::onOmnitrixEntityInteract);
        MinecraftForge.EVENT_BUS.addListener(this::onOmnitrixBlockInteract);
        GeckoLib.shadowInit();
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(BenTenMod::commonSetup);
    }

    private void onAddReloadListeners(AddReloadListenerEvent event) {
        BenTenMod.reloadListeners().forEach(event::addListener);
    }

    private void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            boolean transformedStateChanged = OmnitrixService.tick(player,
                    player.serverLevel().getServer().overworld().getGameTime());
            OmnitrixService.tickHunterSpawn(player);
            BountyHunt.tick(player);
            AbilityTicker.tick(player);
            MissionService.tick(player);
            updateGiantReach(player);
            if (transformedStateChanged) {
                OmnitrixNetwork.syncTrackers(player);
            }
        }
    }

    /** A giant's eyes are too high for ordinary reach to get to the ground. */
    private static void updateGiantReach(ServerPlayer player) {
        double bonus = GiantForm.reachBonus(player);
        setReachBonus(player, ForgeMod.BLOCK_REACH.get(), BLOCK_REACH_ID, bonus);
        setReachBonus(player, ForgeMod.ENTITY_REACH.get(), ENTITY_REACH_ID, bonus);
    }

    private static void setReachBonus(ServerPlayer player, Attribute attribute, UUID id,
            double bonus) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null || (instance.getModifier(id) != null) == (bonus > 0)) {
            return;
        }
        if (bonus > 0) {
            instance.addTransientModifier(new AttributeModifier(id, "Giant form reach", bonus,
                    AttributeModifier.Operation.ADDITION));
        } else {
            instance.removeModifier(id);
        }
    }

    private void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RustbucketEntity.leaveBeforeSaving(player);
            AbilityTicker.forget(player);
            io.github.realyusufismail.bentenmod.worldgen.NullVoidRescue.forget(player);
            OmnitrixService.forgetTransient(player);
        }
    }

    private void onServerStopping(ServerStoppingEvent event) {
        RustbucketEntity.leaveAllBeforeSaving(event.getServer().getPlayerList().getPlayers());
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            OmnitrixNetwork.sendToPlayer(player, OmnitrixService.onJoin(player));
        }
    }

    private void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            OmnitrixNetwork.sendToPlayer(player,
                    OmnitrixService.onRespawn(player, event.isEndConquered()));
            OmnitrixNetwork.syncTrackers(player);
        }
    }

    private void onLivingHurt(LivingHurtEvent event) {
        event
            .setAmount(DamageHooks.onHurt(event.getEntity(), event.getSource(), event.getAmount()));
        MissionService.onHurt(event.getEntity(), event.getSource());
    }

    private void onLivingAttack(LivingAttackEvent event) {
        if (!DamageHooks.allowsDamage(event.getEntity(), event.getSource(), event.getAmount())) {
            event.setCanceled(true);
        }
    }

    /**
     * Cancels the hit on what a projectile passes through. {@code setImpactResult} is newer than
     * the oldest Forge the mod accepts, and than NeoForge 1.20.1.
     */
    @SuppressWarnings("removal")
    private void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)
                || !DamageHooks.passesThrough(hit.getEntity())) {
            return;
        }
        event.setCanceled(true);
        stopShortOfBlock(event.getProjectile());
    }

    /**
     * Forge takes the projectile's whole step after a cancelled hit without looking for blocks
     * behind what it passed, so a fast one has to be held back for the next tick to meet them.
     */
    private static void stopShortOfBlock(Projectile projectile) {
        Vec3 from = projectile.position();
        Vec3 motion = projectile.getDeltaMovement();
        BlockHitResult block = projectile.level()
            .clip(new ClipContext(from, from.add(motion), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, projectile));
        if (block.getType() != HitResult.Type.MISS) {
            double room = Math.max(0, from.distanceTo(block.getLocation()) - 0.05);
            projectile.setDeltaMovement(motion.normalize().scale(room));
        }
    }

    private void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && OmnitrixService.tryFailSafe(player, event.getSource())) {
            event.setCanceled(true);
            OmnitrixNetwork.sendToPlayer(player, OmnitrixService.snapshot(player));
            OmnitrixNetwork.syncTrackers(player);
        }
    }

    private void onDeathForMissions(LivingDeathEvent event) {
        MissionService.onDeath(event.getEntity(), event.getSource());
    }

    private void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            OmnitrixService.onDimensionChange(player);
            OmnitrixNetwork.syncTrackers(player);
        }
    }

    private void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer tracker
                && event.getTarget() instanceof ServerPlayer target) {
            OmnitrixNetwork.sendToPlayer(tracker, OmnitrixService.trackingSnapshot(target));
        }
    }

    private void onOmnitrixEntityInteract(
            net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        InteractionResult result =
                OmnitrixInteractions.scanEntity(event.getEntity(), event.getTarget());
        if (result.consumesAction()) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private void onOmnitrixEntityInteractSpecific(
            net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        InteractionResult result =
                OmnitrixInteractions.scanEntity(event.getEntity(), event.getTarget());
        if (result.consumesAction()) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private void onOmnitrixBlockInteract(
            net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        InteractionResult result = OmnitrixInteractions.scanBlock(event.getEntity(),
                event.getLevel().getBlockState(event.getPos()));
        if (result.consumesAction()) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private void onEntityAttributes(EntityAttributeCreationEvent event) {
        BenTenMod.registerEntityAttributes(event::put);
    }

    private void onSpawnPlacements(SpawnPlacementRegisterEvent event) {
        BenTenMod.registerSpawnPlacements(new OmnitrixCowSpawns.SpawnPlacementRegistrar() {
            @Override
            public <T extends Mob> void register(EntityType<T> type, SpawnPlacements.Type placement,
                    Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> predicate) {
                event.register(type, placement, heightmap, predicate,
                        SpawnPlacementRegisterEvent.Operation.REPLACE);
            }
        });
    }

    private void onEntitySize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        float width;
        float height;
        if (player instanceof ServerPlayer serverPlayer) {
            var definition = OmnitrixService.activeDefinition(serverPlayer).orElse(null);
            if (definition == null) {
                return;
            }
            width = definition.width();
            height = definition.height();
        } else {
            OmnitrixSnapshot snapshot = ClientOmnitrixState.get(player.getUUID());
            if (snapshot == null || snapshot.currentAlien() == null || snapshot.width() <= 0
                    || snapshot.height() <= 0) {
                return;
            }
            width = snapshot.width();
            height = snapshot.height();
        }
        event.setNewSize(EntityDimensions.scalable(width, height), true);
        event.setNewEyeHeight(AlienEyeHeight.forPose(height, event.getPose()));
    }
}
