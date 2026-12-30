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
import io.github.realyusufismail.bentenmod.entity.DiagonEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class DiagonRenderer extends CollapsingRenderer<DiagonEntity> {
    private static final float COLOSSUS_SHADOW = 5.0F;
    private static final float SERPENT_SHADOW = 1.8F;

    public DiagonRenderer(EntityRendererProvider.Context context) {
        super(context, new DiagonGeoModel());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void render(DiagonEntity entity, float yaw, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light) {
        this.shadowRadius = entity.getPhase() == 1 ? COLOSSUS_SHADOW : SERPENT_SHADOW;
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }
}
