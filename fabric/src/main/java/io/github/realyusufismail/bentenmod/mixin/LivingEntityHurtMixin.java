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
package io.github.realyusufismail.bentenmod.mixin;

import io.github.realyusufismail.bentenmod.mission.MissionService;
import io.github.realyusufismail.bentenmod.omnitrix.FourArmsMoves;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Fabric has no event that can change the damage amount, so this stands in for Forge's
 * LivingHurtEvent and feeds the Four Arms combo and guard. Players override {@code actuallyHurt}
 * without calling super, so {@link PlayerHurtMixin} covers them.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityHurtMixin {
    @ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), argsOnly = true)
    private float bentenmod$fourArmsHurt(float amount, DamageSource source) {
        MissionService.onHurt((LivingEntity) (Object) this, source);
        return FourArmsMoves.onHurt((LivingEntity) (Object) this, source, amount);
    }
}
