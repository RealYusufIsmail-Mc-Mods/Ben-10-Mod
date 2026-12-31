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
package io.github.realyusufismail.bentenmod.client;

import io.github.realyusufismail.bentenmod.client.rustbucket.RustbucketInventoryKey;
import io.github.realyusufismail.bentenmod.core.init.BlockInit;
import net.minecraft.client.renderer.RenderType;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import io.github.realyusufismail.bentenmod.client.renderer.PlumberRenderer;
import io.github.realyusufismail.bentenmod.client.screen.MissionScreen;
import io.github.realyusufismail.bentenmod.client.renderer.KraabRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.VilgaxDroneRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.VilgaxRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.DiagonRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.RustbucketRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.DiagonTentacleRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.DittoCloneRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.NullVoidPrisonerRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.NullGuardianRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.LepidopterranRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.ForeverKnightRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.MutantBatRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.MutantFrogRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.FlightRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.SixSixRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.TechadonRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.OmnitrixCowRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.PrisonWardenRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.ZsSkayrRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.EnergyBoltRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.EsotericaRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.HeartShrineRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.LucubraRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.NullVoidPortalRenderer;
import io.github.realyusufismail.bentenmod.client.renderer.RiftPortalRenderer;
import io.github.realyusufismail.bentenmod.client.alien.AlienPlayerReplacementRenderer;
import io.github.realyusufismail.bentenmod.client.alien.FourArmsActions;
import io.github.realyusufismail.bentenmod.client.alien.OmnitrixTransformationEffect;
import io.github.realyusufismail.bentenmod.client.alien.ScreenShake;
import io.github.realyusufismail.bentenmod.client.OmnitrixWristLayer;
import io.github.realyusufismail.bentenmod.OmnitrixNetwork;
import io.github.realyusufismail.bentenmod.client.omnitrix.AlienPanelHud;
import io.github.realyusufismail.bentenmod.client.omnitrix.DialAccess;
import io.github.realyusufismail.bentenmod.client.omnitrix.OmnitrixDialScreen;
import io.github.realyusufismail.bentenmod.client.omnitrix.OmnitrixGuideScreen;
import io.github.realyusufismail.bentenmod.client.omnitrix.PortalTravelEffect;
import io.github.realyusufismail.bentenmod.client.screen.OmnitrixCrafterScreen;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.MenuTypeInit;
import io.github.realyusufismail.bentenmod.core.item.ModSpawnEggItem;
import io.github.realyusufismail.bentenmod.entity.DiagonAttacks;
import io.github.realyusufismail.bentenmod.entity.DiagonEntity;
import io.github.realyusufismail.bentenmod.entity.DiagonTentacleEntity;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixFlash;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixHud;
import io.github.realyusufismail.bentenmod.omnitrix.ClientOmnitrixState;
import io.github.realyusufismail.bentenmod.omnitrix.PowerKeyRepeat;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixClientHooks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import io.github.realyusufismail.bentenmod.client.omnitrix.TransformCutInView;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.network.FriendlyByteBuf;
import org.lwjgl.glfw.GLFW;

/** Fabric client registration: screens, entity renderers, model layers and item colours. */
public class BenTenModFabricClient implements ClientModInitializer {
    private static final PowerKeyRepeat POWER_REPEAT = new PowerKeyRepeat();
    private static final PowerKeyRepeat SECONDARY_POWER_REPEAT = new PowerKeyRepeat();
    private static final KeyMapping OPEN_OMNITRIX = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.bentenmod.omnitrix", GLFW.GLFW_KEY_G, "key.categories.bentenmod"));
    private static final KeyMapping USE_ALIEN_POWER =
            KeyBindingHelper.registerKeyBinding(new KeyMapping("key.bentenmod.use_alien_power",
                    GLFW.GLFW_KEY_V, "key.categories.bentenmod"));
    private static final KeyMapping USE_ALIEN_SECONDARY_POWER = KeyBindingHelper
        .registerKeyBinding(new KeyMapping("key.bentenmod.use_alien_secondary_power",
                GLFW.GLFW_KEY_B, "key.categories.bentenmod"));
    private static final KeyMapping REVERT_TO_HUMAN =
            KeyBindingHelper.registerKeyBinding(new KeyMapping("key.bentenmod.revert_to_human",
                    GLFW.GLFW_KEY_H, "key.categories.bentenmod"));

    private static final KeyMapping TOGGLE_ALIEN_PANEL =
            KeyBindingHelper.registerKeyBinding(new KeyMapping("key.bentenmod.toggle_alien_panel",
                    GLFW.GLFW_KEY_J, "key.categories.bentenmod"));

    @Override
    public void onInitializeClient() {
        // Forge reads the render type from the block model; Fabric has to be told
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.CRYSTAL_WALL.get(),
                RenderType.translucent());
        AlienPanelHud.install(OPEN_OMNITRIX, USE_ALIEN_POWER, USE_ALIEN_SECONDARY_POWER);
        DiagonTentacleEntity
            .onSlamSeen(at -> ScreenShake.around(at, DiagonTentacleEntity.SHAKE_RANGE, 2.2F, 12));
        DiagonEntity
            .onSlamSeen(at -> ScreenShake.around(at, DiagonAttacks.SLAM_SHAKE_RANGE, 3.0F, 16));
        ClientOmnitrixState.installLocalFormTransition((playerId, timedOut) -> {
            AlienPlayerReplacementRenderer.forgetPlayer(playerId);
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.player.getUUID().equals(playerId)) {
                TransformCutInView.stop();
                OmnitrixFlash.trigger(timedOut);
            }
        });
        ClientOmnitrixState.installTransformationEffect(OmnitrixTransformationEffect::play);
        ClientOmnitrixState.installDimensionRefresh(playerId -> {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null) {
                var player = client.level.getPlayerByUUID(playerId);
                if (player != null) {
                    player.refreshDimensions();
                }
            }
        });
        OmnitrixClientHooks.install(
                () -> Minecraft.getInstance().setScreen(new OmnitrixDialScreen()),
                alien -> TransformCutInView.select(() -> requestTransform(alien)),
                () -> requestTransform(null));
        OmnitrixClientHooks
            .installGuide(() -> Minecraft.getInstance().setScreen(new OmnitrixGuideScreen()));
        OmnitrixClientHooks.installPortalTravel(PortalTravelEffect::trigger);
        OmnitrixClientHooks.installFourArmsAction(FourArmsActions::accept);
        ClientPlayNetworking.registerGlobalReceiver(OmnitrixNetwork.FOUR_ARMS_ACTION,
                (client, handler, buffer, responseSender) -> {
                    int entityId = buffer.readVarInt();
                    int action = buffer.readByte();
                    client.execute(() -> OmnitrixClientHooks.playFourArmsAction(entityId, action));
                });
        ClientPlayNetworking.registerGlobalReceiver(OmnitrixNetwork.STATE_UPDATE,
                (client, handler, buffer, responseSender) -> {
                    var snapshot = OmnitrixNetwork.decode(buffer);
                    client.execute(() -> ClientOmnitrixState.accept(snapshot));
                });
        ClientPlayNetworking.registerGlobalReceiver(OmnitrixNetwork.PORTAL_TRAVEL_EFFECT, (client,
                handler, buffer, responseSender) -> client.execute(PortalTravelEffect::trigger));
        ClientTickEvents.START_CLIENT_TICK.register(RustbucketInventoryKey::beforeKeys);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (USE_ALIEN_POWER.isDown() && client.player != null
                    && ClientOmnitrixState.sendsPowerKeys(client.player) && client.screen == null
                    && POWER_REPEAT.tryFire(client.level.getGameTime())) {
                sendPowerRequest(false);
            }
            if (USE_ALIEN_SECONDARY_POWER.isDown() && client.player != null
                    && ClientOmnitrixState.sendsPowerKeys(client.player) && client.screen == null
                    && SECONDARY_POWER_REPEAT.tryFire(client.level.getGameTime())) {
                sendPowerRequest(true);
            }
            if (REVERT_TO_HUMAN.consumeClick() && isTransformed(client)) {
                requestTransform(null);
                if (client.screen instanceof OmnitrixDialScreen) {
                    client.setScreen(null);
                }
            }
            while (TOGGLE_ALIEN_PANEL.consumeClick()) {
                if (client.screen == null) {
                    AlienPanelHud.cycle(client);
                }
            }
            DialAccess.tick(client, OPEN_OMNITRIX);
            OmnitrixHud.tick(client);
            TransformCutInView.tick(client);
            OmnitrixFlash.tick();
            OmnitrixTransformationEffect.tick();
            PortalTravelEffect.tick();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            AlienPlayerReplacementRenderer.clearPlayerStates();
            ClientOmnitrixState.clear();
            OmnitrixTransformationEffect.clear();
            OmnitrixHud.reset();
            PortalTravelEffect.reset();
            TransformCutInView.stop();
            DialAccess.reset();
            POWER_REPEAT.reset();
            SECONDARY_POWER_REPEAT.reset();
            FourArmsActions.clear();
            ScreenShake.reset();
        });
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> {
            float alpha = OmnitrixFlash.alpha(tickDelta);
            if (alpha > 0) {
                int width = Minecraft.getInstance().getWindow().getGuiScaledWidth();
                int height = Minecraft.getInstance().getWindow().getGuiScaledHeight();
                if (OmnitrixFlash.isTimeoutFlash()) {
                    graphics.fill(0, 0, width, height, (int) (alpha * 92) << 24 | 0xC10C12);
                } else {
                    RenderSystem.enableBlend();
                    RenderSystem.setShaderColor(1, 1, 1, alpha);
                    graphics.blit(
                            new net.minecraft.resources.ResourceLocation("bentenmod",
                                    "textures/misc/omnitrix_flash.png"),
                            0, 0, 0, 0, width, height, 256, 256);
                    RenderSystem.setShaderColor(1, 1, 1, 1);
                    RenderSystem.disableBlend();
                }
            }
            OmnitrixHud.render(graphics, Minecraft.getInstance());
            PortalTravelEffect.render(graphics, tickDelta);
        });
        MenuScreens.register(MenuTypeInit.OmnitrixCrafterMenuType.get(),
                OmnitrixCrafterScreen::new);
        MenuScreens.register(MenuTypeInit.MISSIONS.get(), MissionScreen::new);
        EntityRendererRegistry.register(EntityTypesInit.CRAB_ENTITY.get(), KraabRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.PLUMBER.get(), PlumberRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.CRAB_BOLT_ENTITY.get(), NoopRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.VILGAX_ENTITY.get(), VilgaxRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.VILGAX_DRONE_ENTITY.get(),
                VilgaxDroneRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.NULL_VOID_PRISONER.get(),
                NullVoidPrisonerRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.ZS_SKAYR_ENTITY.get(),
                ZsSkayrRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.DITTO_CLONE.get(), DittoCloneRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.NULL_GUARDIAN.get(),
                NullGuardianRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.LEPIDOPTERAN.get(),
                LepidopterranRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.OMNITRIX_COW.get(),
                OmnitrixCowRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.FOREVER_KNIGHT.get(),
                ForeverKnightRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.TECHADON.get(), TechadonRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.SIXSIX.get(), SixSixRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.SIXSIX_MISSILE.get(),
                context -> new FlightRenderer<>(context, "sixsix_missile", true));
        EntityRendererRegistry.register(EntityTypesInit.CRYSTAL_SHARD.get(),
                context -> new FlightRenderer<>(context, "crystal_shard", false));
        EntityRendererRegistry.register(EntityTypesInit.MUTANT_FROG.get(), MutantFrogRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.MUTANT_BAT.get(), MutantBatRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.PRISON_WARDEN.get(),
                PrisonWardenRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.LEPIDOPTERAN_SLIME.get(),
                ThrownItemRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.PLUMBER_BOLT.get(),
                context -> new EnergyBoltRenderer<>(context, "plumber_bolt"));
        EntityRendererRegistry.register(EntityTypesInit.ESOTERIC_BOLT.get(),
                context -> new EnergyBoltRenderer<>(context, "esoteric_bolt"));
        EntityRendererRegistry.register(EntityTypesInit.DIAGON.get(), DiagonRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.DIAGON_TENTACLE.get(),
                DiagonTentacleRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.HITBOX_PART.get(), NoopRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.RUSTBUCKET.get(), RustbucketRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.RUSTBUCKET_MISSILE.get(),
                context -> new FlightRenderer<>(context, "sixsix_missile", true));
        EntityRendererRegistry.register(EntityTypesInit.RUSTBUCKET_PART.get(), NoopRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.HEART_SHRINE.get(),
                HeartShrineRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.LUCUBRA.get(), LucubraRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.ESOTERICA.get(), EsotericaRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.NULL_VOID_PORTAL.get(),
                NullVoidPortalRenderer::new);
        EntityRendererRegistry.register(EntityTypesInit.RIFT_PORTAL.get(), RiftPortalRenderer::new);
        LivingEntityFeatureRendererRegistrationCallback.EVENT
            .register((entityType, entityRenderer, registrationHelper, context) -> {
                if (entityRenderer instanceof PlayerRenderer renderer) {
                    registrationHelper.register(new OmnitrixWristLayer(renderer));
                }
            });
        for (ModSpawnEggItem egg : ModSpawnEggItem.modEggs()) {
            ColorProviderRegistry.ITEM.register((stack, tintIndex) -> egg.getColor(tintIndex), egg);
        }
    }

    private static void sendPowerRequest(boolean secondary) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        buffer.writeBoolean(secondary);
        ClientPlayNetworking.send(OmnitrixNetwork.POWER_REQUEST, buffer);
    }

    private static void requestTransform(net.minecraft.resources.ResourceLocation alien) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        buffer.writeUtf(alien == null ? "" : alien.toString(), 256);
        ClientPlayNetworking.send(OmnitrixNetwork.DIAL_REQUEST, buffer);
    }


    private static boolean isTransformed(Minecraft client) {
        if (client.player == null) {
            return false;
        }
        var snapshot = ClientOmnitrixState.get(client.player.getUUID());
        return snapshot != null && snapshot.currentAlien() != null;
    }
}
