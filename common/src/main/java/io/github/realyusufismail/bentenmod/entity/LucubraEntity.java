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

import io.github.realyusufismail.bentenmod.entity.animation.ActionController;
import io.github.realyusufismail.bentenmod.entity.animation.DeathCollapse;
import io.github.realyusufismail.bentenmod.entity.animation.LocomotionController;
import io.github.realyusufismail.bentenmod.entity.animation.LocomotionController.Gait;
import io.github.realyusufismail.bentenmod.rift.RiftMob;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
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
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * One of Diagon's jelly soldiers. It climbs like a spider and leaps at a player's head, where it
 * clings until it is hit or its grip runs out.
 *
 * <p>
 * The latch is not vanilla riding: the Lucubra just keeps itself on its host's head, so nothing
 * about it is stored on the player and a player can never be left carrying one.
 */
public class LucubraEntity extends Monster implements GeoEntity, RiftMob {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.lucubra.idle");
    private static final RawAnimation WALK =
            RawAnimation.begin().thenLoop("animation.lucubra.walk");
    private static final RawAnimation LEAP =
            RawAnimation.begin().thenPlay("animation.lucubra.leap");
    private static final RawAnimation LATCHED =
            RawAnimation.begin().thenLoop("animation.lucubra.latched");
    private static final RawAnimation DEATH =
            RawAnimation.begin().thenPlayAndHold("animation.lucubra.death");
    private static final int DEATH_TICKS = 24;

    /** Blocks per tick the walk clip was authored for. */
    private static final double WALK_CLIP_SPEED = 0.19;
    public static final int LEAP_WIND_UP_TICKS = 12;
    private static final int LEAP_RECOVERY_TICKS = 16;
    /** Ticks after the wind-up during which the leap can still connect. */
    private static final int LEAP_WINDOW_TICKS = 10;
    private static final double LEAP_START_RANGE = 4.5;
    private static final double STRIKE_REACH_FACTOR = 1.1;
    public static final int LATCH_TICKS = 60;
    public static final int LATCH_COOLDOWN_TICKS = 100;
    /** When one lets go the others this near wait too, or they would take turns on one head. */
    private static final double SWARM_RANGE = 32.0;
    private static final int LEAP_COOLDOWN_TICKS = 30;
    private static final int LATCH_DAMAGE_INTERVAL = 20;
    /** Short, and renewed while it clings, so they wear off by themselves whatever happens. */
    private static final int EFFECT_TICKS = 40;
    private static final float MAX_HOST_HEIGHT = 3.0F;
    /** How far below the top of the host's head the Lucubra hangs. */
    private static final double HEAD_OVERLAP = 0.25;
    private static final int NO_HOST = -1;

    private static final EntityDataAccessor<Integer> DATA_HOST =
            SynchedEntityData.defineId(LucubraEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CLIMBING =
            SynchedEntityData.defineId(LucubraEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int fightId;
    /** 0 when not leaping, else ticks since the leap began. */
    private int leapTicks;
    private boolean leapSpent;
    private int leapCooldown;
    private int latchTicks;
    private int latchCooldown;
    @Nullable
    private Player host;

    public LucubraEntity(EntityType<? extends LucubraEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 24.0)
            .add(Attributes.MOVEMENT_SPEED, 0.32)
            .add(Attributes.ATTACK_DAMAGE, 4.0)
            .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_HOST, NO_HOST);
        this.entityData.define(DATA_CLIMBING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {
                if (leapCooldown <= 0 && onGround()
                        && distToTargetSqr <= LEAP_START_RANGE * LEAP_START_RANGE
                        && hasLineOfSight(target)) {
                    startLeap(target);
                }
            }
        });
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof RiftMob) && super.canAttack(target);
    }

    @Override
    public void tick() {
        if (RiftMob.removeIfStale(this)) {
            return;
        }
        super.tick();
        if (this.level().isClientSide) {
            Entity seen = this.level().getEntity(this.entityData.get(DATA_HOST));
            if (seen != null) {
                sitOn(seen);
            }
            return;
        }
        this.entityData.set(DATA_CLIMBING, this.horizontalCollision && !isLatched());
        if (isDeadOrDying()) {
            return;
        }
        if (this.leapCooldown > 0) {
            this.leapCooldown--;
        }
        if (isLatched()) {
            tickLatch();
        } else {
            if (this.latchCooldown > 0) {
                this.latchCooldown--;
            }
            tickLeap();
        }
    }

    // ------------------------------------------------------------------ the leap

    public boolean isLeaping() {
        return this.leapTicks > 0;
    }

    /** Starts the wind-up of a leap at the target if the Lucubra is free. */
    public boolean startLeap(LivingEntity target) {
        if (this.level().isClientSide || isLeaping() || isLatched() || target == null
                || !target.isAlive() || !canAttack(target)) {
            return false;
        }
        setTarget(target);
        this.leapTicks = 1;
        this.leapSpent = false;
        getNavigation().stop();
        triggerAnim("attack", "leap");
        return true;
    }

    private void tickLeap() {
        if (!isLeaping()) {
            return;
        }
        LivingEntity target = getTarget();
        int since = this.leapTicks++ - LEAP_WIND_UP_TICKS;
        getNavigation().stop();
        if (target != null) {
            getLookControl().setLookAt(target, 40.0F, 40.0F);
        }
        if (since == 0 && target != null) {
            Vec3 to = target.position().subtract(position()).multiply(1.0, 0.0, 1.0);
            Vec3 along = to.lengthSqr() < 1.0E-6 ? Vec3.ZERO
                    : to.normalize().scale(Math.min(0.75, 0.15 + to.length() * 0.14));
            setDeltaMovement(along.x, 0.45, along.z);
            this.hasImpulse = true;
            playSound(SoundEvents.SLIME_JUMP, 1.0F, 0.7F);
        }
        if (since >= 0 && since < LEAP_WINDOW_TICKS && !this.leapSpent && target != null
                && target.isAlive() && inReach(target)) {
            this.leapSpent = true;
            land(target);
        }
        if (since >= LEAP_RECOVERY_TICKS || isLatched()) {
            this.leapTicks = 0;
            this.leapCooldown = LEAP_COOLDOWN_TICKS;
        }
    }

    private boolean inReach(LivingEntity target) {
        double reach = getBbWidth() * 2.0F * getBbWidth() * 2.0F + target.getBbWidth();
        return distanceToSqr(target) <= reach * STRIKE_REACH_FACTOR;
    }

    /** The leap connects: latch, bounce off a helmet, or else just bite. */
    private void land(LivingEntity target) {
        if (!(target instanceof Player player) || !canLatchOnto(player)) {
            doHurtTarget(target);
        } else if (!player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            Vec3 back = position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize();
            setDeltaMovement(back.x * 0.6, 0.35, back.z * 0.6);
            this.hasImpulse = true;
            playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 1.4F);
        } else {
            latch(player);
        }
    }

    private boolean canLatchOnto(Player player) {
        return this.latchCooldown <= 0 && !player.isCreative() && !player.isSpectator()
                && player.getBbHeight() <= MAX_HOST_HEIGHT
                && this.level()
                    .getEntitiesOfClass(LucubraEntity.class, player.getBoundingBox().inflate(4.0),
                            other -> other.host == player)
                    .isEmpty();
    }

    // ------------------------------------------------------------------ the latch

    public boolean isLatched() {
        return this.level().isClientSide ? this.entityData.get(DATA_HOST) != NO_HOST
                : this.host != null;
    }

    /** The player whose head it is on; null on the client and when it is not latched. */
    @Nullable
    public Player getHost() {
        return this.host;
    }

    private void latch(Player player) {
        this.host = player;
        this.latchTicks = 0;
        this.entityData.set(DATA_HOST, player.getId());
        stopRiding();
        getNavigation().stop();
        applyEffects();
        sitOn(player);
        playSound(SoundEvents.SLIME_ATTACK, 1.0F, 0.6F);
    }

    private void tickLatch() {
        Player player = this.host;
        if (!player.isAlive() || player.isRemoved() || player.level() != this.level()
                || player.isCreative() || player.isSpectator() || distanceToSqr(player) > 256.0
                || ++this.latchTicks >= LATCH_TICKS) {
            release();
            return;
        }
        sitOn(player);
        getNavigation().stop();
        if (this.latchTicks % (EFFECT_TICKS / 4) == 0) {
            applyEffects();
        }
        if (this.latchTicks % LATCH_DAMAGE_INTERVAL == 0) {
            // a source with no attacker: the host is not knocked about once a second
            player.hurt(damageSources().magic(), 1.0F);
        }
    }

    private void sitOn(Entity player) {
        setPos(player.getX(), player.getY() + player.getBbHeight() - HEAD_OVERLAP, player.getZ());
        setDeltaMovement(Vec3.ZERO);
        setYRot(player.getYRot());
        setYBodyRot(player.getYRot());
        setYHeadRot(player.getYRot());
        resetFallDistance();
    }

    private void applyEffects() {
        this.host.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EFFECT_TICKS, 0),
                this);
        this.host.addEffect(new MobEffectInstance(MobEffects.DARKNESS, EFFECT_TICKS, 0), this);
    }

    /** Lets go of the host and drops beside them, leaving no effect of its own behind. */
    public void release() {
        Player player = this.host;
        if (player == null) {
            return;
        }
        this.host = null;
        this.latchCooldown = LATCH_COOLDOWN_TICKS;
        this.leapCooldown = LEAP_COOLDOWN_TICKS;
        this.entityData.set(DATA_HOST, NO_HOST);
        clearOwnEffect(player, MobEffects.MOVEMENT_SLOWDOWN);
        clearOwnEffect(player, MobEffects.DARKNESS);
        if (player.level() != this.level()) {
            return;
        }
        this.level()
            .getEntitiesOfClass(LucubraEntity.class, getBoundingBox().inflate(SWARM_RANGE))
            .forEach(other -> other.latchCooldown =
                    Math.max(other.latchCooldown, LATCH_COOLDOWN_TICKS));
        Vec3 side = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(1.1);
        Vec3 beside = player.position().add(side);
        boolean room =
                this.level().noCollision(this, getDimensions(getPose()).makeBoundingBox(beside));
        Vec3 spot = room ? beside : player.position();
        setPos(spot.x, spot.y, spot.z);
        setDeltaMovement(side.x * 0.2, 0.2, side.z * 0.2);
        this.hasImpulse = true;
    }

    /** A longer or stronger one came from somewhere else and stays. */
    private static void clearOwnEffect(Player player, MobEffect effect) {
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && current.getAmplifier() == 0
                && current.getDuration() <= EFFECT_TICKS) {
            player.removeEffect(effect);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof RiftMob) {
            return false;
        }
        if (!this.level().isClientSide && isLatched() && !isInvulnerableTo(source)) {
            release();
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        release();
        super.die(source);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        release();
        super.remove(reason);
    }

    @Override
    public void travel(Vec3 input) {
        if (!isLatched()) {
            super.travel(input);
        }
    }

    @Override
    public boolean isPushable() {
        return !isLatched() && super.isPushable();
    }

    @Override
    protected void doPush(Entity other) {
        if (!isLatched()) {
            super.doPush(other);
        }
    }

    @Override
    public boolean isInWall() {
        return !isLatched() && super.isInWall();
    }

    @Override
    public boolean isPickable() {
        return super.isPickable() && !isDeadOrDying();
    }

    // ------------------------------------------------------------------ climbing

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public boolean onClimbable() {
        return this.entityData.get(DATA_CLIMBING);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new LocomotionController<>(this, "move", 5, IDLE,
                Gait.onFoot(WALK, WALK_CLIP_SPEED)));
        controllers.add(new ActionController<>(this, "attack", 2).triggerableAnim("leap", LEAP));
        controllers.add(new AnimationController<>(this, "latch", 3,
                state -> isLatched() && !isDeadOrDying() ? state.setAndContinue(LATCHED)
                        : PlayState.STOP));
        controllers.add(DeathCollapse.controller(this, 2, DEATH));
    }

    @Override
    protected void tickDeath() {
        DeathCollapse.tick(this, DEATH_TICKS);
    }

    // ------------------------------------------------------------------ fight and sounds

    @Override
    public void setFightId(int fightId) {
        this.fightId = fightId;
    }

    @Override
    public int getFightId() {
        return this.fightId;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        saveFightId(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        loadFightId(tag);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SLIME_SQUISH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.3F, 1.2F);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
