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
package io.github.realyusufismail.bentenmod.entity.animation;

import java.util.Map;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.state.BoneSnapshot;

/**
 * A controller that runs on its own entity's time.
 *
 * <p>
 * GeckoLib keeps one clock per model and stops updating it while the game is paused, so every
 * entity on screen is then given the time of whichever was drawn last. That can be minutes away
 * from its own, which ends attacks early and leaves walks waiting for the time to come round again.
 */
class EntityClockController<T extends Entity & GeoEntity> extends AnimationController<T> {
    EntityClockController(T entity, String name, int transitionTicks,
            AnimationStateHandler<T> handler) {
        super(entity, name, transitionTicks, handler);
    }

    @Override
    public void process(CoreGeoModel<T> model, AnimationState<T> state,
            Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots, double seekTime,
            boolean crashWhenCantFindBone) {
        double ownTime = this.animatable.getAnimatableInstanceCache()
            .getManagerForId(this.animatable.getId())
            .getLastUpdateTime();
        processAt(ownTime, model, state, bones, snapshots, crashWhenCantFindBone);
    }

    void processAt(double tick, CoreGeoModel<T> model, AnimationState<T> state,
            Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
            boolean crashWhenCantFindBone) {
        super.process(model, state, bones, snapshots, tick, crashWhenCantFindBone);
    }
}
