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
package io.github.realyusufismail.bentenmod.client.alien;

import net.minecraft.client.player.AbstractClientPlayer;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.state.BoneSnapshot;

import java.util.Map;

/**
 * A controller that runs on its own player's time. GeckoLib keeps one clock per model, and all
 * transformed players share a model.
 */
abstract class PlayerClockController extends AnimationController<AlienPlayerAnimatable> {
    PlayerClockController(AlienPlayerAnimatable animatable, String name, int transitionTicks,
            AnimationStateHandler<AlienPlayerAnimatable> handler) {
        super(animatable, name, transitionTicks, handler);
    }

    @Override
    public void process(CoreGeoModel<AlienPlayerAnimatable> model,
            AnimationState<AlienPlayerAnimatable> state, Map<String, CoreGeoBone> bones,
            Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        AbstractClientPlayer player = this.animatable.player();
        if (player == null) {
            return;
        }
        double ownTime = this.animatable.getAnimatableInstanceCache()
            .getManagerForId(player.getId())
            .getLastUpdateTime();
        processAt(ownTime, player, model, state, bones, snapshots, crashWhenCantFindBone);
    }

    void processAt(double tick, AbstractClientPlayer player,
            CoreGeoModel<AlienPlayerAnimatable> model, AnimationState<AlienPlayerAnimatable> state,
            Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
            boolean crashWhenCantFindBone) {
        super.process(model, state, bones, snapshots, tick, crashWhenCantFindBone);
    }
}
