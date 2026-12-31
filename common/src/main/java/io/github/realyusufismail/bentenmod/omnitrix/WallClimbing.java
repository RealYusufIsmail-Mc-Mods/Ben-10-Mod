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

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Grey Matter's clinging. Player movement runs on the client, so the local player's client calls
 * this at the end of every tick while the power runs. Climbing keeps him against a wall, so vanilla
 * does not take him for floating.
 */
public final class WallClimbing {
    private static final double SPEED = 0.2;
    /** Under the 1/16 vanilla looks around a player before kicking him for floating. */
    private static final double GRIP = 0.05;

    private WallClimbing() {}

    /** Returns true when the player climbed or held on this tick. */
    public static boolean climb(Player player) {
        if (player.getAbilities().flying || player.isPassenger()) {
            return false;
        }
        Vec3 motion = player.getDeltaMovement();
        // the world border also stops him, but climbing it would be floating
        if (player.horizontalCollision && againstWall(player)) {
            player.setDeltaMovement(motion.x, SPEED, motion.z);
        } else if (player.isShiftKeyDown() && !player.onGround() && againstWall(player)) {
            player.setDeltaMovement(motion.x, 0, motion.z);
        } else {
            return false;
        }
        player.resetFallDistance();
        return true;
    }

    private static boolean againstWall(Player player) {
        return player.level()
            .getBlockCollisions(player, player.getBoundingBox().inflate(GRIP, 0, GRIP))
            .iterator()
            .hasNext();
    }
}
