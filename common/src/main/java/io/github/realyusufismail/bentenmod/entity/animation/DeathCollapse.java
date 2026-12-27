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

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

/**
 * A death that plays out as a clip, where vanilla tips the model over and removes it after a
 * second.
 */
public final class DeathCollapse {
    private DeathCollapse() {}

    /**
     * Register this controller last: it has to win over the walk and any attack that was under way.
     */
    public static <T extends LivingEntity & GeoEntity> AnimationController<T> controller(T entity,
            int transitionTicks, RawAnimation clip) {
        return new EntityClockController<>(entity, "death", transitionTicks,
                state -> entity.isDeadOrDying() ? state.setAndContinue(clip) : PlayState.STOP);
    }

    /**
     * Stands in for {@code LivingEntity.tickDeath}, leaving the body for as long as the clip lasts.
     */
    public static void tick(LivingEntity entity, int ticks) {
        entity.deathTime++;
        if (entity.deathTime >= ticks && !entity.level().isClientSide && !entity.isRemoved()) {
            entity.level().broadcastEntityEvent(entity, (byte) 60); // the puff of smoke
            entity.remove(Entity.RemovalReason.KILLED);
        }
    }
}
