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

/** The last attack move or power each transformed player used, as told by the server. */
public final class FourArmsActions {
    /** One use of a move or power. The id tells two uses of the same one apart. */
    record Use(int action, long startTick, long id) {
        String clip() {
            return CLIPS.getOrDefault(action, "");
        }

        /** Whether it began just now, not before this player came into view. */
        boolean isFresh(long now) {
            return now - startTick <= 3;
        }
    }

    private static final Map<Integer, String> CLIPS =
            Map.ofEntries(Map.entry(FourArmsMoves.ACTION_UPPER_RIGHT, "punch_upper_right"),
                    Map.entry(FourArmsMoves.ACTION_LOWER_RIGHT, "punch_lower_right"),
                    Map.entry(FourArmsMoves.ACTION_UPPER_LEFT, "punch_upper_left"),
                    Map.entry(FourArmsMoves.ACTION_LOWER_LEFT, "punch_lower_left"),
                    Map.entry(FourArmsMoves.ACTION_HAYMAKER, "haymaker"),
                    Map.entry(FourArmsMoves.ACTION_CLAP, "clap"),
                    Map.entry(OmnitrixPowerService.ACTION_COSMIC_CHARGE, "charge"),
                    Map.entry(OmnitrixPowerService.ACTION_HOWL, "howl"),
                    Map.entry(OmnitrixPowerService.ACTION_BANDAGE_GRAB, "grab"),
                    Map.entry(OmnitrixPowerService.ACTION_LIGHTNING_STRIKE, "strike"),
                    Map.entry(OmnitrixPowerService.ACTION_FIREBALL, "fire"),
                    Map.entry(OmnitrixPowerService.ACTION_SHARDS, "shoot"),
                    Map.entry(OmnitrixPowerService.ACTION_SPIT, "spit"),
                    Map.entry(OmnitrixPowerService.ACTION_SLAM, "slam"),
                    Map.entry(OmnitrixPowerService.ACTION_DASH, "dash"),
                    Map.entry(OmnitrixPowerService.ACTION_POUNCE, "pounce"),
                    Map.entry(OmnitrixPowerService.ACTION_BITE, "bite"),
                    Map.entry(OmnitrixPowerService.ACTION_PULSE, "pulse"),
                    Map.entry(OmnitrixPowerService.ACTION_PHASE, "phase"),
                    Map.entry(OmnitrixPowerService.ACTION_ANALYSE, "analyse"),
                    Map.entry(OmnitrixPowerService.ACTION_VINE_GRAB, "whip"),
                    Map.entry(OmnitrixPowerService.ACTION_SPLIT, "split"),
                    Map.entry(OmnitrixPowerService.ACTION_EYE_BEAM, "beam"),
                    Map.entry(OmnitrixPowerService.ACTION_FLAME_JET, "flame_jet"),
                    Map.entry(OmnitrixPowerService.ACTION_TAIL_SWEEP, "tail_sweep"),
                    Map.entry(OmnitrixPowerService.ACTION_STOMP, "stomp"),
                    Map.entry(OmnitrixPowerService.ACTION_ICE_BEAM, "ice_beam"),
                    Map.entry(OmnitrixPowerService.ACTION_SEED_BOMBS, "seed_bombs"),
                    Map.entry(OmnitrixPowerService.ACTION_TORNADO_SPIN, "tornado_spin"),
                    Map.entry(OmnitrixPowerService.ACTION_LEAP, "leap"),
                    Map.entry(OmnitrixPowerService.ACTION_LEAP_LAND, "leap_land"),
                    Map.entry(OmnitrixPowerService.ACTION_DIVE, "dive"),
                    Map.entry(OmnitrixPowerService.ACTION_SHELL_GUARD, "shell_guard"),
                    Map.entry(OmnitrixPowerService.ACTION_CLIMB_AND_HIDE, "climb_and_hide"),
                    Map.entry(OmnitrixPowerService.ACTION_SLIP_PAST, "slip_past"),
                    Map.entry(OmnitrixPowerService.ACTION_MAGNETIC_PULL, "magnetic_pull"),
                    Map.entry(OmnitrixPowerService.ACTION_CRYSTAL_WALL, "crystal_wall"),
                    Map.entry(OmnitrixPowerService.ACTION_SCENT_TRACK, "scent_track"),
                    Map.entry(OmnitrixPowerService.ACTION_SCARE, "scare"),
                    Map.entry(OmnitrixPowerService.ACTION_TAKE_OVER, "take_over"),
                    Map.entry(OmnitrixPowerService.ACTION_RECALL_CLONES, "recall_clones"));
    private static final Map<Integer, Use> LATEST = new HashMap<>();
    private static long nextId;

    private FourArmsActions() {}

    /** Called from the network handler on the client thread. */
    public static void accept(int entityId, int action) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        LATEST.put(entityId, new Use(action, client.level.getGameTime(), nextId++));
        if (client.player != null && client.player.getId() == entityId) {
            if (action == FourArmsMoves.ACTION_HAYMAKER) {
                ScreenShake.start(2.4F, 14);
            } else if (action == FourArmsMoves.ACTION_CLAP) {
                ScreenShake.start(1.6F, 10);
            } else if (action == OmnitrixPowerService.ACTION_STOMP_LAND) {
                ScreenShake.start(2.0F, 12);
            }
        }
    }

    /** The last thing this player did, or null. */
    static Use latest(int entityId) {
        return LATEST.get(entityId);
    }

    /**
     * How far the shooting arm is thrust out in first person, in blocks: out as the shot leaves,
     * kicked back past rest, then settling.
     */
    static float thrust(int entityId, double now) {
        Use use = LATEST.get(entityId);
        if (use == null || use.action() != OmnitrixPowerService.ACTION_FIREBALL
                && use.action() != OmnitrixPowerService.ACTION_SHARDS
                && use.action() != OmnitrixPowerService.ACTION_VINE_GRAB) {
            return 0.0F;
        }
        double age = now - use.startTick();
        return age < 0 || age > 12 ? 0.0F
                : (float) (0.42 * Math.exp(-age / 2.6) * Math.cos(age * 0.75));
    }

    public static void clear() {
        LATEST.clear();
    }
}
