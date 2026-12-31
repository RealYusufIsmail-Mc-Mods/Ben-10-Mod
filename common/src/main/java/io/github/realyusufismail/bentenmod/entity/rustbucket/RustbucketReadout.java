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
package io.github.realyusufismail.bentenmod.entity.rustbucket;

import net.minecraft.util.Mth;

/**
 * What the driver's HUD shows and where, worked out from what a client has of the vehicle. Nothing
 * here draws.
 *
 * @param health from 0 to 1
 * @param energy from 0 to 1
 * @param runDry whether the thrusters are out until more energy is back
 * @param speed in blocks a second
 * @param missileSeconds until the pod is ready, when it is waiting
 */
public record RustbucketReadout(float health, float energy, boolean wreck, boolean runDry,
        int speed, Missile missile, int missileSeconds) {

    public static final int WIDTH = 58;
    public static final int ROW = 9;
    /** Above and below the rows together. */
    public static final int PADDING = 3;
    /** The hotbar's middle to the panel's left edge, past the Omnitrix's timer and its bars. */
    private static final int BESIDE_TIMER = 154;
    private static final int MARGIN = 4;

    public enum Missile {
        NOT_FITTED,
        READY,
        WAITING,
        NO_ENERGY
    }

    public record Place(int x, int y, int width, int height) {
    }

    public static RustbucketReadout of(RustbucketEntity vehicle) {
        Missile missile = !vehicle.hasMissilePod() ? Missile.NOT_FITTED
                : vehicle.missileSeconds() > 0 ? Missile.WAITING
                        : vehicle.energy() < RustbucketWeapons.MISSILE_COST ? Missile.NO_ENERGY
                                : Missile.READY;
        return new RustbucketReadout(vehicle.health() / RustbucketEntity.MAX_HEALTH,
                vehicle.energy() / RustbucketEntity.MAX_ENERGY, vehicle.isWreck(),
                !vehicle.thrustersReady(),
                Mth.clamp((int) Math.round(vehicle.groundSpeed() * 20.0), 0, 99), missile,
                vehicle.missileSeconds());
    }

    public int rows() {
        return this.missile == Missile.NOT_FITTED ? 3 : 4;
    }

    /**
     * Beside the Omnitrix's timer, right of the hotbar and clear of the chat. A window too narrow
     * for that has the chat and the hotbar right across it, so there it goes top left, clear of the
     * boss bars.
     */
    public Place place(int screenWidth, int screenHeight) {
        int height = rows() * ROW + PADDING;
        int beside = screenWidth / 2 + BESIDE_TIMER;
        if (beside + WIDTH < screenWidth) {
            return new Place(beside, screenHeight - height - PADDING, WIDTH, height);
        }
        return new Place(MARGIN, MARGIN, WIDTH, height);
    }
}
