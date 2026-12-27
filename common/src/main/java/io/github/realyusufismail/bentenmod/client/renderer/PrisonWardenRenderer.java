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

import io.github.realyusufismail.bentenmod.entity.PrisonWardenEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class PrisonWardenRenderer extends CollapsingRenderer<PrisonWardenEntity> {
    public PrisonWardenRenderer(EntityRendererProvider.Context context) {
        super(context, new CreatureGeoModel<>("prison_warden", "head", "body", 60.0F, 30.0F, 7.0F));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
