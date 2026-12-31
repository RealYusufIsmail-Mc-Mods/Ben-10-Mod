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
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketStance;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/** Turns the wheels and the steering wheel, and shows the missile pod if one is fitted. */
public class RustbucketGeoModel extends DefaultedEntityGeoModel<RustbucketEntity> {
    private static final float STEERING_WHEEL_RATIO = 3.0F;

    public RustbucketGeoModel() {
        super(BenTenMod.getModIdAndName("rustbucket"));
    }

    // the baked bones are shared by every Rustbucket, so these are set for each, every frame
    @Override
    public void setCustomAnimations(RustbucketEntity vehicle, long instanceId,
            AnimationState<RustbucketEntity> state) {
        float wheels = vehicle.stance().wheelAngle(state.getPartialTick());
        float steer = vehicle.stance().steerAngle(state.getPartialTick());
        for (String name : RustbucketStance.WHEELS) {
            bone(name).setRotX(-wheels);
        }
        // a wreck's clip has one of them; the rest are set, or they keep another vehicle's angle
        for (String name : RustbucketStance.STEERED) {
            if (vehicle.isWreck() && name.equals(RustbucketStance.WRECK_STEERED)) {
                continue;
            }
            CoreGeoBone bone = bone(name);
            bone.setRotX(0.0F);
            bone.setRotY(steer);
            bone.setRotZ(0.0F);
        }
        bone(RustbucketStance.STEERING_WHEEL).setRotZ(steer * STEERING_WHEEL_RATIO);
        bone(RustbucketStance.MISSILE_POD).setHidden(!vehicle.hasMissilePod());
    }

    private CoreGeoBone bone(String name) {
        return getAnimationProcessor().getBone(name);
    }
}
