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

import io.github.realyusufismail.bentenmod.util.CameraDistance;
import io.github.realyusufismail.bentenmod.client.rustbucket.RustbucketInventoryKey;
import io.github.realyusufismail.bentenmod.client.renderer.PlumberRenderer;
import io.github.realyusufismail.bentenmod.client.screen.MissionScreen;
import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.OmnitrixNetwork;
import io.github.realyusufismail.bentenmod.entity.DiagonAttacks;
import io.github.realyusufismail.bentenmod.entity.DiagonEntity;
import io.github.realyusufismail.bentenmod.entity.DiagonTentacleEntity;
import io.github.realyusufismail.bentenmod.omnitrix.ClientOmnitrixState;
import io.github.realyusufismail.bentenmod.omnitrix.PowerKeyRepeat;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixFlash;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixHud;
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
import io.github.realyusufismail.bentenmod.client.omnitrix.AlienPanelHud;
import io.github.realyusufismail.bentenmod.client.omnitrix.DialAccess;
import io.github.realyusufismail.bentenmod.client.omnitrix.OmnitrixDialScreen;
import io.github.realyusufismail.bentenmod.client.omnitrix.OmnitrixGuideScreen;
import io.github.realyusufismail.bentenmod.client.omnitrix.PortalTravelEffect;
import io.github.realyusufismail.bentenmod.client.screen.OmnitrixCrafterScreen;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import java.lang.reflect.Method;
import io.github.realyusufismail.bentenmod.core.init.MenuTypeInit;
import io.github.realyusufismail.bentenmod.core.item.ModSpawnEggItem;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixClientHooks;
import io.github.realyusufismail.bentenmod.client.alien.AlienPlayerReplacementRenderer;
import io.github.realyusufismail.bentenmod.client.alien.FourArmsActions;
import io.github.realyusufismail.bentenmod.client.alien.OmnitrixTransformationEffect;
import io.github.realyusufismail.bentenmod.client.alien.ScreenShake;
import io.github.realyusufismail.bentenmod.client.OmnitrixWristLayer;
import io.github.realyusufismail.bentenmod.client.omnitrix.TransformCutInView;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import io.github.realyusufismail.bentenmod.recipebook.RecipeCategoriesInit;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.event.RegisterRecipeBookCategoriesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Forge client registration. Kept out of {@link io.github.realyusufismail.bentenmod.BenTenModForge}
 * so dedicated servers never load rendering classes.
 */
@Mod.EventBusSubscriber(modid = BenTenMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT)
public final class BenTenModForgeClient {
    private static final double VANILLA_CAMERA_DISTANCE = 4.0;
    private static final Method CAMERA_MAX_ZOOM =
            ObfuscationReflectionHelper.findMethod(Camera.class, "m_90566_", double.class);
    private static final Method CAMERA_MOVE = ObfuscationReflectionHelper.findMethod(Camera.class,
            "m_90568_", double.class, double.class, double.class);

    private static final KeyMapping OPEN_OMNITRIX =
            new KeyMapping("key.bentenmod.omnitrix", GLFW.GLFW_KEY_G, "key.categories.bentenmod");
    private static final KeyMapping USE_ALIEN_POWER = new KeyMapping(
            "key.bentenmod.use_alien_power", GLFW.GLFW_KEY_V, "key.categories.bentenmod");
    private static final KeyMapping USE_ALIEN_SECONDARY_POWER = new KeyMapping(
            "key.bentenmod.use_alien_secondary_power", GLFW.GLFW_KEY_B, "key.categories.bentenmod");
    private static final KeyMapping REVERT_TO_HUMAN = new KeyMapping(
            "key.bentenmod.revert_to_human", GLFW.GLFW_KEY_H, "key.categories.bentenmod");
    private static final KeyMapping TOGGLE_ALIEN_PANEL = new KeyMapping(
            "key.bentenmod.toggle_alien_panel", GLFW.GLFW_KEY_J, "key.categories.bentenmod");
    private static final HumanoidModel.ArmPose CUT_IN_POSE =
            HumanoidModel.ArmPose.create("BENTENMOD_CUT_IN", true, TransformCutInView::poseArm);
    private static final PowerKeyRepeat POWER_REPEAT = new PowerKeyRepeat();
    private static final PowerKeyRepeat SECONDARY_POWER_REPEAT = new PowerKeyRepeat();

    private BenTenModForgeClient() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            DiagonTentacleEntity.onSlamSeen(
                    at -> ScreenShake.around(at, DiagonTentacleEntity.SHAKE_RANGE, 2.2F, 12));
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
            MenuScreens.register(MenuTypeInit.OmnitrixCrafterMenuType.get(),
                    OmnitrixCrafterScreen::new);
            MenuScreens.register(MenuTypeInit.MISSIONS.get(), MissionScreen::new);
            OmnitrixClientHooks.install(
                    () -> Minecraft.getInstance().setScreen(new OmnitrixDialScreen()),
                    alien -> TransformCutInView
                        .select(() -> OmnitrixNetwork.requestTransform(alien)),
                    () -> OmnitrixNetwork.requestTransform(null));
            OmnitrixClientHooks
                .installGuide(() -> Minecraft.getInstance().setScreen(new OmnitrixGuideScreen()));
            OmnitrixClientHooks.installPortalTravel(PortalTravelEffect::trigger);
            OmnitrixClientHooks.installFourArmsAction(FourArmsActions::accept);
            MinecraftForge.EVENT_BUS.addListener(BenTenModForgeClient::onClientTick);
            MinecraftForge.EVENT_BUS.addListener(BenTenModForgeClient::onInteractionKey);
            MinecraftForge.EVENT_BUS.addListener(BenTenModForgeClient::onClientLogout);
            MinecraftForge.EVENT_BUS.addListener(BenTenModForgeClient::onFlashOverlay);
            MinecraftForge.EVENT_BUS.addListener(BenTenModForgeClient::onRenderPlayer);
            MinecraftForge.EVENT_BUS.addListener(BenTenModForgeClient::onRenderArm);
            MinecraftForge.EVENT_BUS.addListener(BenTenModForgeClient::onRenderHand);
            MinecraftForge.EVENT_BUS.addListener(BenTenModForgeClient::onCameraSetup);
        });
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_OMNITRIX);
        event.register(USE_ALIEN_POWER);
        event.register(USE_ALIEN_SECONDARY_POWER);
        event.register(REVERT_TO_HUMAN);
        event.register(TOGGLE_ALIEN_PANEL);
        AlienPanelHud.install(OPEN_OMNITRIX, USE_ALIEN_POWER, USE_ALIEN_SECONDARY_POWER);
    }

    private static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isUseItem()) {
            DialAccess.useKeyFired();
        }
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            RustbucketInventoryKey.beforeKeys(Minecraft.getInstance());
        } else {
            var client = Minecraft.getInstance();
            if (USE_ALIEN_POWER.isDown() && client.player != null
                    && ClientOmnitrixState.sendsPowerKeys(client.player) && client.screen == null
                    && POWER_REPEAT.tryFire(client.level.getGameTime())) {
                OmnitrixNetwork.requestPower();
            }
            if (USE_ALIEN_SECONDARY_POWER.isDown() && client.player != null
                    && ClientOmnitrixState.sendsPowerKeys(client.player) && client.screen == null
                    && SECONDARY_POWER_REPEAT.tryFire(client.level.getGameTime())) {
                OmnitrixNetwork.requestSecondaryPower();
            }
            if (REVERT_TO_HUMAN.consumeClick() && isTransformed(client)) {
                OmnitrixNetwork.requestTransform(null);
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
        }
    }


    private static boolean isTransformed(Minecraft client) {
        if (client.player == null) {
            return false;
        }
        var snapshot = ClientOmnitrixState.get(client.player.getUUID());
        return snapshot != null && snapshot.currentAlien() != null;
    }

    private static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        DialAccess.reset();
        POWER_REPEAT.reset();
        SECONDARY_POWER_REPEAT.reset();
        FourArmsActions.clear();
        ScreenShake.reset();
        AlienPlayerReplacementRenderer.clearPlayerStates();
        ClientOmnitrixState.clear();
        OmnitrixTransformationEffect.clear();
        OmnitrixHud.reset();
        PortalTravelEffect.reset();
        TransformCutInView.stop();
    }

    private static void onFlashOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) {
            return;
        }
        float alpha = OmnitrixFlash.alpha(event.getPartialTick());
        if (alpha > 0) {
            int width = event.getWindow().getGuiScaledWidth();
            int height = event.getWindow().getGuiScaledHeight();
            if (OmnitrixFlash.isTimeoutFlash()) {
                event.getGuiGraphics()
                    .fill(0, 0, width, height, (int) (alpha * 92) << 24 | 0xC10C12);
            } else {
                RenderSystem.enableBlend();
                RenderSystem.setShaderColor(1, 1, 1, alpha);
                event.getGuiGraphics()
                    .blit(new net.minecraft.resources.ResourceLocation(BenTenMod.MOD_ID,
                            "textures/misc/omnitrix_flash.png"), 0, 0, 0, 0, width, height, 256,
                            256);
                RenderSystem.setShaderColor(1, 1, 1, 1);
                RenderSystem.disableBlend();
            }
        }
        OmnitrixHud.render(event.getGuiGraphics(), Minecraft.getInstance());
        PortalTravelEffect.render(event.getGuiGraphics(), event.getPartialTick());
    }

    private static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (TransformCutInView.isPlayingFor(event.getEntity())) {
            var model = event.getRenderer().getModel();
            model.leftArmPose = CUT_IN_POSE;
            model.rightArmPose = CUT_IN_POSE;
        }
        if (!(event.getEntity() instanceof net.minecraft.client.player.AbstractClientPlayer player)
                || !AlienPlayerReplacementRenderer.isTransformed(player)) {
            return;
        }
        AlienPlayerReplacementRenderer.get()
            .render(player, player.getYRot(), event.getPartialTick(), event.getPoseStack(),
                    event.getMultiBufferSource(), event.getPackedLight());
        event.setCanceled(true);
    }

    /** Fires once per hand; the cut-in draws both arms with the first. */
    private static void onRenderHand(RenderHandEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null || !TransformCutInView.isPlayingFor(player)) {
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND || TransformCutInView.renderFirstPerson(
                player, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(),
                event.getPartialTick())) {
            event.setCanceled(true);
        }
    }

    /**
     * Moves the third-person camera further back for a giant and aboard a Rustbucket. Camera's zoom
     * methods aren't public and Forge has no event for the distance, hence the reflection by SRG
     * name. It goes back to the eye first, so that walls are looked for along the whole way.
     */
    private static void onCameraSetup(ViewportEvent.ComputeCameraAngles event) {
        Camera camera = event.getCamera();
        if (!camera.isDetached() || !(camera.getEntity() instanceof Player player)) {
            return;
        }
        double extra = CameraDistance.extraBehind(player);
        if (extra <= 0) {
            return;
        }
        double behind = camera.getPosition()
            .distanceTo(player.getEyePosition((float) event.getPartialTick()));
        try {
            CAMERA_MOVE.invoke(camera, behind, 0.0, 0.0);
            double room = (double) CAMERA_MAX_ZOOM.invoke(camera,
                    Math.max(VANILLA_CAMERA_DISTANCE, behind) + extra);
            CAMERA_MOVE.invoke(camera, -room, 0.0, 0.0);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot move the camera", exception);
        }
    }

    private static void onRenderArm(RenderArmEvent event) {
        if (AlienPlayerReplacementRenderer.get()
            .renderFirstPersonArm(event.getPlayer(), event.getArm(), event.getPoseStack(),
                    event.getMultiBufferSource(), event.getPackedLight())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRegisterRecipeBookCategories(RegisterRecipeBookCategoriesEvent event) {
        RecipeCategoriesInit.registerRecipeCategories(event);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityTypesInit.CRAB_ENTITY.get(), KraabRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.CRAB_BOLT_ENTITY.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.VILGAX_ENTITY.get(), VilgaxRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.VILGAX_DRONE_ENTITY.get(),
                VilgaxDroneRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.NULL_VOID_PRISONER.get(),
                NullVoidPrisonerRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.ZS_SKAYR_ENTITY.get(), ZsSkayrRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.DITTO_CLONE.get(), DittoCloneRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.NULL_GUARDIAN.get(),
                NullGuardianRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.LEPIDOPTERAN.get(),
                LepidopterranRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.OMNITRIX_COW.get(), OmnitrixCowRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.FOREVER_KNIGHT.get(),
                ForeverKnightRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.TECHADON.get(), TechadonRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.PLUMBER.get(), PlumberRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.SIXSIX.get(), SixSixRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.SIXSIX_MISSILE.get(),
                context -> new FlightRenderer<>(context, "sixsix_missile", true));
        event.registerEntityRenderer(EntityTypesInit.CRYSTAL_SHARD.get(),
                context -> new FlightRenderer<>(context, "crystal_shard", false));
        event.registerEntityRenderer(EntityTypesInit.MUTANT_FROG.get(), MutantFrogRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.MUTANT_BAT.get(), MutantBatRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.PRISON_WARDEN.get(),
                PrisonWardenRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.LEPIDOPTERAN_SLIME.get(),
                ThrownItemRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.PLUMBER_BOLT.get(),
                context -> new EnergyBoltRenderer<>(context, "plumber_bolt"));
        event.registerEntityRenderer(EntityTypesInit.ESOTERIC_BOLT.get(),
                context -> new EnergyBoltRenderer<>(context, "esoteric_bolt"));
        event.registerEntityRenderer(EntityTypesInit.DIAGON.get(), DiagonRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.DIAGON_TENTACLE.get(),
                DiagonTentacleRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.HITBOX_PART.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.RUSTBUCKET.get(), RustbucketRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.RUSTBUCKET_MISSILE.get(),
                context -> new FlightRenderer<>(context, "sixsix_missile", true));
        event.registerEntityRenderer(EntityTypesInit.RUSTBUCKET_PART.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.HEART_SHRINE.get(), HeartShrineRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.LUCUBRA.get(), LucubraRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.ESOTERICA.get(), EsotericaRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.NULL_VOID_PORTAL.get(),
                NullVoidPortalRenderer::new);
        event.registerEntityRenderer(EntityTypesInit.RIFT_PORTAL.get(), RiftPortalRenderer::new);
    }

    // getPlayerSkin, which replaces getSkin, is missing from the older Forge the mod accepts
    @SuppressWarnings("removal")
    @SubscribeEvent
    public static void onAddPlayerLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new OmnitrixWristLayer(renderer));
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        for (ModSpawnEggItem egg : ModSpawnEggItem.modEggs()) {
            event.register((stack, tintIndex) -> egg.getColor(tintIndex), egg);
        }
    }
}
