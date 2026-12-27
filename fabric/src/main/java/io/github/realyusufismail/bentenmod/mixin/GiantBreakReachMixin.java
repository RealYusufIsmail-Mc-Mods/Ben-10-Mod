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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.Final;

/** Lets the server accept a giant breaking blocks from further away. */
@Mixin(ServerPlayerGameMode.class)
public abstract class GiantBreakReachMixin {
    @Shadow
    @Final
    protected ServerPlayer player;

    @Redirect(method = "handleBlockBreakAction", at = @At(value = "FIELD",
            opcode = Opcodes.GETSTATIC,
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;MAX_INTERACTION_DISTANCE:D"))
    private double bentenmod$giantInteractionDistance() {
        double bonus = GiantForm.reachBonus(this.player);
        return bonus == 0 ? ServerGamePacketListenerImpl.MAX_INTERACTION_DISTANCE
                : Mth.square(
                        Math.sqrt(ServerGamePacketListenerImpl.MAX_INTERACTION_DISTANCE) + bonus);
    }
}
