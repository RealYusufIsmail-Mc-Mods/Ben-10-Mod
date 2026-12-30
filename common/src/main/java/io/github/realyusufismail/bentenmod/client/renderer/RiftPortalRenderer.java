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
import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.entity.RiftPortalEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** The green vortex into and out of the Diagon rift. */
public final class RiftPortalRenderer extends EntityRenderer<RiftPortalEntity> {
    private static final ResourceLocation SWIRL =
            new ResourceLocation(BenTenMod.MOD_ID, "textures/entity/rift_portal_swirl.png");
    private static final ResourceLocation RIM =
            new ResourceLocation(BenTenMod.MOD_ID, "textures/entity/rift_portal_rim.png");

    public RiftPortalRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public void render(RiftPortalEntity entity, float entityYaw, float partialTick,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        NullVoidPortalRenderer.renderVortex(poseStack, buffer, SWIRL, RIM,
                entity.tickCount + partialTick, entity.getYRot(), entity.visualScale(partialTick),
                true);
    }

    @Override
    public ResourceLocation getTextureLocation(RiftPortalEntity entity) {
        return SWIRL;
    }
}
