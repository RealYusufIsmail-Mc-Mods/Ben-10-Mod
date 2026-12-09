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
package io.github.realyusufismail.bentenmod.entity;

import java.util.Locale;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * One of Animo's mutants: a big purple bat with a tech implant. It flies like the Lepidopterran
 * (flying move control and navigation, no gravity) and has two attacks, both state machines with a
 * wind-up the client animates and a strike on the last wind-up tick. The swoop hovers, then dives;
 * the screech is a sonic attack that slows every player close by.
 */
public class MutantBatEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.mutant_bat.idle");
    private static final RawAnimation FLY =
            RawAnimation.begin().thenLoop("animation.mutant_bat.fly");
    private static final RawAnimation SWOOP =
            RawAnimation.begin().thenPlay("animation.mutant_bat.swoop");
    private static final RawAnimation SCREECH =
            RawAnimation.begin().thenPlay("animation.mutant_bat.screech");
    private static final RawAnimation HURT =
            RawAnimation.begin().thenPlay("animation.mutant_bat.hurt");

    /** Blocks per tick the fly clip was authored for (an estimate: the wingbeat follows it). */
    private static final double FLY_CLIP_SPEED = 0.25;
    /** The dive's strike may land a little beyond the distance that started it. */
    private static final double STRIKE_REACH_FACTOR = 1.44;
    /** Ticks after the strike during which the dive can still connect. */
    private static final int DIVE_WINDOW_TICKS = 8;
    private static final double DIVE_SPEED = 0.7;
    public static final double SWOOP_MAX_RANGE = 7.0;
    public static final double SCREECH_RANGE = 6.0;
    public static final int SLOWNESS_TICKS = 60;
    public static final int SWOOP_COOLDOWN_TICKS = 40;
    public static final int SCREECH_COOLDOWN_TICKS = 140;

    /**
     * An attack is a short state machine: wind-up (the client plays the anticipation clip, nothing
     * is hurt yet), the strike on the last wind-up tick, then recovery. Lengths match the clips
     * from tools/alien-gen/export_creatures.py.
     */
    public enum AttackKind {
        NONE(0, 0),
        SWOOP(10, 12),
        SCREECH(14, 14);

        public final int windUpTicks;
        public final int recoveryTicks;

        AttackKind(int windUpTicks, int recoveryTicks) {
            this.windUpTicks = windUpTicks;
            this.recoveryTicks = recoveryTicks;
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private AttackKind attackKind = AttackKind.NONE;
    private int attackTicks;
    private int swoopCooldown = 30;
    private int screechCooldown = 60;
    /** True from the strike of a swoop until it connects or its window closes. */
    private boolean diving;

    public MutantBatEntity(EntityType<? extends MutantBatEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 24.0)
            .add(Attributes.MOVEMENT_SPEED, 0.4)
            .add(Attributes.FLYING_SPEED, 0.8)
            .add(Attributes.ATTACK_DAMAGE, 5.0)
            .add(Attributes.MAX_HEALTH, 16.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FlyingPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {
                // the attack starts here; its effect lands after the wind-up (tickAttack)
                chooseAttack(target, Math.sqrt(distToTargetSqr));
            }
        });
        this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        super.registerGoals();
    }

    /** The screech whenever a player is close and it is ready, else the swoop. */
    private void chooseAttack(LivingEntity target, double distance) {
        if (isAttacking()) {
            return;
        }
        if (this.screechCooldown <= 0 && target instanceof Player && distance <= SCREECH_RANGE) {
            startScreech();
        } else if (this.swoopCooldown <= 0 && distance <= SWOOP_MAX_RANGE
                && hasLineOfSight(target)) {
            startSwoop(target);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (this.swoopCooldown > 0) {
            this.swoopCooldown--;
        }
        if (this.screechCooldown > 0) {
            this.screechCooldown--;
        }
        tickAttack();
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || isAttacking() || distanceToSqr(target) > 400.0) {
            return;
        }
        double distance = distanceToSqr(target);
        if (distance > 9.0 && distance < 225.0) {
            Vec3 direction = target.position().subtract(position()).normalize();
            setDeltaMovement(getDeltaMovement().scale(0.75).add(direction.scale(0.13)));
            this.hasImpulse = true;
        }
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5, this::movementAnimation)
            .setAnimationSpeedHandler(MutantBatEntity::locomotionSpeed));
        controllers.add(new AnimationController<>(this, "reaction", 1, state -> PlayState.STOP)
            .triggerableAnim("hurt", HURT));
        controllers.add(new AnimationController<>(this, "attack", 2, state -> PlayState.STOP)
            .triggerableAnim("swoop", SWOOP)
            .triggerableAnim("screech", SCREECH));
    }

    private static double speed(MutantBatEntity bat) {
        return bat.position().distanceTo(new Vec3(bat.xo, bat.yo, bat.zo));
    }

    private static double locomotionSpeed(MutantBatEntity bat) {
        double speed = speed(bat);
        if (speed < 0.01) {
            return 1.0;
        }
        return Math.max(0.8, Math.min(1.6, speed / FLY_CLIP_SPEED));
    }

    private PlayState movementAnimation(AnimationState<MutantBatEntity> state) {
        return state.setAndContinue(speed(this) < 0.05 ? IDLE : FLY);
    }

    // ------------------------------------------------------------------ attacks

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
    }

    /** Starts a swoop at the target if the bat is free: it hovers, then dives. */
    public boolean startSwoop(LivingEntity target) {
        if (isAttacking() || target == null || !target.isAlive() || this.level().isClientSide) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.SWOOP);
    }

    /** Starts a screech if the bat is free: the sound hits after the wind-up, not on this tick. */
    public boolean startScreech() {
        return startAttack(AttackKind.SCREECH);
    }

    /**
     * Begins an attack: the clip starts now on every client, the effect lands after the wind-up.
     */
    private boolean startAttack(AttackKind kind) {
        if (isAttacking() || kind == AttackKind.NONE || this.level().isClientSide) {
            return false;
        }
        this.attackKind = kind;
        this.attackTicks = 0;
        this.diving = false;
        getNavigation().stop();
        triggerAnim("attack", kind.name().toLowerCase(Locale.ROOT));
        return true;
    }

    private void tickAttack() {
        if (this.attackKind == AttackKind.NONE) {
            return;
        }
        LivingEntity target = getTarget();
        this.attackTicks++;
        if (target != null) {
            getLookControl().setLookAt(target, 40.0F, 40.0F);
        }
        if (this.attackTicks < this.attackKind.windUpTicks) {
            // the wind-up hovers in place
            setDeltaMovement(getDeltaMovement().scale(0.3));
            getNavigation().stop();
        }
        if (this.attackTicks == this.attackKind.windUpTicks) {
            resolveAttack(target);
        }
        if (this.diving && this.attackTicks > this.attackKind.windUpTicks) {
            tickDive(target);
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            if (this.attackKind == AttackKind.SWOOP) {
                this.swoopCooldown = SWOOP_COOLDOWN_TICKS;
            }
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
            this.diving = false;
        }
    }

    /** The wind-up is over: dive, or let the screech out. */
    private void resolveAttack(LivingEntity target) {
        switch (this.attackKind) {
            case SWOOP -> {
                if (target != null && target.isAlive()) {
                    Vec3 dive = target.getBoundingBox()
                        .getCenter()
                        .subtract(getBoundingBox().getCenter())
                        .normalize();
                    setDeltaMovement(dive.scale(DIVE_SPEED));
                    this.hasImpulse = true;
                    this.diving = true;
                    tickDive(target);
                }
            }
            case SCREECH -> screech();
            default -> {
            }
        }
    }

    /** The dive hurts the target once if it comes within reach before the window closes. */
    private void tickDive(LivingEntity target) {
        if (target == null || !target.isAlive()
                || this.attackTicks > this.attackKind.windUpTicks + DIVE_WINDOW_TICKS) {
            this.diving = false;
            return;
        }
        double reach = getBbWidth() * 2.0F * getBbWidth() * 2.0F + target.getBbWidth();
        if (distanceToSqr(target) <= reach * STRIKE_REACH_FACTOR) {
            this.diving = false;
            doHurtTarget(target);
        }
    }

    /** A sonic blast: every player within range is slowed, with a ring of particles. */
    private void screech() {
        this.screechCooldown = SCREECH_COOLDOWN_TICKS;
        playSound(SoundEvents.WARDEN_SONIC_BOOM, 0.8F, 1.7F);
        double range = SCREECH_RANGE;
        for (Player player : this.level()
            .getEntitiesOfClass(Player.class, getBoundingBox().inflate(range),
                    p -> p.isAlive() && !p.isSpectator() && distanceToSqr(p) <= range * range)) {
            player
                .addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOWNESS_TICKS, 0));
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            Vec3 mouth = getEyePosition().add(getViewVector(1.0F).scale(0.8));
            serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, mouth.x, mouth.y, mouth.z, 1, 0.0,
                    0.0, 0.0, 0.0);
            for (int ring = 1; ring <= 3; ring++) {
                double radius = ring * 2.0;
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI * 2.0 / 12.0;
                    serverLevel.sendParticles(ParticleTypes.CLOUD,
                            getX() + Math.cos(angle) * radius, getEyeY(),
                            getZ() + Math.sin(angle) * radius, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && !isAttacking()) {
            triggerAnim("reaction", "hurt");
        }
        return hurt;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("swoop_cooldown", this.swoopCooldown);
        tag.putInt("screech_cooldown", this.screechCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.swoopCooldown = tag.getInt("swoop_cooldown");
        this.screechCooldown = tag.getInt("screech_cooldown");
        setNoGravity(true);
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
