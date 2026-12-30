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

/**
 * How far a {@link RustbucketEntity} has dropped since it last had ground, water or lava under it,
 * counted by the server from the moves it accepts, and what landing then costs. Vanilla's fall
 * distance never sees it land, as the vehicle collides its boxes before vanilla moves it.
 */
final class RustbucketFall {
    /** Blocks it falls unharmed. */
    private static final double SAFE = 8.0;
    /** Twenty blocks cost 45 of its health, and sixty leave a new one just short of a wreck. */
    private static final float DAMAGE = 3.75F;
    private static final double SLACK = 1.0E-3;

    private double fallen;

    double fallen() {
        return this.fallen;
    }

    void set(double fallen) {
        this.fallen = Double.isFinite(fallen) ? Math.max(0.0, fallen) : 0.0;
    }

    /** A move from one height to another. Going up takes back what was dropped. */
    void moved(double from, double to) {
        set(this.fallen + from - to);
    }

    /**
     * It lands {@code below} where it is now.
     *
     * @return the damage that does
     */
    float land(double below) {
        double drop = this.fallen + below;
        this.fallen = 0.0;
        return drop > SAFE + SLACK ? (float) (drop - SAFE) * DAMAGE : 0.0F;
    }
}
