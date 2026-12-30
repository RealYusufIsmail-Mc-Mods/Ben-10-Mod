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

import io.github.realyusufismail.bentenmod.alien.power.PowerTypes;
import io.github.realyusufismail.bentenmod.omnitrix.BodyPowers;
import io.github.realyusufismail.bentenmod.omnitrix.ClientOmnitrixState;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSnapshot;
import io.github.realyusufismail.bentenmod.omnitrix.WallClimbing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * What a running second power does to the local player, whose movement is the client's: Grey Matter
 * climbs, and Cannonbolt's shell takes the keys away.
 */
public final class SecondPowerClientEffects {
    private SecondPowerClientEffects() {}

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.isPaused()) {
            return;
        }
        ResourceLocation running = running(player);
        if (PowerTypes.SHELL_GUARD.id().equals(running)) {
            if (!(player.input instanceof HeldStill)) {
                player.input = new HeldStill(player.input);
            }
            // the input already holds him; the server's speed modifier would zoom the view in
            AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.removeModifier(BodyPowers.SHELL_SPEED_ID);
            }
        } else if (player.input instanceof HeldStill held) {
            player.input = held.keys;
        }
        if (PowerTypes.CLIMB_AND_HIDE.id().equals(running)) {
            WallClimbing.climb(player);
        }
    }

    private static ResourceLocation running(LocalPlayer player) {
        OmnitrixSnapshot state = ClientOmnitrixState.get(player.getUUID());
        if (state == null || state.secondPowerUntil() <= player.level().getGameTime()) {
            return null;
        }
        return state.hud().secondaryPower();
    }

    /** No walking and no jumping; sneaking is left to the keys. */
    private static final class HeldStill extends Input {
        private final Input keys;

        private HeldStill(Input keys) {
            this.keys = keys;
        }

        @Override
        public void tick(boolean slowDown, float slowDownFactor) {
            keys.tick(slowDown, slowDownFactor);
            // auto-jump writes to these between ticks
            up = down = left = right = jumping = false;
            forwardImpulse = leftImpulse = 0;
            shiftKeyDown = keys.shiftKeyDown;
        }
    }
}
