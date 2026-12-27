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

import io.github.realyusufismail.bentenmod.omnitrix.ClientOmnitrixState;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixService;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSnapshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps JSON alien dimensions when vanilla refreshes a player's pose or bounding box. Targets
 * Player because it overrides getDimensions without calling Entity's.
 */
@Mixin(Player.class)
public abstract class EntityDimensionsMixin {
    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
    private void bentenmod$applyAlienDimensions(Pose pose,
            CallbackInfoReturnable<EntityDimensions> callback) {
        Player player = (Player) (Object) this;
        float width;
        float height;
        if (player instanceof ServerPlayer serverPlayer) {
            var definition = OmnitrixService.activeDefinition(serverPlayer).orElse(null);
            if (definition == null) {
                return;
            }
            width = definition.width();
            height = definition.height();
        } else {
            OmnitrixSnapshot snapshot = ClientOmnitrixState.get(player.getUUID());
            if (snapshot == null || snapshot.currentAlien() == null || snapshot.width() <= 0
                    || snapshot.height() <= 0) {
                return;
            }
            width = snapshot.width();
            height = snapshot.height();
        }
        callback.setReturnValue(EntityDimensions.scalable(width, height));
    }
}
