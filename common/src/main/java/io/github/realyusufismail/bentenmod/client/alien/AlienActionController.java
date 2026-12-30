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

import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixPowerService;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.keyframe.AnimationPoint;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.state.BoneSnapshot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Plays attacks and powers over whatever the body is doing. A clip opens on its first pose, reached
 * from the pose on screen within two ticks, so repeated shots keep the arm up, and the end eases
 * back into the walk. While the player moves, the legs belong to the walk.
 */
final class AlienActionController extends PlayerClockController {
    private static final double BLEND_IN_TICKS = 2.0;
    private static final double BLEND_OUT_TICKS = 4.0;
    /** Mining swings every few ticks; a punch gets this long before the next one replaces it. */
    private static final double SHORTEST_PUNCH = 5.0;
    /** Clips that throw the whole body and so keep the legs even in the air. */
    private static final Set<String> WHOLE_BODY = Set.of("pounce", "dash", "stomp", "leap",
            "leap_land", "dive", "shell_guard", "climb_and_hide");
    /** Clips held for as long as a power lasts, which the server can end early. */
    private static final Set<String> LASTING = Set.of("leap", "dive", "shell_guard", "slip_past");
    private static final List<String> LEG_BONES = List.of("_leg", "_shin", "_foot", "_hand");
    /**
     * Long clips of an alien that walks on its arms too, so moving has to take those back as well.
     */
    private static final Set<String> ON_ALL_FOURS = Set.of("scent_track");

    /** What is playing: which clip, when it began, and what to call it to tell two uses apart. */
    private record Playing(String clip, double startedAt, double length, long use) {
    }

    private final AlienMovementController movement;
    private final Map<String, float[]> shown = new HashMap<>();
    private final Map<String, float[]> from = new HashMap<>();
    private Playing playing;
    private long lastUse = Long.MIN_VALUE;
    private int lastSwingTime;
    private boolean wasSwinging;
    private boolean otherHand;
    private double age;

    AlienActionController(AlienPlayerAnimatable animatable, AlienMovementController movement) {
        super(animatable, "alien_action", 0, state -> {
            AlienActionController self = (AlienActionController) state.getController();
            ResourceLocation alien = self.animatable.alienId();
            if (self.playing == null || alien == null) {
                return PlayState.STOP;
            }
            return state.setAndContinue(RawAnimation.begin()
                .thenPlay("animation." + alien.getPath() + "." + self.playing.clip()));
        });
        this.movement = movement;
    }

    /** The clip on screen, or null. */
    String clip() {
        return this.playing == null ? null : this.playing.clip();
    }

    /** How much of the clip shows, from 0 to 1. */
    float weight() {
        if (this.playing == null) {
            return 0.0F;
        }
        return smooth(this.age / BLEND_IN_TICKS)
                * smooth((this.playing.length() - this.age) / BLEND_OUT_TICKS);
    }

    @Override
    void processAt(double tick, AbstractClientPlayer player,
            CoreGeoModel<AlienPlayerAnimatable> model, AnimationState<AlienPlayerAnimatable> state,
            Map<String, CoreGeoBone> bones, Map<String, BoneSnapshot> snapshots,
            boolean crashWhenCantFindBone) {
        choose(player, tick);
        this.age = this.playing == null ? 0 : tick - this.playing.startedAt();
        super.processAt(tick, player, model, state, bones, snapshots, crashWhenCantFindBone);
        if (this.playing == null) {
            this.shown.clear();
            this.from.clear();
            return;
        }
        getBoneAnimationQueues().forEach(this::lay);
    }

    private void choose(AbstractClientPlayer player, double tick) {
        ResourceLocation alien = this.animatable.alienId();
        boolean swung =
                player.swinging && (!this.wasSwinging || player.swingTime < this.lastSwingTime);
        this.wasSwinging = player.swinging;
        this.lastSwingTime = player.swingTime;
        if (alien == null || this.animatable.isTransforming()) {
            this.playing = null;
            return;
        }
        // the clock runs backwards after joining a younger world
        if (this.playing != null && (tick < this.playing.startedAt()
                || tick - this.playing.startedAt() >= this.playing.length())) {
            this.playing = null;
        }
        FourArmsActions.Use use = FourArmsActions.latest(player.getId());
        if (use != null && use.id() != this.lastUse) {
            this.lastUse = use.id();
            if (use.action() == OmnitrixPowerService.ACTION_STOP) {
                // however late it is seen: the clip it ends may still be playing here
                stop(tick);
            } else if (use.isFresh(player.level().getGameTime())) {
                start(alien, use.clip(), tick, use.id());
                return;
            }
        }
        // a punch breaks up Snare-oh's sway, which the same hit is about to end anyway
        if (swung && (this.playing == null || this.playing.clip().equals("slip_past")
                || this.playing.use() < 0 && tick - this.playing.startedAt() >= SHORTEST_PUNCH)) {
            this.otherHand = !this.otherHand && AlienFlight.hasAnimation(alien, "attack2");
            start(alien, this.otherHand ? "attack2" : "attack", tick, -1);
        }
    }

    /** Fades a lasting clip out from where it is. */
    private void stop(double tick) {
        if (this.playing != null && LASTING.contains(this.playing.clip())) {
            double length = Math.min(this.playing.length(),
                    tick - this.playing.startedAt() + BLEND_OUT_TICKS);
            this.playing = new Playing(this.playing.clip(), this.playing.startedAt(), length,
                    this.playing.use());
        }
    }

    private void start(ResourceLocation alien, String clip, double tick, long use) {
        double length = AlienFlight.length(alien, clip);
        if (length <= 0) {
            return;
        }
        this.playing = new Playing(clip, tick, length, use);
        this.from.clear();
        this.from.putAll(this.shown);
        forceAnimationReset();
    }

    @Override
    protected double adjustTick(double tick) {
        if (this.shouldResetTick) {
            super.adjustTick(tick);
            if (getAnimationState() != State.RUNNING) {
                return 0;
            }
        }
        double length = this.playing == null ? 0 : this.playing.length();
        return Mth.clamp(this.age, 0, Math.max(0, length - 0.01));
    }

    /** Takes a bone's pose from the clip and lays it over the one the movement gave the bone. */
    private void lay(String name, BoneAnimationQueue queue) {
        AnimationPoint[] points = {queue.rotationXQueue().poll(), queue.rotationYQueue().poll(),
                queue.rotationZQueue().poll(), queue.positionXQueue().poll(),
                queue.positionYQueue().poll(), queue.positionZQueue().poll()};
        boolean turns = points[0] != null;
        boolean shifts = points[3] != null;
        if (!turns && !shifts) {
            return;
        }
        CoreGeoBone bone = queue.bone();
        BoneSnapshot rest = bone.getInitialSnapshot();
        boolean turned = bone.hasRotationChanged();
        boolean shifted = bone.hasPositionChanged();
        float[] under =
                {turned ? bone.getRotX() : rest.getRotX(), turned ? bone.getRotY() : rest.getRotY(),
                        turned ? bone.getRotZ() : rest.getRotZ(), shifted ? bone.getPosX() : 0.0F,
                        shifted ? bone.getPosY() : 0.0F, shifted ? bone.getPosZ() : 0.0F};
        float[] clip = {read(points[0], rest.getRotX()), read(points[1], rest.getRotY()),
                read(points[2], rest.getRotZ()), read(points[3], 0), read(points[4], 0),
                read(points[5], 0)};

        float out = smooth((this.playing.length() - this.age) / BLEND_OUT_TICKS);
        boolean walksOnIt =
                isLeg(name) || ON_ALL_FOURS.contains(this.playing.clip()) && name.endsWith("arm");
        if (walksOnIt && !WHOLE_BODY.contains(this.playing.clip())) {
            out *= this.movement.stillness();
        }
        float in = smooth(this.age / BLEND_IN_TICKS);
        float[] start = this.from.getOrDefault(name, under);
        float[] pose = new float[6];
        for (int i = 0; i < 6; i++) {
            float target = under[i];
            if (!Float.isNaN(clip[i])) {
                // the short way round, so a spin of several turns doesn't unwind as it fades out
                float offset = clip[i] - under[i];
                if (i < 3) {
                    offset = (float) Math.IEEEremainder(offset, 2 * Math.PI);
                }
                target += out * offset;
            }
            pose[i] = Mth.lerp(in, start[i], target);
        }
        this.shown.put(name, pose);
        if (turns) {
            bone.setRotX(pose[0]);
            bone.setRotY(pose[1]);
            bone.setRotZ(pose[2]);
            bone.markRotationAsChanged();
        }
        if (shifts) {
            bone.setPosX(pose[3]);
            bone.setPosY(pose[4]);
            bone.setPosZ(pose[5]);
            bone.markPositionAsChanged();
        }
    }

    private static boolean isLeg(String bone) {
        return bone.equals("pelvis") || LEG_BONES.stream().anyMatch(bone::endsWith);
    }

    private static float read(AnimationPoint point, float rest) {
        return point == null ? Float.NaN : (float) EasingType.lerpWithOverride(point, null) + rest;
    }

    private static float smooth(double t) {
        float x = (float) Mth.clamp(t, 0.0, 1.0);
        return x * x * (3.0F - 2.0F * x);
    }
}
