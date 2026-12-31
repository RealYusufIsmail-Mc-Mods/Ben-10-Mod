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
import com.mojang.math.Axis;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketStance;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class RustbucketRenderer extends GeoEntityRenderer<RustbucketEntity> {
    public RustbucketRenderer(EntityRendererProvider.Context context) {
        super(context, new RustbucketGeoModel());
        addRenderLayer(new GlowLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, RustbucketEntity vehicle,
                    BakedGeoModel bakedModel, RenderType renderType,
                    MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
                    int packedLight, int packedOverlay) {
                if (!vehicle.isWreck()) {
                    super.render(poseStack, vehicle, bakedModel, renderType, bufferSource, buffer,
                            partialTick, packedLight, packedOverlay);
                }
            }
        });
        this.shadowRadius = 2.0F;
    }

    @Override
    protected void applyRotations(RustbucketEntity vehicle, PoseStack poseStack, float ageInTicks,
            float rotationYaw, float partialTick) {
        // vanilla has no body yaw for a non-living entity; the model's nose is on -Z
        RustbucketStance.Pose pose = vehicle.stance().pose(partialTick);
        poseStack.translate(0.0, pose.height(), 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(
                180.0F - Mth.rotLerp(partialTick, vehicle.yRotO, vehicle.getYRot())));
        poseStack.mulPose(pose.rotation());
    }
}
