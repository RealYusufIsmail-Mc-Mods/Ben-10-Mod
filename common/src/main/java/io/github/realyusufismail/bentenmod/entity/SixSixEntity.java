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
import io.github.realyusufismail.bentenmod.entity.animation.ActionController;
import io.github.realyusufismail.bentenmod.entity.animation.DeathCollapse;
import io.github.realyusufismail.bentenmod.entity.animation.LocomotionController;
import io.github.realyusufismail.bentenmod.entity.animation.LocomotionController.Gait;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixService;
import java.util.EnumSet;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * SixSix, the bounty hunter sent after the Omnitrix. He circles above his mark on a jetpack, dives
 * through it with his wrist blades, and empties his missile racks from range. Both attacks have a
 * wind-up, and the dive goes where the target was when it started, so a sidestep beats it.
 */
public class SixSixEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.sixsix.idle");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("animation.sixsix.fly");
    private static final RawAnimation BLADES =
            RawAnimation.begin().thenPlay("animation.sixsix.blades");
    private static final RawAnimation MISSILES =
            RawAnimation.begin().thenPlay("animation.sixsix.missiles");
    private static final RawAnimation DEATH =
            RawAnimation.begin().thenPlayAndHold("animation.sixsix.death");
    /** Length of the death clip, in ticks. */
    private static final int DEATH_TICKS = 40;
    /** Blocks per tick at which the flight pose is fully laid out. */
    private static final double FLY_CLIP_SPEED = 0.3;

    public static final double BLADES_MAX_RANGE = 12.0;
    public static final double MISSILES_MIN_RANGE = 6.0;
    public static final double MISSILES_MAX_RANGE = 30.0;
    /** Gap between the hitboxes that a blade still covers. */
    private static final double BLADE_REACH = 1.1;
    private static final double DIVE_SPEED = 0.95;
    /** Ticks after the strike during which the dive can still connect. */
    private static final int DIVE_WINDOW_TICKS = 8;
    /** The racks fire in pairs, this many ticks apart. */
    private static final int MISSILE_INTERVAL_TICKS = 3;
    private static final int MISSILE_PAIRS = 3;
    private static final int BLADES_COOLDOWN_TICKS = 70;
    private static final int MISSILES_COOLDOWN_TICKS = 160;
    private static final double HOVER_RADIUS = 8.0;
    private static final double HOVER_HEIGHT = 3.5;

    /** An attack: its damage lands windUpTicks after it starts, then he recovers. */
    public enum AttackKind {
        NONE(0, 0),
        BLADES(12, 14),
        MISSILES(16, 20);

        public final int windUpTicks;
        public final int recoveryTicks;

        AttackKind(int windUpTicks, int recoveryTicks) {
            this.windUpTicks = windUpTicks;
            this.recoveryTicks = recoveryTicks;
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent =
            new ServerBossEvent(Component.translatable("entity." + BenTenMod.MOD_ID + ".sixsix"),
                    BossBarColor.PURPLE, BossBarOverlay.NOTCHED_6);
    private AttackKind attackKind = AttackKind.NONE;
    private int attackTicks;
    private int bladesCooldown = 40;
    private int missilesCooldown = 80;
    /** Where the dive is heading, or null when he isn't diving. */
    private Vec3 dive;

    public SixSixEntity(EntityType<? extends SixSixEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.xpReward = 40;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 48.0)
            .add(Attributes.MOVEMENT_SPEED, 0.35)
            .add(Attributes.FLYING_SPEED, 0.7)
            .add(Attributes.ATTACK_DAMAGE, 8.0)
            .add(Attributes.ARMOR, 8.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
            .add(Attributes.MAX_HEALTH, 90.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new CircleTargetGoal());
        this.goalSelector.addGoal(2, new WaterAvoidingRandomFlyingGoal(this, 0.7));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // the contract is on the watch: players without one are left alone unless they attack
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10,
                true, false,
                player -> player instanceof ServerPlayer mark && OmnitrixService.isEquipped(mark)));
    }

    /** Keeps moving around the target, above it and at blade distance, until an attack is ready. */
    private final class CircleTargetGoal extends Goal {
        private double angle;
        private int side = 1;
        private int nextPath;

        CircleTargetGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            this.angle = Math.atan2(getZ() - target.getZ(), getX() - target.getX());
            this.side = getRandom().nextBoolean() ? 1 : -1;
            this.nextPath = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null || isAttacking()) {
                return;
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (--this.nextPath > 0 && !getNavigation().isDone()) {
                return;
            }
            this.nextPath = adjustedTickDelay(12);
            if (horizontalCollision || getRandom().nextInt(8) == 0) {
                this.side = -this.side;
            }
            this.angle += this.side * 0.6;
            double x = target.getX() + Math.cos(this.angle) * HOVER_RADIUS;
            double y = target.getY() + HOVER_HEIGHT + Math.sin(tickCount * 0.05) * 1.2;
            double z = target.getZ() + Math.sin(this.angle) * HOVER_RADIUS;
            if (!level().getBlockState(BlockPos.containing(x, y, z)).isAir()
                    || !getNavigation().moveTo(x, y, z, 1.0)) {
                // no room to circle (a cave, a house): close in instead
                getNavigation().moveTo(target, 1.0);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (isAlive()) {
                exhaust();
            }
            return;
        }
        this.bossEvent.setProgress(getHealth() / getMaxHealth());
        if (isDeadOrDying()) {
            return;
        }
        if (getTarget() != null && !isHuntable(getTarget())) {
            setTarget(null);
        }
        tickAttack();
        if (isAttacking()) {
            return;
        }
        if (this.bladesCooldown > 0) {
            this.bladesCooldown--;
        }
        if (this.missilesCooldown > 0) {
            this.missilesCooldown--;
        }
        LivingEntity target = getTarget();
        if (target == null || isNoAi()) {
            return;
        }
        double distance = distanceTo(target);
        if (this.missilesCooldown == 0 && distance >= MISSILES_MIN_RANGE
                && distance <= MISSILES_MAX_RANGE && hasLineOfSight(target)) {
            startMissiles(target);
        } else if (this.bladesCooldown == 0 && distance <= BLADES_MAX_RANGE
                && hasLineOfSight(target)) {
            startBlades(target);
        }
    }

    /** A player who took a portal is still alive, but out of reach. */
    private boolean isHuntable(LivingEntity target) {
        return target != null && target.isAlive() && target.level() == this.level();
    }

    /** Vanilla's 0.02 tops out below walking pace; this lets him run down a sprinting player. */
    @Override
    protected float getFlyingSpeed() {
        return 0.05F;
    }

    /** A thread of smoke from the two nozzles. */
    private void exhaust() {
        if (this.random.nextInt(3) != 0) {
            return;
        }
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        double side = this.random.nextBoolean() ? 0.2 : -0.2;
        double x = getX() + Mth.sin(yaw) * 0.35 + Mth.cos(yaw) * side;
        double z = getZ() - Mth.cos(yaw) * 0.35 + Mth.sin(yaw) * side;
        this.level().addParticle(ParticleTypes.SMOKE, x, getY() + 0.3, z, 0.0, -0.08, 0.0);
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new LocomotionController<>(this, "move", 6, IDLE,
                Gait.inFlight(FLY, FLY_CLIP_SPEED)));
        controllers.add(new ActionController<>(this, "attack", 2).triggerableAnim("blades", BLADES)
            .triggerableAnim("missiles", MISSILES));
        controllers.add(DeathCollapse.controller(this, 2, DEATH));
    }

    // ------------------------------------------------------------------ attacks

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
    }

    /** Starts a dive at the target if he is free: he climbs and draws, then goes through it. */
    public boolean startBlades(LivingEntity target) {
        return startAttack(AttackKind.BLADES, target);
    }

    /** Starts a volley at the target if he is free: the racks lock before the first pair leaves. */
    public boolean startMissiles(LivingEntity target) {
        return startAttack(AttackKind.MISSILES, target);
    }

    private boolean startAttack(AttackKind kind, LivingEntity target) {
        if (isAttacking() || isDeadOrDying() || this.level().isClientSide || target == null
                || !target.isAlive()) {
            return false;
        }
        setTarget(target);
        this.attackKind = kind;
        this.attackTicks = 0;
        this.dive = null;
        getNavigation().stop();
        playSound(kind == AttackKind.BLADES ? SoundEvents.ARMOR_EQUIP_NETHERITE
                : SoundEvents.PISTON_EXTEND, 1.0F, kind == AttackKind.BLADES ? 1.6F : 1.3F);
        triggerAnim("attack", kind.name().toLowerCase(Locale.ROOT));
        return true;
    }

    private void tickAttack() {
        if (this.attackKind == AttackKind.NONE) {
            return;
        }
        LivingEntity target = getTarget();
        boolean targetAlive = isHuntable(target);
        this.attackTicks++;
        int sinceStrike = this.attackTicks - this.attackKind.windUpTicks;
        if (targetAlive && this.dive == null) {
            getLookControl().setLookAt(target, 40.0F, 40.0F);
        }
        if (sinceStrike < 0) {
            setDeltaMovement(getDeltaMovement().scale(0.6)); // brakes, so the wind-up reads
        } else if (this.attackKind == AttackKind.MISSILES) {
            setDeltaMovement(getDeltaMovement().scale(0.8));
            if (targetAlive && sinceStrike % MISSILE_INTERVAL_TICKS == 0
                    && sinceStrike < MISSILE_PAIRS * MISSILE_INTERVAL_TICKS) {
                firePair(target);
            }
        } else {
            tickDive(target, targetAlive, sinceStrike);
        }
        if (sinceStrike >= this.attackKind.recoveryTicks) {
            if (this.attackKind == AttackKind.BLADES) {
                this.bladesCooldown = BLADES_COOLDOWN_TICKS;
            } else {
                this.missilesCooldown = MISSILES_COOLDOWN_TICKS;
            }
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
        }
    }

    /**
     * One straight run along the line picked at the strike; it can hit once, then he climbs out.
     */
    private void tickDive(LivingEntity target, boolean targetAlive, int sinceStrike) {
        if (sinceStrike == 0 && targetAlive) {
            this.dive = target.getBoundingBox()
                .getCenter()
                .subtract(getBoundingBox().getCenter())
                .normalize();
            playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.2F, 0.7F);
        }
        if (this.dive == null) {
            return;
        }
        boolean hit = targetAlive
                && getBoundingBox().inflate(BLADE_REACH).intersects(target.getBoundingBox());
        if (hit) {
            doHurtTarget(target);
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.2F);
            if (this.level() instanceof ServerLevel server) {
                Vec3 at = target.getBoundingBox().getCenter();
                server.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0,
                        0.0);
            }
        }
        if (hit || horizontalCollision || sinceStrike >= DIVE_WINDOW_TICKS) {
            setDeltaMovement(this.dive.x * 0.35, 0.45, this.dive.z * 0.35);
            this.dive = null;
        } else {
            setDeltaMovement(this.dive.scale(DIVE_SPEED));
        }
        this.hasImpulse = true;
    }

    /** One missile from each shoulder, thrown a little wide before it turns in. */
    private void firePair(LivingEntity target) {
        Vec3 aim = target.getBoundingBox().getCenter().subtract(getEyePosition()).normalize();
        Vec3 right = new Vec3(-aim.z, 0.0, aim.x).normalize();
        for (int side = -1; side <= 1; side += 2) {
            Vec3 from = getEyePosition().add(right.scale(0.4 * side)).add(aim.scale(0.4));
            SixSixMissileEntity missile = new SixSixMissileEntity(this, from, target);
            missile.launch(aim.add(right.scale(0.22 * side)).add(0.0, 0.12, 0.0));
            this.level().addFreshEntity(missile);
        }
        setDeltaMovement(getDeltaMovement().subtract(aim.scale(0.12)));
        this.hasImpulse = true;
        playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.4F, 1.3F);
    }

    // ------------------------------------------------------------------ flight and death

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    /** The jetpack quits with him: the body drops out of the air. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        setNoGravity(false);
        this.bossEvent.removeAllPlayers();
    }

    @Override
    protected void tickDeath() {
        DeathCollapse.tick(this, DEATH_TICKS);
    }

    @Override
    public boolean isPickable() {
        return super.isPickable() && !isDeadOrDying();
    }

    /** He gives up the hunt only when his mark is far away. */
    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return distanceSqr > 96.0 * 96.0;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setNoGravity(!isDeadOrDying());
        if (hasCustomName()) {
            this.bossEvent.setName(getDisplayName());
        }
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(getDisplayName());
    }

    // ------------------------------------------------------------------ boss bar

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!isDeadOrDying()) {
            this.bossEvent.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return 0.55F + this.random.nextFloat() * 0.1F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
