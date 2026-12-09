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
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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
 * One of Animo's mutants: a big warty frog with a tech headset. It moves in hops and has two
 * attacks, both state machines with a wind-up the client animates and a strike on the last wind-up
 * tick. The leap crouches, then pounces and hurts only if it lands next to the target. The tongue
 * winds up, then pulls the target in and hurts it.
 */
public class MutantFrogEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.mutant_frog.idle");
    private static final RawAnimation HOP =
            RawAnimation.begin().thenLoop("animation.mutant_frog.hop");
    private static final RawAnimation LEAP =
            RawAnimation.begin().thenPlay("animation.mutant_frog.leap");
    private static final RawAnimation TONGUE =
            RawAnimation.begin().thenPlay("animation.mutant_frog.tongue");
    private static final RawAnimation HURT =
            RawAnimation.begin().thenPlay("animation.mutant_frog.hurt");

    /** Blocks per tick over a whole hop cycle (about 1.7 blocks every 12 ticks). */
    private static final double HOP_CLIP_SPEED = 0.14;
    /** Ticks between the start of one hop and the next, the length of the hop clip. */
    private static final int HOP_TICKS = 12;
    /** Upward speed of one hop, and the horizontal speed it launches with. */
    private static final double HOP_LIFT = 0.3;
    private static final double HOP_SPEED = 0.22;
    /** A leap is aimed at targets this far away (blocks). */
    public static final double LEAP_MIN = 3.0;
    public static final double LEAP_MAX = 8.0;
    /** The tongue reaches this far, and needs a target at least this close to be worth using. */
    public static final double TONGUE_MAX = 5.0;
    public static final float TONGUE_DAMAGE = 4.0F;
    public static final int LEAP_COOLDOWN_TICKS = 60;
    public static final int TONGUE_COOLDOWN_TICKS = 50;
    /** The leap lifts off with this vertical speed. */
    private static final double LEAP_LIFT = 0.5;
    /** The frog aims to land this many blocks short of the target, so it ends up next to it. */
    private static final double LEAP_SHORT_OF_TARGET = 1.0;
    /** Slack on the landing: how far from the target (centre to centre, blocks) still counts. */
    private static final double LEAP_HIT_SLACK = 1.6;

    /**
     * An attack is a short state machine: wind-up (the client plays the anticipation clip, nothing
     * is hurt yet), the strike on the last wind-up tick, then recovery. The leap's recovery covers
     * its flight and landing. Lengths match the clips from tools/alien-gen/export_creatures.py.
     */
    public enum AttackKind {
        NONE(0, 0),
        LEAP(12, 22),
        TONGUE(10, 12);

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
    private int leapCooldown = 40;
    private int tongueCooldown = 20;
    private int hopCooldown;
    /** True from the pounce until the frog touches down. */
    private boolean leaping;
    private int leapTicks;

    public MutantFrogEntity(EntityType<? extends MutantFrogEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 24.0)
            .add(Attributes.MOVEMENT_SPEED, 0.24)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.MAX_HEALTH, 24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {
                // the attack starts here; its effect lands after the wind-up (tickAttack)
                chooseAttack(target, Math.sqrt(distToTargetSqr));
            }
        });
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        super.registerGoals();
    }

    /** The leap at 3 to 8 blocks, the tongue up to 5: at 3 to 5 the frog may use either. */
    private void chooseAttack(LivingEntity target, double distance) {
        if (isAttacking() || !onGround() || !hasLineOfSight(target)) {
            return;
        }
        boolean canLeap = this.leapCooldown <= 0 && distance >= LEAP_MIN && distance <= LEAP_MAX;
        boolean canTongue = this.tongueCooldown <= 0 && distance <= TONGUE_MAX;
        if (canLeap && (!canTongue || this.random.nextBoolean())) {
            startLeap(target);
        } else if (canTongue) {
            startTongue(target);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (this.leapCooldown > 0) {
            this.leapCooldown--;
        }
        if (this.tongueCooldown > 0) {
            this.tongueCooldown--;
        }
        tickAttack();
        tickHop();
    }

    /** Walking is a series of hops: a short push-off every hop-clip length while it travels. */
    private void tickHop() {
        if (this.hopCooldown > 0) {
            this.hopCooldown--;
            return;
        }
        Vec3 motion = getDeltaMovement();
        double horizontal = Math.hypot(motion.x, motion.z);
        if (onGround() && !isAttacking() && !isInWater() && horizontal > 0.03) {
            double scale = HOP_SPEED / horizontal;
            setDeltaMovement(motion.x * scale, HOP_LIFT, motion.z * scale);
            this.hasImpulse = true;
            this.hopCooldown = HOP_TICKS;
        }
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5, this::movementAnimation)
            .setAnimationSpeedHandler(MutantFrogEntity::locomotionSpeed));
        controllers.add(new AnimationController<>(this, "reaction", 1, state -> PlayState.STOP)
            .triggerableAnim("hurt", HURT));
        controllers.add(new AnimationController<>(this, "attack", 2, state -> PlayState.STOP)
            .triggerableAnim("leap", LEAP)
            .triggerableAnim("tongue", TONGUE));
    }

    private static double horizontalSpeed(MutantFrogEntity frog) {
        return Math.hypot(frog.getX() - frog.xo, frog.getZ() - frog.zo);
    }

    private static double locomotionSpeed(MutantFrogEntity frog) {
        double speed = horizontalSpeed(frog);
        if (speed < 0.01) {
            return 1.0;
        }
        return Math.max(0.7, Math.min(1.5, speed / HOP_CLIP_SPEED));
    }

    private PlayState movementAnimation(AnimationState<MutantFrogEntity> state) {
        return state.setAndContinue(horizontalSpeed(this) < 0.02 ? IDLE : HOP);
    }

    // ------------------------------------------------------------------ attacks

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
    }

    /** Starts a leap at the target if the frog is free: the pounce comes after the wind-up. */
    public boolean startLeap(LivingEntity target) {
        if (isAttacking() || target == null || !target.isAlive() || this.level().isClientSide) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.LEAP);
    }

    /** Starts the tongue at the target if the frog is free: the pull comes after the wind-up. */
    public boolean startTongue(LivingEntity target) {
        if (isAttacking() || target == null || !target.isAlive() || this.level().isClientSide) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.TONGUE);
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
        getNavigation().stop();
        triggerAnim("attack", kind.name().toLowerCase(Locale.ROOT));
        return true;
    }

    private void tickAttack() {
        if (this.leaping) {
            tickLeapFlight();
        }
        if (this.attackKind == AttackKind.NONE) {
            return;
        }
        LivingEntity target = getTarget();
        this.attackTicks++;
        if (!this.leaping) {
            getNavigation().stop();
        }
        if (target != null) {
            getLookControl().setLookAt(target, 40.0F, 40.0F);
        }
        if (this.attackTicks == this.attackKind.windUpTicks) {
            resolveAttack(target);
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
            this.leaping = false;
        }
    }

    /**
     * The wind-up is over: pounce, or lash out with the tongue, but only at what is still there.
     */
    private void resolveAttack(LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return;
        }
        switch (this.attackKind) {
            case LEAP -> launchLeap(target);
            case TONGUE -> lashTongue(target);
            default -> {
            }
        }
    }

    /** Jumps toward the target, aiming to land a block short of it. */
    private void launchLeap(LivingEntity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double distance = Math.hypot(dx, dz);
        if (distance < 1.0E-4) {
            return;
        }
        double aim = Math.max(1.0, Math.min(LEAP_MAX, distance) - LEAP_SHORT_OF_TARGET);
        double speed = aim / flightDistanceFactor();
        setDeltaMovement(dx / distance * speed, LEAP_LIFT, dz / distance * speed);
        this.hasImpulse = true;
        this.leaping = true;
        this.leapTicks = 0;
        this.leapCooldown = LEAP_COOLDOWN_TICKS;
        this.hopCooldown = HOP_TICKS;
        playSound(SoundEvents.FROG_LONG_JUMP, 1.0F, 0.8F);
    }

    /**
     * Blocks travelled in one flight per block of launch speed: the first tick moves at full speed
     * and meets ground friction, the rest meet the air's.
     */
    private static double flightDistanceFactor() {
        double y = 0.0;
        double vy = LEAP_LIFT;
        int ticks = 0;
        do {
            y += vy;
            vy = (vy - 0.08) * 0.98;
            ticks++;
        } while (y > 0.0 && ticks < 80);
        double factor = 1.0;
        double friction = 0.546;
        for (int i = 1; i < ticks; i++) {
            factor += friction;
            friction *= 0.91;
        }
        return factor;
    }

    /** In the air after the pounce: when it touches down it hurts what it landed next to. */
    private void tickLeapFlight() {
        this.leapTicks++;
        if (this.leapTicks > 2 && onGround()) {
            this.leaping = false;
            LivingEntity target = getTarget();
            if (target != null && target.isAlive() && landedNextTo(target)) {
                doHurtTarget(target);
            }
        } else if (this.leapTicks > 40) {
            this.leaping = false;
        }
    }

    private boolean landedNextTo(LivingEntity target) {
        double reach = (getBbWidth() + target.getBbWidth()) / 2.0 + LEAP_HIT_SLACK;
        return Math.hypot(target.getX() - getX(), target.getZ() - getZ()) <= reach
                && Math.abs(target.getY() - getY()) <= 2.0;
    }

    /** The tongue shoots out: it hurts and drags the target toward the frog. */
    private void lashTongue(LivingEntity target) {
        this.tongueCooldown = TONGUE_COOLDOWN_TICKS;
        playSound(SoundEvents.FROG_TONGUE, 1.0F, 1.0F);
        double reach = TONGUE_MAX + 0.5;
        if (distanceToSqr(target) > reach * reach) {
            return;
        }
        target.hurt(damageSources().mobAttack(this), TONGUE_DAMAGE);
        Vec3 pull = position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
        if (pull.lengthSqr() > 1.0E-6) {
            pull = pull.normalize().scale(0.9).add(0.0, 0.25, 0.0);
            target.setDeltaMovement(target.getDeltaMovement().add(pull));
            target.hasImpulse = true;
            target.hurtMarked = true;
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
        tag.putInt("leap_cooldown", this.leapCooldown);
        tag.putInt("tongue_cooldown", this.tongueCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.leapCooldown = tag.getInt("leap_cooldown");
        this.tongueCooldown = tag.getInt("tongue_cooldown");
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.FROG_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FROG_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FROG_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.FROG_STEP, 0.15F, 0.8F);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
