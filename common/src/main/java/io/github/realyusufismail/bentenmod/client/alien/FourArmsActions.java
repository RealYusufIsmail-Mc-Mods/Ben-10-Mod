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

import io.github.realyusufismail.bentenmod.omnitrix.FourArmsMoves;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixPowerService;
import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Map;

/**
 * The power and Four Arms clips. Holds the Four Arms move each player last made, as told by the
 * server. The animation controllers read it to play the matching arm clip, and the local player's
 * own moves start the screen shake.
 */
public final class FourArmsActions {
    private record Active(int action, long startTick) {
    }

    private static final String[] ARM_CLIPS =
            {"punch_upper_right", "punch_lower_right", "punch_upper_left", "punch_lower_left"};
    private static final Map<Integer, Active> ACTIVE = new HashMap<>();

    private FourArmsActions() {}

    /** Called from the network handler on the client thread. */
    public static void accept(int entityId, int action) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        ACTIVE.put(entityId, new Active(action, client.level.getGameTime()));
        if (client.player != null && client.player.getId() == entityId) {
            if (action == FourArmsMoves.ACTION_HAYMAKER) {
                ScreenShake.start(2.4F, 14);
            } else if (action == FourArmsMoves.ACTION_CLAP) {
                ScreenShake.start(1.6F, 10);
            }
        }
    }

    /** How long a move's clip stays selected, in ticks. */
    static int duration(int action) {
        return switch (action) {
            case FourArmsMoves.ACTION_HAYMAKER -> 13;
            case FourArmsMoves.ACTION_CLAP -> 11;
            case OmnitrixPowerService.ACTION_COSMIC_CHARGE -> 30;
            case OmnitrixPowerService.ACTION_HOWL -> 20;
            case OmnitrixPowerService.ACTION_BANDAGE_GRAB -> 14;
            case OmnitrixPowerService.ACTION_LIGHTNING_STRIKE -> 16;
            default -> 8;
        };
    }

    /** The clip name (without the {@code animation.fourarms.} prefix) to play, or null. */
    public static String clip(int entityId, long now) {
        Active active = ACTIVE.get(entityId);
        if (active == null) {
            return null;
        }
        long age = now - active.startTick;
        if (age < 0 || age >= duration(active.action)) {
            return null;
        }
        return switch (active.action) {
            case FourArmsMoves.ACTION_HAYMAKER -> "haymaker";
            case FourArmsMoves.ACTION_CLAP -> "clap";
            default -> active.action >= 0 && active.action < ARM_CLIPS.length
                    ? ARM_CLIPS[active.action]
                    : null;
        };
    }

    /** The full {@code alien.clip} of a power's animation, or null. */
    public static String powerClip(int entityId, long now) {
        Active active = ACTIVE.get(entityId);
        if (active == null) {
            return null;
        }
        long age = now - active.startTick;
        if (age < 0 || age >= duration(active.action)) {
            return null;
        }
        return switch (active.action) {
            case OmnitrixPowerService.ACTION_COSMIC_CHARGE -> "waybig.charge";
            case OmnitrixPowerService.ACTION_HOWL -> "blitzwolfer.howl";
            case OmnitrixPowerService.ACTION_BANDAGE_GRAB -> "snareoh.grab";
            case OmnitrixPowerService.ACTION_LIGHTNING_STRIKE -> "frankenstrike.strike";
            default -> null;
        };
    }

    public static void clear() {
        ACTIVE.clear();
    }
}
