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
import io.github.realyusufismail.bentenmod.entity.CrabEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The Kraab is a GeckoLib model (geo/entity/kraab.geo.json, written by tools/alien-gen) painted
 * with its original hand-drawn texture.
 */
public class KraabRenderer extends GeoEntityRenderer<CrabEntity> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(BenTenMod.MOD_ID, "textures/model/entities/kraab.png");

    public KraabRenderer(EntityRendererProvider.Context context) {
        super(context,
                new DefaultedEntityGeoModel<>(new ResourceLocation(BenTenMod.MOD_ID, "kraab")) {
                    @Override
                    public ResourceLocation getTextureResource(CrabEntity animatable) {
                        return TEXTURE;
                    }
                });
        this.shadowRadius = 0.7F;
    }
}
