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
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Adds a texture's {@code _glowmask.png} on top of the model, as vanilla draws spider eyes. It
 * writes no depth and leaves the base texture whole, unlike GeckoLib's {@code AutoGlowingGeoLayer},
 * which shader packs draw see-through. The mask's colour is added as it is: unlit texels have to be
 * black.
 */
public class GlowLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {
    // renderers, and so their layers, are rebuilt when resources reload
    private final Map<ResourceLocation, Optional<RenderType>> types = new HashMap<>();

    public GlowLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, T animatable, BakedGeoModel bakedModel,
            RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
            float partialTick, int packedLight, int packedOverlay) {
        Optional<RenderType> glow =
                types.computeIfAbsent(getTextureResource(animatable), GlowLayer::glowType);
        if (glow.isPresent()) {
            getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow.get(),
                    bufferSource.getBuffer(glow.get()), partialTick, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static Optional<RenderType> glowType(ResourceLocation texture) {
        ResourceLocation mask = new ResourceLocation(texture.getNamespace(),
                texture.getPath().replace(".png", "_glowmask.png"));
        return Minecraft.getInstance()
            .getResourceManager()
            .getResource(mask)
            .map(resource -> RenderType.eyes(mask));
    }
}
