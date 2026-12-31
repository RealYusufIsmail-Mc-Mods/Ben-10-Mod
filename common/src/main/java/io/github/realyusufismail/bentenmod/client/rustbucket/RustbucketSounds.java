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
package io.github.realyusufismail.bentenmod.client.rustbucket;

import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketNoise;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** Keeps at most one of each {@link RustbucketNoise} going for each Rustbucket in sight. */
public final class RustbucketSounds {
    private record Key(int vehicle, RustbucketNoise noise) {
    }

    private static final Map<Key, Loop> LOOPS = new HashMap<>();

    private RustbucketSounds() {}

    public static void tick(Minecraft client) {
        LOOPS.values().removeIf(Loop::isStopped);
        if (client.level == null) {
            return;
        }
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof RustbucketEntity vehicle) {
                for (RustbucketNoise noise : RustbucketNoise.values()) {
                    if (noise.plays(vehicle)) {
                        keep(client, vehicle, noise);
                    }
                }
            }
        }
    }

    private static void keep(Minecraft client, RustbucketEntity vehicle, RustbucketNoise noise) {
        Key key = new Key(vehicle.getId(), noise);
        Loop loop = LOOPS.get(key);
        if (loop != null) {
            // the sound engine drops loops when it reloads, and then they never tick again
            if (loop.vehicle == vehicle && client.getSoundManager().isActive(loop)) {
                return;
            }
            client.getSoundManager().stop(loop);
        }
        loop = new Loop(vehicle, noise);
        LOOPS.put(key, loop);
        client.getSoundManager().play(loop);
    }

    /** On leaving a world. */
    public static void reset() {
        LOOPS.values().forEach(Minecraft.getInstance().getSoundManager()::stop);
        LOOPS.clear();
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final RustbucketEntity vehicle;
        private final RustbucketNoise noise;

        private Loop(RustbucketEntity vehicle, RustbucketNoise noise) {
            super(noise.sound(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.vehicle = vehicle;
            this.noise = noise;
            this.looping = true;
            this.delay = 0;
            follow();
        }

        @Override
        public void tick() {
            if (this.vehicle.level() != Minecraft.getInstance().level
                    || !this.noise.plays(this.vehicle)) {
                stop();
                return;
            }
            follow();
        }

        private void follow() {
            this.x = this.vehicle.getX();
            this.y = this.vehicle.getY();
            this.z = this.vehicle.getZ();
            this.volume = this.noise.volume(this.vehicle.groundSpeed());
            this.pitch = this.noise.pitch(this.vehicle.groundSpeed());
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public boolean canPlaySound() {
            return !this.vehicle.isSilent();
        }
    }
}
