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

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * The loops a driven {@link RustbucketEntity} makes, from vanilla's sounds: which should be playing
 * and how, as a client hears it. Neither of the two sounds has a subtitle.
 */
public enum RustbucketNoise {
    ENGINE(0.25F, 0.8F, 0.6F, 1.5F),
    THRUSTERS(0.6F, 0.9F, 0.8F, 1.3F);

    private final float quiet;
    private final float loud;
    private final float low;
    private final float high;

    RustbucketNoise(float quiet, float loud, float low, float high) {
        this.quiet = quiet;
        this.loud = loud;
        this.low = low;
        this.high = high;
    }

    public SoundEvent sound() {
        return this == ENGINE ? SoundEvents.MINECART_INSIDE : SoundEvents.ELYTRA_FLYING;
    }

    /** The one rule that starts a loop and stops it. A wreck has no driver. */
    public boolean plays(RustbucketEntity vehicle) {
        return !vehicle.isRemoved() && vehicle.driver() != null
                && (this == ENGINE || vehicle.isThrusting());
    }

    public float volume(double speed) {
        return Mth.lerp(share(speed), this.quiet, this.loud);
    }

    public float pitch(double speed) {
        return Mth.lerp(share(speed), this.low, this.high);
    }

    /** Of the top speed. */
    private static float share(double speed) {
        return (float) Mth.clamp(speed / RustbucketDrive.THRUST, 0.0, 1.0);
    }
}
