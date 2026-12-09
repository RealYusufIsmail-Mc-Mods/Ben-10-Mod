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
import io.github.realyusufismail.bentenmod.entity.ai.CrabWaterAvoidingRandomWalkingGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Locale;
import java.util.Random;

public class CrabEntity extends Monster implements RangedAttackMob, GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.kraab.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.kraab.walk");
    private static final RawAnimation CLAW = RawAnimation.begin().thenPlay("animation.kraab.claw");
    private static final RawAnimation SHOOT =
            RawAnimation.begin().thenPlay("animation.kraab.shoot");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.kraab.hurt");

    /** Blocks per tick the walk clip was authored for; the clip speed follows the real speed. */
    private static final double WALK_CLIP_SPEED = 0.16;
    /** A claw swing may land a little beyond the distance that started it. */
    private static final double STRIKE_REACH_FACTOR = 1.44;
    private static final int CLAW_COOLDOWN = 12;

    /**
     * An attack is a short state machine: wind-up (the client plays the anticipation clip, nothing
     * is hurt yet), the strike (damage lands or the bolt leaves on the last wind-up tick), then
     * recovery. Lengths match the clips from tools/alien-gen/export_creatures.py.
     */
    public enum AttackKind {
        NONE(0, 0),
        CLAW(8, 12),
        SHOOT(14, 10);

        public final int windUpTicks;
        public final int recoveryTicks;

        AttackKind(int windUpTicks, int recoveryTicks) {
            this.windUpTicks = windUpTicks;
            this.recoveryTicks = recoveryTicks;
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent =
            new ServerBossEvent(Component.translatable("entity." + BenTenMod.MOD_ID + ".crab"),
                    BossBarColor.RED, BossBarOverlay.PROGRESS);
    private AttackKind attackKind = AttackKind.NONE;
    private int attackTicks;
    private int clawCooldown;
    private int hurtAnimCooldown;
    private LivingEntity shootTarget;
    private boolean lowHealthLineSpoken;

    public CrabEntity(EntityType<? extends CrabEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 40)
            .add(Attributes.MOVEMENT_SPEED, 0.27)
            .add(Attributes.ATTACK_DAMAGE, 12)
            .add(Attributes.ARMOR, 12)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
            .add(Attributes.MAX_HEALTH, 80);
    }

    public static <T extends Mob> boolean canKrabEntitySpawn(EntityType<T> entityType,
            ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, Random random) {
        return level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {
                // the swing starts here; the damage lands after the wind-up (tickAttack)
                if (distToTargetSqr <= getAttackReachSqr(target)) {
                    startClaw(target);
                }
            }

            @Override
            public boolean canUse() {
                LivingEntity target = CrabEntity.this.getTarget();
                return target != null && CrabEntity.this.distanceToSqr(target) <= 16.0
                        && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                LivingEntity target = CrabEntity.this.getTarget();
                return target != null && CrabEntity.this.distanceToSqr(target) <= 16.0
                        && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 40, 12.0F) {
            @Override
            public boolean canUse() {
                LivingEntity target = CrabEntity.this.getTarget();
                return target != null && CrabEntity.this.distanceToSqr(target) > 16.0
                        && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                LivingEntity target = CrabEntity.this.getTarget();
                return target != null && CrabEntity.this.distanceToSqr(target) > 16.0
                        && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(3, new CrabWaterAvoidingRandomWalkingGoal(this, 1));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        super.registerGoals();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 6, this::movementAnimation)
            .setAnimationSpeedHandler(CrabEntity::locomotionSpeed));
        controllers.add(new AnimationController<>(this, "attack", 3, state -> PlayState.STOP)
            .triggerableAnim("claw", CLAW)
            .triggerableAnim("shoot", SHOOT));
        controllers.add(new AnimationController<>(this, "reaction", 0, state -> PlayState.STOP)
            .triggerableAnim("hurt", HURT));
    }

    private static double horizontalSpeed(CrabEntity crab) {
        return Math.hypot(crab.getX() - crab.xo, crab.getZ() - crab.zo);
    }

    private static double locomotionSpeed(CrabEntity crab) {
        double speed = horizontalSpeed(crab);
        if (speed < 0.01) {
            return 1.0;
        }
        return Math.max(0.5, Math.min(2.0, speed / WALK_CLIP_SPEED));
    }

    private PlayState movementAnimation(AnimationState<CrabEntity> state) {
        return state.setAndContinue(horizontalSpeed(this) < 0.01 ? IDLE : WALK);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
    }

    /** Starts a claw swing at the target if the Kraab is free and off cooldown. */
    public boolean startClaw(LivingEntity target) {
        if (isAttacking() || this.clawCooldown > 0 || target == null || !target.isAlive()) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.CLAW);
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
        if (this.clawCooldown > 0) {
            this.clawCooldown--;
        }
        if (this.attackKind == AttackKind.NONE) {
            return;
        }
        LivingEntity target = this.attackKind == AttackKind.SHOOT ? this.shootTarget : getTarget();
        this.attackTicks++;
        getNavigation().stop();
        if (target != null) {
            getLookControl().setLookAt(target, 40.0F, 40.0F);
        }
        if (this.attackTicks == this.attackKind.windUpTicks) {
            resolveAttack(target);
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            if (this.attackKind == AttackKind.CLAW) {
                this.clawCooldown = CLAW_COOLDOWN;
            }
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
            this.shootTarget = null;
        }
    }

    /** The wind-up is over: land the strike, but only on what is still there. */
    private void resolveAttack(LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return;
        }
        switch (this.attackKind) {
            case CLAW -> {
                double reach = getBbWidth() * 2.0F * getBbWidth() * 2.0F + target.getBbWidth();
                if (distanceToSqr(target) <= reach * STRIKE_REACH_FACTOR) {
                    doHurtTarget(target);
                }
            }
            case SHOOT -> fireBolt(target);
            default -> {
            }
        }
    }

    private void fireBolt(LivingEntity target) {
        Vec3 origin = position().add(0, getEyeHeight() * 0.75, 0).add(getLookAngle().scale(1.1));
        CrabBoltEntity bolt = new CrabBoltEntity(origin.x, origin.y, origin.z, level(), this);
        bolt.shoot(target.getX() - origin.x, target.getEyeY() - origin.y, target.getZ() - origin.z,
                0.8F, 1.0F);
        level().addFreshEntity(bolt);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && this.hurtAnimCooldown <= 0) {
            this.hurtAnimCooldown = 12;
            triggerAnim("reaction", "hurt");
        }
        return hurt;
    }

    @Override
    public int getHeadRotSpeed() {
        return 2;
    }

    @Override
    public void tick() {
        super.tick();
        updateSwingTime();
        if (this.level().isClientSide) {
            return;
        }
        if (this.hurtAnimCooldown > 0) {
            this.hurtAnimCooldown--;
        }
        tickAttack();
        this.bossEvent
            .setProgress(this.getMaxHealth() <= 0 ? 0 : this.getHealth() / this.getMaxHealth());
        if (!this.lowHealthLineSpoken && getHealth() <= getMaxHealth() * 0.25F) {
            this.lowHealthLineSpoken =
                    BossChatter.sayVariant(this, ChatFormatting.GOLD, "kraab.low_health", 2);
        }
    }

    /**
     * The goal asks for a bolt: the shot leaves after the wind-up, aimed at where the target is
     * then.
     */
    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        if (isAttacking() || !target.isAlive()) {
            return;
        }
        this.shootTarget = target;
        if (!startAttack(AttackKind.SHOOT)) {
            this.shootTarget = null;
        }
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
        BossChatter.sayVariant(this, ChatFormatting.GOLD, "kraab.death", 2);
        this.bossEvent.removeAllPlayers();
        super.die(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("chatter_low_health", this.lowHealthLineSpoken);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.lowHealthLineSpoken = tag.getBoolean("chatter_low_health");
    }

    @Override
    public void remove(RemovalReason reason) {
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
    }
}
