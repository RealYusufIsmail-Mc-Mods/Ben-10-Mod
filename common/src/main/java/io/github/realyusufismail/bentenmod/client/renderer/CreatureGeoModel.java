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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

/**
 * The model of a boss or mob, with the movement no clip can know about added on top of the clips:
 * looking at its target, leaning into turns and flinching from a blow.
 */
public class CreatureGeoModel<T extends LivingEntity & GeoEntity>
        extends DefaultedEntityGeoModel<T> {
    private static final float HURT_TICKS = 10.0F;
    /** Ticks a dying mob takes to stop looking at things. */
    private static final float LETTING_GO_TICKS = 5.0F;

    private final String head;
    @Nullable
    private final String chest;
    private final float maxYaw;
    private final float maxPitch;
    private final float flinch;

    /**
     * @param head the bone that looks around
     * @param chest the bone that shares the turn and takes the blow, or null if the legs hang from
     *        it
     * @param flinch how far a hit knocks it back, in degrees: small for something heavy
     */
    public CreatureGeoModel(String name, String head, @Nullable String chest, float maxYaw,
            float maxPitch, float flinch) {
        super(BenTenMod.getModIdAndName(name));
        this.head = head;
        this.chest = chest;
        this.maxYaw = maxYaw;
        this.maxPitch = maxPitch;
        this.flinch = flinch;
    }

    @Override
    public void setCustomAnimations(T entity, long instanceId, AnimationState<T> state) {
        float partialTick = state.getPartialTick();
        float life =
                entity.isDeadOrDying() ? 1.0F - (entity.deathTime + partialTick) / LETTING_GO_TICKS
                        : 1.0F;
        if (life <= 0.0F) {
            return;
        }
        EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
        // GeckoLib already hands these over with a bone's signs: positive is left and up
        float yaw = life * Mth.clamp(data.netHeadYaw(), -this.maxYaw, this.maxYaw);
        float pitch = life * Mth.clamp(data.headPitch(), -this.maxPitch, this.maxPitch);
        float lean = yaw * 0.25F * Math.min(1.0F, entity.walkAnimation.speed(partialTick));
        float hit = life * blow(entity, partialTick) * this.flinch;
        // a blow lands from alternating sides; the tick a hit began on stays the same while it
        // lasts
        float side = (entity.tickCount + entity.hurtTime & 1) == 0 ? 1.0F : -1.0F;

        if (this.chest == null) {
            turn(this.head, pitch + hit, yaw, lean + side * hit * 0.5F);
        } else {
            turn(this.chest, pitch * 0.2F + hit, yaw * 0.25F + side * hit * 0.6F, lean);
            turn(this.head, pitch * 0.8F + hit * 0.7F, yaw * 0.75F, side * hit * 0.4F);
        }
    }

    /** 0 to 1: a hit snaps to its peak within two ticks, then eases off. */
    private static float blow(LivingEntity entity, float partialTick) {
        if (entity.hurtTime <= 0) {
            return 0.0F;
        }
        float age = Mth.clamp(HURT_TICKS - entity.hurtTime + partialTick, 0.0F, HURT_TICKS);
        float rest = (HURT_TICKS - age) / (HURT_TICKS - 2.0F);
        return age < 2.0F ? age / 2.0F : rest * rest;
    }

    private void turn(String name, float x, float y, float z) {
        CoreGeoBone bone = getAnimationProcessor().getBone(name);
        if (bone != null) {
            bone.setRotX(bone.getRotX() + x * Mth.DEG_TO_RAD);
            bone.setRotY(bone.getRotY() + y * Mth.DEG_TO_RAD);
            bone.setRotZ(bone.getRotZ() + z * Mth.DEG_TO_RAD);
        }
    }
}
