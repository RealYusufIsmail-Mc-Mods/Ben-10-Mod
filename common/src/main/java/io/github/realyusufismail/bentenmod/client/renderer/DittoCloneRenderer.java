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

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.client.alien.AlienGeoModel;
import io.github.realyusufismail.bentenmod.entity.DittoCloneEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Draws a Ditto clone with the same model, texture and animations as the Ditto alien. */
public class DittoCloneRenderer extends GeoEntityRenderer<DittoCloneEntity> {
    private static final ResourceLocation DITTO = BenTenMod.getModIdAndName("ditto");

    public DittoCloneRenderer(EntityRendererProvider.Context context) {
        super(context, new AlienGeoModel<>(clone -> DITTO));
        this.shadowRadius = 0.3F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
