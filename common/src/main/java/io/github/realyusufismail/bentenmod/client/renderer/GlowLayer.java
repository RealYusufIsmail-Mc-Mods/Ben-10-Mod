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
package io.github.realyusufismail.bentenmod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Adds a texture's {@code _glowmask.png} on top of the model, as vanilla draws spider eyes. It
 * writes no depth and leaves the base texture whole, unlike GeckoLib's {@code AutoGlowingGeoLayer},
 * which shader packs draw see-through. The mask's colour is added as it is: unlit texels have to be
 * black, and the texture under them darkened by as much as they add, so everything that draws such a
 * texture has to draw its mask too.
 */
public class GlowLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {
    private final Map<ResourceLocation, Mask> masks = new HashMap<>();

    public GlowLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, T animatable, BakedGeoModel bakedModel,
            RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
            float partialTick, int packedLight, int packedOverlay) {
        Color tint = tint(animatable, partialTick, packedOverlay);
        if (tint == null) {
            return;
        }
        glowType(animatable, bakedModel)
            .ifPresent(glow -> getRenderer().reRender(bakedModel, poseStack, bufferSource,
                    animatable, glow, bufferSource.getBuffer(glow), partialTick,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, tint.getRedFloat(),
                    tint.getGreenFloat(), tint.getBlueFloat(), 1.0F));
    }

    /**
     * What the mask's colour is multiplied by, or null for no glow. The glow is added to what is
     * behind it, so alpha does nothing: fade it by darkening the colour.
     */
    @Nullable
    public Color tint(T animatable, float partialTick, int packedOverlay) {
        return Color.WHITE;
    }

    /** How to draw this animatable's glow, or nothing if its texture has no mask. */
    public Optional<RenderType> glowType(T animatable, BakedGeoModel bakedModel) {
        ResourceLocation texture = getTextureResource(animatable);
        Mask mask = masks.get(texture);
        // a resource reload bakes new models, and may add or take away the mask. Renderers kept
        // outside the dispatcher outlive one
        if (mask == null || mask.model() != bakedModel) {
            mask = new Mask(bakedModel,
                    GlowMasks.find(Minecraft.getInstance().getResourceManager(), texture)
                        .map(RenderType::eyes));
            masks.put(texture, mask);
        }
        return mask.type();
    }

    private record Mask(BakedGeoModel model, Optional<RenderType> type) {}
}
