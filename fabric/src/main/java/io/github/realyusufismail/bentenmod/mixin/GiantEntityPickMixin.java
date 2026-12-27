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
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Entity reach for a giant form: vanilla caps it with constants of its own. */
@Mixin(GameRenderer.class)
public abstract class GiantEntityPickMixin {
    @ModifyConstant(method = "pick", constant = @Constant(doubleValue = 6.0))
    private double bentenmod$giantCreativeReach(double reach) {
        var player = Minecraft.getInstance().player;
        return player == null ? reach : reach + GiantForm.reachBonus(player);
    }

    /** The survival limit is a squared distance. */
    @ModifyConstant(method = "pick", constant = @Constant(doubleValue = 9.0))
    private double bentenmod$giantSurvivalReach(double squared) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return squared;
        }
        double reach = Math.sqrt(squared) + GiantForm.reachBonus(player);
        return reach * reach;
    }
}
