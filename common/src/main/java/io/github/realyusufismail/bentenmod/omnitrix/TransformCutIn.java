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

/**
 * The second before a transformation: the watch arm comes up, the dial pops out and the other hand
 * slams it. The request to the server goes out on the slam, so the flash lands with it.
 */
public final class TransformCutIn {
    public static final int DIAL_UP_TICK = 5;
    public static final int SLAM_TICK = 15;
    /** The arms drop again by now if the server turned the request down. */
    private static final int END_TICK = 25;

    private Runnable request;
    private int age = -1;

    /** False if one is already playing, so a second pick can't send a second request. */
    public boolean begin(Runnable requestTransform) {
        if (isActive()) {
            return false;
        }
        this.request = requestTransform;
        this.age = 0;
        return true;
    }

    /**
     * @param ready false while the dial screen is still closing
     * @param skip send the request at once and drop the rest
     */
    public void tick(boolean ready, boolean skip) {
        if (!isActive() || !ready && this.age == 0) {
            return;
        }
        this.age++;
        if (skip || this.age >= SLAM_TICK) {
            send();
        }
        if (skip || this.age >= END_TICK) {
            stop();
        }
    }

    private void send() {
        Runnable pending = this.request;
        this.request = null;
        if (pending != null) {
            pending.run();
        }
    }

    /** Ends it without asking for anything, for example once the alien has arrived. */
    public void stop() {
        this.age = -1;
        this.request = null;
    }

    public boolean isActive() {
        return this.age >= 0;
    }

    public int age() {
        return this.age;
    }

    /** 0 to 1: how far the watch arm is up. */
    public float raise(float partialTick) {
        return ease(0, 6, partialTick) * (1 - ease(19, END_TICK, partialTick));
    }

    /** 0 to 1: how far the dial stands out. */
    public float dial(float partialTick) {
        return ease(DIAL_UP_TICK, 8, partialTick) * (1 - ease(14.6F, 15.6F, partialTick));
    }

    /** 0 to 1: how far the other hand has swung up over the watch. */
    public float windUp(float partialTick) {
        return ease(8, 12.5F, partialTick);
    }

    /** 0 to 1: from above the watch down onto the dial. */
    public float slam(float partialTick) {
        return ease(13.4F, 15.4F, partialTick);
    }

    /** 0 to 1 and back: the knock the watch arm takes. */
    public float jolt(float partialTick) {
        return ease(15, 15.6F, partialTick) * (1 - ease(15.6F, 18, partialTick));
    }

    private float ease(float from, float to, float partialTick) {
        if (!isActive()) {
            return 0;
        }
        float x = Math.max(0, Math.min(1, (this.age + partialTick - from) / (to - from)));
        return x * x * (3 - 2 * x);
    }
}
