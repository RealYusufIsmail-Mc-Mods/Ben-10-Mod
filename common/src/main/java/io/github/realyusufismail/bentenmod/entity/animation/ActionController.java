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

import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.keyframe.AnimationPoint;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.state.BoneSnapshot;

/**
 * Plays triggered clips, such as attacks, over the locomotion controller registered before it.
 *
 * <p>
 * GeckoLib blends into a clip but not out of it: when one ends, the body would jump to wherever the
 * walk has got to. This controller remembers its last pose and eases from there.
 */
public class ActionController<T extends Entity & GeoEntity> extends EntityClockController<T> {
    private static final double BLEND_OUT_TICKS = 4.0;

    private final Map<String, float[]> lastPose = new HashMap<>();
    private double lastActive = Double.NEGATIVE_INFINITY;

    public ActionController(T entity, String name, int transitionTicks) {
        super(entity, name, transitionTicks, state -> PlayState.STOP);
    }

    @Override
    void processAt(double tick, CoreGeoModel<T> model, AnimationState<T> state,
            Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
            boolean crashWhenCantFindBone) {
        super.processAt(tick, model, state, bones, snapshots, crashWhenCantFindBone);
        if (getAnimationState() != State.STOPPED) {
            this.lastActive = tick;
            this.lastPose.clear();
            getBoneAnimationQueues().forEach(this::remember);
        } else if (!this.lastPose.isEmpty()) {
            float left = (float) (1.0 - (tick - this.lastActive) / BLEND_OUT_TICKS);
            if (left <= 0.0F) {
                this.lastPose.clear();
                return;
            }
            float weight = left * left * (3.0F - 2.0F * left);
            this.lastPose.forEach((name, pose) -> blend(bones.get(name), pose, weight));
        }
    }

    private void remember(String name, BoneAnimationQueue queue) {
        BoneSnapshot rest = queue.bone().getInitialSnapshot();
        float[] pose = {read(queue.rotationXQueue(), rest.getRotX()),
                read(queue.rotationYQueue(), rest.getRotY()),
                read(queue.rotationZQueue(), rest.getRotZ()), read(queue.positionXQueue(), 0.0F),
                read(queue.positionYQueue(), 0.0F), read(queue.positionZQueue(), 0.0F)};
        this.lastPose.put(name, pose);
    }

    /** The value a queue is about to set, or NaN if this clip leaves the channel alone. */
    private static float read(Queue<AnimationPoint> queue, float rest) {
        AnimationPoint point = queue.peek();
        return point == null ? Float.NaN : (float) EasingType.lerpWithOverride(point, null) + rest;
    }

    /**
     * Moves a bone part of the way back from where the walk put it. A bone the walk leaves alone
     * still holds the pose of the last entity drawn with this model, so that one eases to rest.
     */
    private static void blend(CoreGeoBone bone, float[] pose, float weight) {
        if (bone == null) {
            return;
        }
        if (!Float.isNaN(pose[0])) {
            boolean walked = bone.hasRotationChanged();
            BoneSnapshot rest = bone.getInitialSnapshot();
            bone.setRotX(Mth.lerp(weight, walked ? bone.getRotX() : rest.getRotX(), pose[0]));
            bone.setRotY(Mth.lerp(weight, walked ? bone.getRotY() : rest.getRotY(), pose[1]));
            bone.setRotZ(Mth.lerp(weight, walked ? bone.getRotZ() : rest.getRotZ(), pose[2]));
        }
        if (!Float.isNaN(pose[3])) {
            boolean walked = bone.hasPositionChanged();
            bone.setPosX(Mth.lerp(weight, walked ? bone.getPosX() : 0.0F, pose[3]));
            bone.setPosY(Mth.lerp(weight, walked ? bone.getPosY() : 0.0F, pose[4]));
            bone.setPosZ(Mth.lerp(weight, walked ? bone.getPosZ() : 0.0F, pose[5]));
        }
    }
}
