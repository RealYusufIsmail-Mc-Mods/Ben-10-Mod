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

import io.github.realyusufismail.bentenmod.client.renderer.CreatureGeoModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;

import java.util.List;
import java.util.Map;

/**
 * A transformed player's model: the head looks where the player looks, and an arm that is shooting
 * points there too.
 */
final class AlienPlayerGeoModel extends AlienGeoModel<AlienPlayerAnimatable> {
    private static final float MAX_YAW = 75.0F;
    /** Degrees a blow knocks the body back. */
    private static final float FLINCH = 6.0F;
    /** The arms each shooting clip points at the crosshair. */
    private static final Map<String, List<String>> AIMING = Map.of("fire", List.of("right_arm"),
            "whip", List.of("right_arm"), "shoot", List.of("right_arm", "left_arm"), "grab",
            List.of("right_arm", "left_arm"), "charge", List.of("right_arm", "left_arm"));

    AlienPlayerGeoModel() {
        super(AlienPlayerAnimatable::alienId);
    }

    @Override
    public void setCustomAnimations(AlienPlayerAnimatable animatable, long instanceId,
            AnimationState<AlienPlayerAnimatable> state) {
        AbstractClientPlayer player = animatable.player();
        EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
        AlienActionController action = player == null ? null : animatable.action();
        if (action == null || data == null || animatable.isTransforming() || animatable.isRolling()
                || player.isDeadOrDying()) {
            return;
        }
        // both already carry a bone's signs: positive is left and up
        float yaw = Mth.clamp(data.netHeadYaw(), -MAX_YAW, MAX_YAW);
        float pitch = data.headPitch();
        List<String> arms =
                action.clip() == null ? List.of() : AIMING.getOrDefault(action.clip(), List.of());
        float aim = arms.isEmpty() ? 0.0F : action.weight();
        float hit = CreatureGeoModel.blow(player, state.getPartialTick()) * FLINCH;

        // the chest takes a share of the turn, and all of it behind a shot
        float twist = Mth.lerp(aim, 0.2F, 1.0F);
        turn("body", hit, yaw * twist);
        turn("head", Mth.clamp(pitch, -60.0F, 60.0F) - hit * 0.5F, yaw * (1.0F - twist));
        if (aim > 0.0F) {
            // a flyer lies face down, so its arm has to come up by as much as the body went down
            CoreGeoBone pelvis = getAnimationProcessor().getBone("pelvis");
            float level = pelvis == null ? 0.0F : pelvis.getRotX() * Mth.RAD_TO_DEG;
            for (String arm : arms) {
                turn(arm, aim * (pitch - level), 0.0F);
            }
        }
    }

    private void turn(String name, float x, float y) {
        CoreGeoBone bone = getAnimationProcessor().getBone(name);
        if (bone != null) {
            bone.setRotX(bone.getRotX() + x * Mth.DEG_TO_RAD);
            bone.setRotY(bone.getRotY() + y * Mth.DEG_TO_RAD);
        }
    }
}
