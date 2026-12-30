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

import io.github.realyusufismail.bentenmod.entity.EsotericaEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class EsotericaRenderer extends CollapsingRenderer<EsotericaEntity> {
    public EsotericaRenderer(EntityRendererProvider.Context context) {
        super(context, new CreatureGeoModel<>("esoterica", "head", "body", 60.0F, 35.0F, 12.0F));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** Mid-dodge it is gone altogether: the glowing trim would otherwise still be drawn. */
    @Override
    public boolean shouldRender(EsotericaEntity entity, Frustum frustum, double x, double y,
            double z) {
        return !entity.isInvisible() && super.shouldRender(entity, frustum, x, y, z);
    }
}
