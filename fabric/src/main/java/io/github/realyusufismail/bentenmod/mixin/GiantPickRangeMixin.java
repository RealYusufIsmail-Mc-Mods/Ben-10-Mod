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

import io.github.realyusufismail.bentenmod.omnitrix.GiantForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Block reach for a giant form. Forge does this with its reach attribute. */
@Mixin(MultiPlayerGameMode.class)
public abstract class GiantPickRangeMixin {
    @Inject(method = "getPickRange", at = @At("RETURN"), cancellable = true)
    private void bentenmod$giantReach(CallbackInfoReturnable<Float> callback) {
        var player = Minecraft.getInstance().player;
        if (player != null && GiantForm.isGiant(player)) {
            callback.setReturnValue(callback.getReturnValueF() + (float) GiantForm.REACH_BONUS);
        }
    }
}
