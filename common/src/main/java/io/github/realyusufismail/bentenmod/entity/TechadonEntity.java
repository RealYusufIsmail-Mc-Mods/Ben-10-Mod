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

import io.github.realyusufismail.bentenmod.BenTenMod;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Techadon: a heavy combat robot mini-boss. Slow and tanky, with two attacks that are both short
 * state machines (wind-up, strike, recovery): an arm cannon that fires an energy bolt at a target
 * in sight, and a ground stomp that hurts and shoves everything near its feet.
 */
public class TechadonEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.techadon.idle");
    private static final RawAnimation WALK =
            RawAnimation.begin().thenLoop("animation.techadon.walk");
    private static final RawAnimation CANNON =
            RawAnimation.begin().thenPlay("animation.techadon.cannon");
    private static final RawAnimation STOMP =
            RawAnimation.begin().thenPlay("animation.techadon.stomp");
    private static final RawAnimation HURT =
            RawAnimation.begin().thenPlay("animation.techadon.hurt");

    /** Blocks per tick the walk clip was authored for (speed 0.2 * the 0.6 ground factor). */
    private static final double WALK_CLIP_SPEED = 0.12;

    /** Energy bolt damage (the bolt's base damage times its speed, rounded up). */
    public static final double CANNON_DAMAGE = 8.0;
    public static final float CANNON_SPEED = 1.0F;
    /** The cannon fires at targets between these distances (squared below). */
    public static final double CANNON_MIN_RANGE = 5.0;
    public static final double CANNON_MAX_RANGE = 24.0;
    /** The stomp starts when a target is this close, and reaches this far (blocks). */
    public static final double STOMP_START_RANGE = 4.0;
    public static final double STOMP_RADIUS = 3.5;
    public static final float STOMP_DAMAGE = 10.0F;
    public static final double STOMP_KNOCKBACK = 1.4;
    public static final int CANNON_COOLDOWN_TICKS = 70;
    public static final int STOMP_COOLDOWN_TICKS = 50;

    /**
     * An attack is a short state machine: wind-up (the client plays the anticipation clip, nothing
     * is hurt yet), the strike on the last wind-up tick, then recovery. Lengths match the clips
     * from tools/alien-gen/export_creatures.py (cannon 0.8 s + 0.6 s, stomp 0.7 s + 0.6 s).
     */
    public enum AttackKind {
        NONE(0, 0),
        CANNON(16, 12),
        STOMP(14, 12);

        public final int windUpTicks;
        public final int recoveryTicks;

        AttackKind(int windUpTicks, int recoveryTicks) {
            this.windUpTicks = windUpTicks;
            this.recoveryTicks = recoveryTicks;
        }
    }

    private static final DustParticleOptions CHARGE =
            new DustParticleOptions(new Vector3f(1.0F, 0.25F, 0.1F), 1.1F);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent =
            new ServerBossEvent(Component.translatable("entity." + BenTenMod.MOD_ID + ".techadon"),
                    BossBarColor.WHITE, BossBarOverlay.NOTCHED_6);
    private AttackKind attackKind = AttackKind.NONE;
    private int attackTicks;
    private int cannonCooldown = 40;
    private int stompCooldown;
    private int hurtAnimCooldown;

    public TechadonEntity(EntityType<? extends TechadonEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 32)
            .add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.ATTACK_DAMAGE, 10)
            .add(Attributes.ARMOR, 10)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
            .add(Attributes.MAX_HEALTH, 120);
    }

    @Override
    protected void registerGoals() {
        // the goal only walks the robot to its target: the attacks are started from tick()
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {}
        });
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        super.registerGoals();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        this.bossEvent
            .setProgress(this.getMaxHealth() <= 0 ? 0 : this.getHealth() / this.getMaxHealth());
        if (this.hurtAnimCooldown > 0) {
            this.hurtAnimCooldown--;
        }
        tickAttack();
        if (isAttacking()) {
            return;
        }
        if (this.cannonCooldown > 0) {
            this.cannonCooldown--;
        }
        if (this.stompCooldown > 0) {
            this.stompCooldown--;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        double distSqr = distanceToSqr(target);
        if (distSqr <= STOMP_START_RANGE * STOMP_START_RANGE && this.stompCooldown == 0) {
            startStomp(target);
        } else if (distSqr >= CANNON_MIN_RANGE * CANNON_MIN_RANGE
                && distSqr <= CANNON_MAX_RANGE * CANNON_MAX_RANGE && this.cannonCooldown == 0
                && hasLineOfSight(target)) {
            startCannon(target);
        }
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5, this::movementAnimation)
            .setAnimationSpeedHandler(TechadonEntity::locomotionSpeed));
        controllers.add(new AnimationController<>(this, "reaction", 1, state -> PlayState.STOP)
            .triggerableAnim("hurt", HURT));
        controllers.add(new AnimationController<>(this, "attack", 2, state -> PlayState.STOP)
            .triggerableAnim("cannon", CANNON)
            .triggerableAnim("stomp", STOMP));
    }

    private static double horizontalSpeed(TechadonEntity robot) {
        return Math.hypot(robot.getX() - robot.xo, robot.getZ() - robot.zo);
    }

    private static double locomotionSpeed(TechadonEntity robot) {
        double speed = horizontalSpeed(robot);
        if (speed < 0.01) {
            return 1.0;
        }
        return Math.max(0.5, Math.min(2.0, speed / WALK_CLIP_SPEED));
    }

    private PlayState movementAnimation(AnimationState<TechadonEntity> state) {
        return state.setAndContinue(horizontalSpeed(this) < 0.01 ? IDLE : WALK);
    }

    // ------------------------------------------------------------------ attacks

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
    }

    /** Starts a cannon shot at the target: the bolt leaves after the wind-up, not on this tick. */
    public boolean startCannon(LivingEntity target) {
        if (isAttacking() || target == null || !target.isAlive() || this.level().isClientSide) {
            return false;
        }
        setTarget(target);
        if (!startAttack(AttackKind.CANNON)) {
            return false;
        }
        this.level()
            .playSound(null, getX(), getY(), getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE,
                    getSoundSource(), 1.2F, 1.4F);
        return true;
    }

    /** Starts a stomp: the shockwave lands after the wind-up. */
    public boolean startStomp(LivingEntity target) {
        if (isAttacking() || target == null || !target.isAlive() || this.level().isClientSide) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.STOMP);
    }

    /**
     * Begins an attack: the clip starts now on every client, the strike lands after the wind-up.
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
        if (this.attackKind == AttackKind.NONE) {
            return;
        }
        LivingEntity target = getTarget();
        this.attackTicks++;
        getNavigation().stop();
        if (this.attackKind == AttackKind.CANNON) {
            if (target != null) {
                getLookControl().setLookAt(target, 40.0F, 40.0F);
            }
            if (this.attackTicks < this.attackKind.windUpTicks && this.attackTicks % 2 == 0
                    && this.level() instanceof ServerLevel serverLevel) {
                Vec3 muzzle = muzzlePosition();
                serverLevel.sendParticles(CHARGE, muzzle.x, muzzle.y, muzzle.z,
                        1 + this.attackTicks / 4, 0.25, 0.25, 0.25, 0.02);
            }
        }
        if (this.attackTicks == this.attackKind.windUpTicks) {
            resolveAttack(target);
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            if (this.attackKind == AttackKind.CANNON) {
                this.cannonCooldown = CANNON_COOLDOWN_TICKS;
            } else {
                this.stompCooldown = STOMP_COOLDOWN_TICKS;
            }
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
        }
    }

    /** The wind-up is over: fire or slam, but the bolt only at a target that is still in sight. */
    private void resolveAttack(LivingEntity target) {
        switch (this.attackKind) {
            case CANNON -> {
                if (target != null && target.isAlive()
                        && distanceToSqr(target) <= CANNON_MAX_RANGE * CANNON_MAX_RANGE
                        && hasLineOfSight(target)) {
                    shootCannon(target);
                }
            }
            case STOMP -> stompGround();
            default -> {
            }
        }
    }

    /** The cannon's muzzle: ahead of and to the right of the torso, at shoulder height. */
    private Vec3 muzzlePosition() {
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.yBodyRot);
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
        return position().add(0.0, 2.45, 0.0).add(forward.scale(1.5)).add(right.scale(0.95));
    }

    private void shootCannon(LivingEntity target) {
        Vec3 origin = muzzlePosition();
        CrabBoltEntity bolt = new CrabBoltEntity(origin.x, origin.y, origin.z, this.level(), this);
        bolt.setBaseDamage(CANNON_DAMAGE);
        bolt.shoot(target.getX() - origin.x, target.getEyeY() - origin.y, target.getZ() - origin.z,
                CANNON_SPEED, 0.5F);
        this.level().addFreshEntity(bolt);
        this.level()
            .playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE,
                    1.2F, 0.5F);
    }

    /** The foot lands: hurt and shove the target and any player within the shockwave. */
    private void stompGround() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        double radiusSqr = STOMP_RADIUS * STOMP_RADIUS;
        for (LivingEntity victim : serverLevel.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(STOMP_RADIUS, 1.5, STOMP_RADIUS))) {
            if (victim == this || !victim.isAlive()
                    || !(victim == getTarget() || victim instanceof Player)) {
                continue;
            }
            double dx = victim.getX() - getX();
            double dz = victim.getZ() - getZ();
            if (dx * dx + dz * dz > radiusSqr
                    || !victim.onGround() && victim.getY() - getY() > 1.5) {
                continue;
            }
            if (victim.hurt(damageSources().mobAttack(this), STOMP_DAMAGE)) {
                victim.knockback(STOMP_KNOCKBACK, -dx, -dz);
            }
        }
        BlockPos ground = blockPosition().below();
        BlockState state = this.level().getBlockState(ground);
        if (state.isAir()) {
            state = Blocks.STONE.defaultBlockState();
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.yBodyRot);
        double px = getX() + forward.x * 0.9;
        double pz = getZ() + forward.z * 0.9;
        serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), px,
                getY() + 0.1, pz, 60, 1.4, 0.1, 1.4, 0.25);
        serverLevel.sendParticles(ParticleTypes.POOF, px, getY() + 0.2, pz, 14, 1.3, 0.05, 1.3,
                0.04);
        this.level()
            .playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE,
                    SoundSource.HOSTILE, 0.8F, 0.6F);
    }

    // ------------------------------------------------------------------ boss bar and reactions

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && !isAttacking() && this.hurtAnimCooldown == 0) {
            this.hurtAnimCooldown = 10;
            triggerAnim("reaction", "hurt");
        }
        return hurt;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void die(DamageSource source) {
        this.bossEvent.removeAllPlayers();
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.7F);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
