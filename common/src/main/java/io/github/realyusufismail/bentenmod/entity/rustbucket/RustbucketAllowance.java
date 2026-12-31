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
 * How far the server lets a driver's client take a {@link RustbucketEntity}: so much for each
 * tick's worth of real time, saved up for a few, since packets arrive unevenly. A client sends its
 * packets at its own rate, however slowly the server ticks.
 */
final class RustbucketAllowance {
    private static final int BANKED_TICKS = 10;
    private static final double TICK_NANOS = 5.0E7;
    /** Rounding in what an honest client sends. Kept tiny, or many small packets would add up. */
    private static final double SLACK = 1.0E-4;

    private final double perTick;
    private double left;
    private long refilled;

    RustbucketAllowance(double perTick) {
        this.perTick = perTick;
        this.left = perTick * BANKED_TICKS;
    }

    double left() {
        return this.left;
    }

    boolean covers(double amount) {
        return amount <= this.left + SLACK;
    }

    void spend(double amount) {
        this.left = Math.max(0.0, this.left - amount);
    }

    /** @param now a time in nanoseconds that only goes forwards */
    void refill(long now) {
        double ticks = Math.max(0L, now - this.refilled) / TICK_NANOS;
        this.left = Math.min(this.perTick * BANKED_TICKS, this.left + this.perTick * ticks);
        this.refilled = now;
    }
}
