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
import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.core.item.OmnitrixWatchModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/**
 * Draws the watch as a bold flat 16x16 icon in the inventory, creative tab, hotbar, item frames and
 * on the ground, and as the GeckoLib 3D model in every other context (first and third person).
 *
 * <p>
 * The item model is {@code builtin/entity}, so vanilla calls this renderer with the pose already
 * translated to the model's corner: the item occupies the unit cube. A flat quad with the icon
 * texture fills that cube's front face, and the model's {@code gui_light: front} gives it flat
 * lighting. If the icon texture is missing the 3D model is drawn instead.
 */
public class OmnitrixWatchItemRenderer<T extends Item & GeoAnimatable> extends GeoItemRenderer<T> {
    private static final ResourceLocation ICON =
            new ResourceLocation(BenTenMod.MOD_ID, "textures/item/omnitrix_watch_icon.png");

    private Boolean iconPresent;

    public OmnitrixWatchItemRenderer() {
        super(new OmnitrixWatchModel<>());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
            MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (isFlatContext(context) && hasIcon()) {
            renderFlat(context, poseStack, buffers, packedLight);
            return;
        }
        super.renderByItem(stack, context, poseStack, buffers, packedLight, packedOverlay);
    }

    private static boolean isFlatContext(ItemDisplayContext context) {
        return context == ItemDisplayContext.GUI || context == ItemDisplayContext.GROUND
                || context == ItemDisplayContext.FIXED;
    }

    private boolean hasIcon() {
        if (iconPresent == null) {
            iconPresent =
                    Minecraft.getInstance().getResourceManager().getResource(ICON).isPresent();
        }
        return iconPresent;
    }

    private static void renderFlat(ItemDisplayContext context, PoseStack poseStack,
            MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        if (context == ItemDisplayContext.GROUND) {
            // Generated item models draw dropped items at half size.
            poseStack.translate(0.5F, 0.5F, 0.5F);
            poseStack.scale(0.5F, 0.5F, 0.5F);
            poseStack.translate(-0.5F, -0.5F, -0.5F);
        }
        int light = context == ItemDisplayContext.GUI ? LightTexture.FULL_BRIGHT : packedLight;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(ICON));
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        float z = 0.5F;
        vertex(vc, pose, normal, 0, 0, z, 0, 1, light);
        vertex(vc, pose, normal, 1, 0, z, 1, 1, light);
        vertex(vc, pose, normal, 1, 1, z, 1, 0, light);
        vertex(vc, pose, normal, 0, 1, z, 0, 0, light);
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer vc, Matrix4f pose, Matrix3f normal, float x, float y,
            float z, float u, float v, int light) {
        vc.vertex(pose, x, y, z)
            .color(255, 255, 255, 255)
            .uv(u, v)
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(light)
            .normal(normal, 0, 0, 1)
            .endVertex();
    }
}
