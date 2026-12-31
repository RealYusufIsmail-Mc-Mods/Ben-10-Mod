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

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.state.BoneSnapshot;

import java.util.Map;

/**
 * Moves an alien's whole body: idle, walk, run, jump, fly, roll and the transformation. Strides
 * keep pace with how far the player really moves each tick, so feet do not slide, and it works for
 * other players, whose velocity the client is never told.
 */
final class AlienMovementController extends PlayerClockController {
    /** Ground speeds, in blocks per tick, the clips are made for (see alien_clips.py). */
    private static final double WALK_SPEED = 0.216;
    private static final double RUN_SPEED = 0.3;
    private static final Map<String, Double> FAST_RUNNERS = Map.of("xlr8", 0.6, "wildmutt", 0.35);
    private static final double ROLL_SPEED = 0.64;
    private static final double SMOOTHING_TICKS = 2.0;
    private static final int BLEND_TICKS = 3;
    /** Ticks off the ground before it counts as a jump, so a step down does not. */
    private static final double JUMP_TICKS = 2.0;
    /** Ticks in the air after which another player's flyer must be flying. */
    private static final double FLIGHT_TICKS = 14.0;

    private double speed;
    private boolean backwards;
    private double airborneTicks;
    private double rate = 1.0;
    private double phase;
    private double lastTick = Double.NaN;

    AlienMovementController(AlienPlayerAnimatable animatable) {
        super(animatable, "alien_movement", BLEND_TICKS, state -> {
            AlienMovementController self = (AlienMovementController) state.getController();
            return self.choose(state);
        });
    }

    /** 1 when standing still on the ground, 0 on the move or in the air. */
    float stillness() {
        return this.airborneTicks > 0 ? 0.0F : 1.0F - (float) Mth.clamp(this.speed / 0.08, 0, 1);
    }

    @Override
    void processAt(double tick, AbstractClientPlayer player,
            CoreGeoModel<AlienPlayerAnimatable> model, AnimationState<AlienPlayerAnimatable> state,
            Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
            boolean crashWhenCantFindBone) {
        double elapsed =
                Double.isNaN(this.lastTick) ? 0 : Mth.clamp(tick - this.lastTick, 0.0, 5.0);
        this.lastTick = tick;
        measure(player, elapsed);
        if (getAnimationState() == State.RUNNING) {
            this.phase += elapsed * this.rate;
        } else {
            this.phase += elapsed;
        }
        super.processAt(tick, player, model, state, bones, snapshots, crashWhenCantFindBone);
    }

    private void measure(AbstractClientPlayer player, double elapsed) {
        double x = player.getX() - player.xo;
        double z = player.getZ() - player.zo;
        double now = Math.hypot(x, z);
        this.speed += (now - this.speed) * (1 - Math.exp(-elapsed / SMOOTHING_TICKS));
        double facing = player.yBodyRot * Mth.DEG_TO_RAD;
        double forward = -Math.sin(facing) * x + Math.cos(facing) * z;
        if (now > 0.02) {
            this.backwards = forward < -0.4 * now;
        }
        boolean supported = player.onGround() || player.isInWater() || player.isPassenger()
                || player.onClimbable();
        this.airborneTicks = supported ? 0 : this.airborneTicks + elapsed;
    }

    private PlayState choose(AnimationState<AlienPlayerAnimatable> state) {
        AbstractClientPlayer player = this.animatable.player();
        ResourceLocation alien = this.animatable.alienId();
        if (alien == null) {
            return PlayState.STOP;
        }
        String name = alien.getPath();
        String clip;
        this.rate = 1.0;
        // the change starts out tiny, and a blend into it would show the alien at full size first
        setTransitionLength(this.animatable.isTransforming() ? 0 : BLEND_TICKS);
        if (this.animatable.isTransforming()) {
            return state.setAndContinue(RawAnimation.begin().thenPlay(clipName(name, "transform")));
        } else if (this.speed > 0.6 && AlienFlight.hasAnimation(alien, "roll")) {
            clip = "roll";
            this.rate = Math.min(this.speed / ROLL_SPEED, 2.5);
        } else if (isFlying(player) && AlienFlight.hasFlyAnimation(alien)) {
            clip = "fly";
        } else if (this.airborneTicks > JUMP_TICKS && AlienFlight.hasAnimation(alien, "jump")) {
            clip = "jump";
        } else if (this.speed < 0.02) {
            clip = "idle";
        } else if (player.isSprinting() && !player.isInWater() && !this.backwards
                && AlienFlight.hasAnimation(alien, "run")) {
            clip = "run";
            this.rate = Mth.clamp(this.speed / FAST_RUNNERS.getOrDefault(name, RUN_SPEED), 0.4, 2);
        } else {
            clip = "walk";
            this.rate = Mth.clamp(this.speed / WALK_SPEED, 0.2, 2) * (this.backwards ? -1 : 1);
        }
        return state.setAndContinue(RawAnimation.begin().thenLoop(clipName(name, clip)));
    }

    private boolean isFlying(AbstractClientPlayer player) {
        return AlienFlight.isFlying(player) || !player.isLocalPlayer()
                && this.airborneTicks > FLIGHT_TICKS && player.getY() - player.yo > -0.35;
    }

    private static String clipName(String alien, String clip) {
        return "animation." + alien + "." + clip;
    }

    @Override
    protected double adjustTick(double tick) {
        if (this.shouldResetTick) {
            super.adjustTick(tick);
            this.phase = 0;
        }
        if (getAnimationState() == State.RUNNING && this.currentAnimation != null
                && !this.animatable.isTransforming()) {
            // wrapped here rather than by GeckoLib, because walking backwards plays it in reverse
            this.phase = Mth.positiveModulo(this.phase, this.currentAnimation.animation().length());
        }
        return this.phase;
    }
}
