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

import io.github.realyusufismail.bentenmod.alien.AlienDefinition;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a form too tall for ordinary rooms (Way Big) needs beyond a bigger hitbox. */
public final class GiantForm {
    private static final float MIN_HEIGHT = 4.0F;
    public static final float STEP_HEIGHT = 1.25F;
    /** Vanilla gives the server's player a taller step than the client's. */
    private static final float CLIENT_STEP_HEIGHT = 0.6F;
    private static final float SERVER_STEP_HEIGHT = 1.0F;
    /** Extra blocks of reach: from that eye height vanilla's reach ends above the ground. */
    public static final double REACH_BONUS = 6.0;
    /** Extra blocks the third-person camera sits back. */
    public static final double CAMERA_EXTRA = 10.0;
    /**
     * Shifts tried when the spot the player stands on is too tight. Sideways they are parts of half
     * the difference in width, so the player's own column stays inside the checked box and they
     * can't be moved through a wall.
     */
    private static final double[] SIDE = {0, 0.5, -0.5, 1.0, -1.0};
    private static final double HUMAN_WIDTH = 0.6;
    private static final double[] UP = {0, 0.5, 1.0};

    private GiantForm() {}

    public static boolean isGiant(double height) {
        return height > MIN_HEIGHT;
    }

    /** Whether the player, server or client, is currently in a giant form. */
    public static boolean isGiant(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return OmnitrixService.activeDefinition(serverPlayer)
                .map(definition -> isGiant(definition.height()))
                .orElse(false);
        }
        OmnitrixSnapshot snapshot = ClientOmnitrixState.get(player.getUUID());
        return snapshot != null && snapshot.currentAlien() != null && isGiant(snapshot.height());
    }

    public static double reachBonus(Player player) {
        return isGiant(player) ? REACH_BONUS : 0;
    }

    /** Sets or restores the step height; leaves alone a value another mod has set. */
    public static void applyStepHeight(Player player, boolean giant) {
        if (giant) {
            if (player.maxUpStep() < STEP_HEIGHT) {
                player.setMaxUpStep(STEP_HEIGHT);
            }
        } else if (player.maxUpStep() == STEP_HEIGHT) {
            player.setMaxUpStep(
                    player instanceof ServerPlayer ? SERVER_STEP_HEIGHT : CLIENT_STEP_HEIGHT);
        }
    }

    /** Whether no block intersects the form's hitbox at the player's feet. */
    static boolean fits(ServerPlayer player, AlienDefinition definition, Vec3 feet, double margin) {
        AABB box = AABB.ofSize(feet.add(0, definition.height() / 2.0, 0), definition.width(),
                definition.height(), definition.width());
        return !player.serverLevel()
            .getBlockCollisions(player, box.deflate(margin))
            .iterator()
            .hasNext();
    }

    /** The player's position, or one close by, where the form fits; null when there is none. */
    static Vec3 findRoom(ServerPlayer player, AlienDefinition definition, double margin) {
        Vec3 position = player.position();
        double side = Math.max(0.0, definition.width() - HUMAN_WIDTH) / 2.0;
        for (double up : UP) {
            for (double x : SIDE) {
                for (double z : SIDE) {
                    Vec3 candidate = position.add(x * side, up, z * side);
                    if (fits(player, definition, candidate, margin)) {
                        return candidate;
                    }
                }
            }
        }
        return null;
    }
}
