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
package io.github.realyusufismail.bentenmod.entity.animation;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

/**
 * Plays idle and the gait that fits how fast the entity really moves, with feet that keep pace with
 * the ground.
 *
 * <p>
 * GeckoLib works a clip's position out as speed times elapsed time, so any change of speed makes
 * the whole stride jump. This controller adds up the position frame by frame instead, from a
 * smoothed speed, and carries the remainder over when a loop starts again.
 */
public class LocomotionController<T extends Entity & GeoEntity> extends EntityClockController<T> {
    /** Ticks the measured speed takes to settle; mobs speed up and slow down every tick. */
    private static final double SMOOTHING_TICKS = 3.0;
    /** Climb in one tick that counts as a jump, when strides restart at take-off. */
    private static final double TAKE_OFF = 0.08;

    /**
     * A looping clip and the ground speed, in blocks per tick, at which its feet do not slide.
     * Playback follows the entity's speed between the two limits.
     */
    public record Gait(RawAnimation clip, double speed, double slowest, double fastest) {
        public static Gait onFoot(RawAnimation clip, double speed) {
            return new Gait(clip, speed, 0.4, 2.2);
        }

        /** Wings and hovering bodies hardly change their beat with speed. */
        public static Gait inFlight(RawAnimation clip, double speed) {
            return new Gait(clip, speed, 0.8, 1.5);
        }

        /**
         * A clip timed to the entity's own physics, such as a hop: it always plays at its own pace.
         */
        public static Gait timed(RawAnimation clip, double speed) {
            return new Gait(clip, speed, 1.0, 1.0);
        }
    }

    private final RawAnimation idle;
    private final Gait[] gaits;
    private boolean restartAtTakeOff;

    private int gait = -1; // -1 is idle
    private double speed;
    private double phase;
    private double lastTick = Double.NaN;
    private boolean wasRunning;
    private boolean rising;

    /** @param gaits slowest first */
    public LocomotionController(T entity, String name, int transitionTicks, RawAnimation idle,
            Gait... gaits) {
        super(entity, name, transitionTicks, LocomotionController::choose);
        this.idle = idle;
        this.gaits = gaits;
    }

    /** Starts the stride again each time the entity jumps, so a hop's kick meets its take-off. */
    public LocomotionController<T> restartAtTakeOff() {
        this.restartAtTakeOff = true;
        return this;
    }

    private static <T extends Entity & GeoEntity> PlayState choose(AnimationState<T> state) {
        LocomotionController<T> self = (LocomotionController<T>) state.getController();
        return state.setAndContinue(self.gait < 0 ? self.idle : self.gaits[self.gait].clip());
    }

    @Override
    protected double adjustTick(double tick) {
        boolean running = getAnimationState() == State.RUNNING;
        if (this.shouldResetTick) {
            super.adjustTick(tick);
            double length =
                    this.currentAnimation == null ? 0 : this.currentAnimation.animation().length();
            boolean looped = running && this.wasRunning && length > 0 && this.phase >= length;
            this.phase = looped ? this.phase % length : 0;
            this.wasRunning = running;
            this.lastTick = tick;
            return this.phase;
        }
        if (Double.isNaN(this.lastTick)) {
            this.lastTick = tick;
        }
        double elapsed = tick - this.lastTick;
        this.lastTick = tick;
        if (elapsed > 0) {
            measure(elapsed);
            this.phase += elapsed * (running ? playbackRate() : 1.0);
        }
        this.wasRunning = running;
        return this.phase;
    }

    private void measure(double elapsed) {
        T entity = this.animatable;
        double x = entity.getX() - entity.xo;
        double y = entity.getY() - entity.yo;
        double z = entity.getZ() - entity.zo;
        double now = entity.isNoGravity() ? Math.sqrt(x * x + y * y + z * z) : Math.hypot(x, z);
        this.speed += (now / scale() - this.speed) * (1 - Math.exp(-elapsed / SMOOTHING_TICKS));

        boolean climbs = y > TAKE_OFF;
        if (this.restartAtTakeOff && climbs && !this.rising && this.gait >= 0
                && getAnimationState() == State.RUNNING) {
            this.phase = 0;
        }
        this.rising = climbs;

        // each change needs a little more speed than going back does, so the clip never flickers
        while (this.gait + 1 < this.gaits.length && this.speed > 1.03 * boundary(this.gait + 1)) {
            this.gait++;
        }
        while (this.gait >= 0 && this.speed < (this.gait == 0 ? 0.5 : 0.9) * boundary(this.gait)) {
            this.gait--;
        }
    }

    /** The speed at which a gait takes over from the one below it. */
    private double boundary(int index) {
        return index == 0 ? 0.2 * this.gaits[0].speed()
                : (this.gaits[index - 1].speed() + this.gaits[index].speed()) / 2.0;
    }

    private double playbackRate() {
        if (this.gait < 0) {
            return 1.0;
        }
        Gait current = this.gaits[this.gait];
        return Mth.clamp(this.speed / current.speed(), current.slowest(), current.fastest());
    }

    /** Young animals take shorter strides, so their legs must move faster. */
    private double scale() {
        return this.animatable instanceof LivingEntity living ? living.getScale() : 1.0;
    }
}
