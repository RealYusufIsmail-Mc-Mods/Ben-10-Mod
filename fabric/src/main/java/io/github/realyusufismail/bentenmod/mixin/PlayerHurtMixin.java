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

import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Inject;
import io.github.realyusufismail.bentenmod.omnitrix.DamageHooks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The player half of the damage hook (see {@link LivingEntityHurtMixin}). */
@Mixin(Player.class)
public abstract class PlayerHurtMixin {
    // where Forge's attack event is, so both pass on the hit before difficulty changes its size.
    // Fabric's ALLOW_DAMAGE comes too late for that, and is not asked about players
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void bentenmod$allowDamage(DamageSource source, float amount,
            CallbackInfoReturnable<Boolean> cir) {
        if (!DamageHooks.allowsDamage((Player) (Object) this, source, amount)) {
            cir.setReturnValue(false);
        }
    }

    @ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), argsOnly = true)
    private float bentenmod$onHurt(float amount, DamageSource source) {
        return DamageHooks.onHurt((Player) (Object) this, source, amount);
    }
}
