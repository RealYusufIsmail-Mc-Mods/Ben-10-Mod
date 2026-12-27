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
import com.mojang.math.Axis;
import io.github.realyusufismail.bentenmod.BenTenMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.Projectile;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Points a projectile's model along its flight. */
public class FlightRenderer<T extends Projectile & GeoEntity> extends GeoEntityRenderer<T> {
    /** Height of the model's long axis above the bottom of its hitbox. */
    private static final float AXIS_HEIGHT = 0.15F;

    public FlightRenderer(EntityRendererProvider.Context context, String model, boolean glows) {
        super(context, new DefaultedEntityGeoModel<>(BenTenMod.getModIdAndName(model)));
        // without a glowmask the layer would paint the whole model black
        if (glows) {
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }
    }

    @Override
    protected void applyRotations(T projectile, PoseStack poseStack, float ageInTicks,
            float rotationYaw, float partialTick) {
        // a projectile's yaw and pitch come from its velocity; the model's nose is on -Z
        poseStack.translate(0.0F, AXIS_HEIGHT, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(
                Mth.rotLerp(partialTick, projectile.yRotO, projectile.getYRot()) + 180.0F));
        poseStack.mulPose(Axis.XP
            .rotationDegrees(Mth.lerp(partialTick, projectile.xRotO, projectile.getXRot())));
        poseStack.translate(0.0F, -AXIS_HEIGHT, 0.0F);
    }
}
