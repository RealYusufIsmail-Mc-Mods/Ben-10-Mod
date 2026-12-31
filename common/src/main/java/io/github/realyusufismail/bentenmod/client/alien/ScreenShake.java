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

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A short damped camera shake for the local player. Each tick moves the view by the difference
 * between this tick's offset and the last, so the shake always ends back where the player aimed.
 */
public final class ScreenShake {
    private static int total;
    private static int remaining;
    private static float amplitude;
    private static float lastPitch;
    private static float lastYaw;

    private ScreenShake() {}

    /** Starts (or restarts) a shake of {@code amp} degrees fading over {@code ticks} ticks. */
    public static void start(float amp, int ticks) {
        amplitude = amp;
        total = Math.max(1, ticks);
        remaining = total;
    }

    /** Shakes if the local player is within {@code range} blocks of a point. */
    public static void around(Vec3 at, double range, float amp, int ticks) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.position().closerThan(at, range)) {
            start(amp, ticks);
        }
    }

    /** Forgets any shake in progress (logout), so it can't leak into the next world. */
    public static void reset() {
        total = 0;
        remaining = 0;
        lastPitch = 0;
        lastYaw = 0;
    }

    public static void tick(Minecraft client) {
        var player = client.player;
        float pitch = 0;
        float yaw = 0;
        if (player != null && remaining > 0) {
            float fade = remaining / (float) total;
            int elapsed = total - remaining;
            pitch = amplitude * fade * fade * Mth.sin(elapsed * 2.3F);
            yaw = amplitude * 0.6F * fade * Mth.cos(elapsed * 1.9F);
            remaining--;
        } else {
            remaining = 0;
        }
        if (player != null) {
            float dPitch = pitch - lastPitch;
            float dYaw = yaw - lastYaw;
            if (dPitch != 0 || dYaw != 0) {
                player.setXRot(Mth.clamp(player.getXRot() + dPitch, -90.0F, 90.0F));
                player.setYRot(player.getYRot() + dYaw);
            }
        }
        lastPitch = pitch;
        lastYaw = yaw;
    }
}
