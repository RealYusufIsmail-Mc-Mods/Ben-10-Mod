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
import io.github.realyusufismail.bentenmod.entity.DiagonEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.GeoModel;

/** Diagon's two shapes: the colossus in the first phase, the serpent in the second. */
public class DiagonGeoModel extends GeoModel<DiagonEntity> {
    // the colossus carries these for the change of shape: the serpent inside him and the cracks
    private static final String[] ONLY_WHILE_CHANGING =
            {"core", "c_crack_trunk", "c_crack_trunk_2", "c_crack_chest", "c_crack_chest_2",
                    "c_crack_chest_3", "c_crack_head", "c_crack_head_2"};

    private final GeoModel<DiagonEntity> colossus =
            new DefaultedEntityGeoModel<>(BenTenMod.getModIdAndName("diagon_colossus"));
    private final GeoModel<DiagonEntity> serpent =
            new DefaultedEntityGeoModel<>(BenTenMod.getModIdAndName("diagon_serpent"));

    private GeoModel<DiagonEntity> shape(DiagonEntity entity) {
        return entity.getPhase() == 1 ? this.colossus : this.serpent;
    }

    @Override
    public ResourceLocation getModelResource(DiagonEntity entity) {
        return shape(entity).getModelResource(entity);
    }

    @Override
    public ResourceLocation getTextureResource(DiagonEntity entity) {
        return shape(entity).getTextureResource(entity);
    }

    @Override
    public ResourceLocation getAnimationResource(DiagonEntity entity) {
        return shape(entity).getAnimationResource(entity);
    }

    // the baked model is shared by every Diagon, so this is set both ways each frame
    @Override
    public void setCustomAnimations(DiagonEntity entity, long instanceId,
            AnimationState<DiagonEntity> state) {
        if (entity.getPhase() != 1) {
            return;
        }
        for (String name : ONLY_WHILE_CHANGING) {
            CoreGeoBone bone = getAnimationProcessor().getBone(name);
            if (bone != null) {
                bone.setHidden(!entity.isTransitioning());
            }
        }
    }
}
