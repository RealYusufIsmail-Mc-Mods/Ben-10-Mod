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
package io.github.realyusufismail.bentenmod.omnitrix;

import io.github.realyusufismail.bentenmod.client.alien.AlienFlightEffects;
import io.github.realyusufismail.bentenmod.client.alien.SecondPowerClientEffects;
import io.github.realyusufismail.bentenmod.client.alien.ScreenShake;
import io.github.realyusufismail.bentenmod.client.alien.GiantFormClient;
import io.github.realyusufismail.bentenmod.client.omnitrix.AlienPanelHud;
import io.github.realyusufismail.bentenmod.client.rustbucket.RustbucketHud;
import io.github.realyusufismail.bentenmod.client.rustbucket.RustbucketSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Client countdown and the final-ten-second warning. */
public final class OmnitrixHud {
    private static int lastBeepSecond = -1;

    private OmnitrixHud() {}

    public static void tick(Minecraft client) {
        AlienFlightEffects.tick(client);
        SecondPowerClientEffects.tick(client);
        ScreenShake.tick(client);
        GiantFormClient.tick(client);
        RustbucketSounds.tick(client);
        if (client.player == null || client.level == null) {
            lastBeepSecond = -1;
            return;
        }
        OmnitrixSnapshot state = ClientOmnitrixState.get(client.player.getUUID());
        if (state == null || state.currentAlien() == null || state.timeoutDisabled()) {
            lastBeepSecond = -1;
            return;
        }
        int seconds = remainingSeconds(state.expiresAt() - client.level.getGameTime());
        if (seconds < 1 || seconds > 10) {
            lastBeepSecond = -1;
            return;
        }
        if (seconds != lastBeepSecond) {
            client.level.playLocalSound(client.player.blockPosition(),
                    SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.35F,
                    1.55F + (10 - seconds) * 0.04F, false);
            lastBeepSecond = seconds;
        }
    }

    public static void render(GuiGraphics graphics, Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        AlienPanelHud.render(graphics, client);
        RustbucketHud.render(graphics, client);
        OmnitrixSnapshot state = ClientOmnitrixState.get(client.player.getUUID());
        if (state == null || state.currentAlien() == null || state.timeoutDisabled()) {
            return;
        }
        long remaining = state.expiresAt() - client.level.getGameTime();
        if (remaining <= 0) {
            return;
        }
        int seconds = remainingSeconds(remaining);
        int color = seconds <= 10 ? 0xFFFF5555 : 0xFF55FF55;
        int x = client.getWindow().getGuiScaledWidth() / 2 + 96;
        int y = client.getWindow().getGuiScaledHeight() - 22;
        graphics.drawString(client.font, Component.literal(formatTicks(remaining)), x, y, color,
                true);
        long gameTime = client.level.getGameTime();
        int barY = y + 11;
        barY += drawCooldownBar(graphics, x, barY, state.powerCooldownUntil() - gameTime,
                state.powerCooldownTicks(), 0xFF55FF55);
        drawCooldownBar(graphics, x, barY, state.secondaryCooldownUntil() - gameTime,
                state.secondaryCooldownTicks(), 0xFFFFAA00);
    }

    /** Draws a drain-down cooldown bar and returns the height it used (0 when not drawn). */
    private static int drawCooldownBar(GuiGraphics graphics, int x, int y, long remaining,
            int total, int color) {
        if (total <= 20 || remaining <= 0) {
            return 0;
        }
        int barWidth = 56;
        int fillWidth = (int) Math.ceil(barWidth * Math.min(1.0, remaining / (double) total));
        graphics.fill(x, y, x + barWidth, y + 3, 0xB0203020);
        graphics.fill(x + barWidth - fillWidth, y, x + barWidth, y + 3, color);
        return 5;
    }

    public static void reset() {
        lastBeepSecond = -1;
        AlienPanelHud.reset();
        RustbucketSounds.reset();
    }

    public static String formatTicks(long ticks) {
        int seconds = remainingSeconds(ticks);
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private static int remainingSeconds(long ticks) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, (ticks + 19) / 20));
    }
}
