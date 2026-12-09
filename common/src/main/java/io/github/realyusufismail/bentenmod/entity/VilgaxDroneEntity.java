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

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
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

import java.util.Locale;
import java.util.UUID;

public class VilgaxDroneEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.vilgax_drone.idle");
    private static final RawAnimation FLY =
            RawAnimation.begin().thenLoop("animation.vilgax_drone.fly");
    private static final RawAnimation STRIKE =
            RawAnimation.begin().thenPlay("animation.vilgax_drone.strike");
    private static final RawAnimation DASH =
            RawAnimation.begin().thenPlay("animation.vilgax_drone.dash");

    /** Blocks per tick the fly clip was authored for; the clip speed follows the real speed. */
    private static final double FLY_CLIP_SPEED = 0.15;

    /**
     * An attack is a short state machine: wind-up (the client plays the anticipation clip, nothing
     * is hurt or launched yet), the strike on the last wind-up tick, then recovery. Lengths match
     * the clips from tools/alien-gen/export_creatures.py.
     */
    public enum AttackKind {
        NONE(0, 0),
        STRIKE(8, 8),
        DASH(8, 10);

        public final int windUpTicks;
        public final int recoveryTicks;

        AttackKind(int windUpTicks, int recoveryTicks) {
            this.windUpTicks = windUpTicks;
            this.recoveryTicks = recoveryTicks;
        }
    }

    private static final int MAX_LIFETIME = 20 * 180;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID vilgaxId;
    private int lifetime;
    private int dashCooldown = 30;
    private boolean ownerSeen;
    private AttackKind attackKind = AttackKind.NONE;
    private int attackTicks;
    private int strikeCooldown;

    public VilgaxDroneEntity(EntityType<? extends VilgaxDroneEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 32)
            .add(Attributes.MOVEMENT_SPEED, 0.32)
            .add(Attributes.FLYING_SPEED, 0.7)
            .add(Attributes.ATTACK_DAMAGE, 3)
            .add(Attributes.MAX_HEALTH, 16);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FlyingPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {
                // the strike starts here; the damage lands after the wind-up (tickAttack)
                if (distToTargetSqr <= getAttackReachSqr(target)) {
                    startStrike(target);
                }
            }
        });
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        super.registerGoals();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5, this::movementAnimation)
            .setAnimationSpeedHandler(VilgaxDroneEntity::locomotionSpeed));
        controllers.add(new AnimationController<>(this, "attack", 2, state -> PlayState.STOP)
            .triggerableAnim("strike", STRIKE)
            .triggerableAnim("dash", DASH));
    }

    private static double speed(VilgaxDroneEntity drone) {
        return drone.position().distanceTo(new Vec3(drone.xo, drone.yo, drone.zo));
    }

    private static double locomotionSpeed(VilgaxDroneEntity drone) {
        double speed = speed(drone);
        if (speed < 0.01) {
            return 1.0;
        }
        return Math.max(0.7, Math.min(1.6, speed / FLY_CLIP_SPEED));
    }

    private PlayState movementAnimation(AnimationState<VilgaxDroneEntity> state) {
        return state.setAndContinue(speed(this) < 0.02 ? IDLE : FLY);
    }

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
    }

    /** Starts a ramming strike at the target if the drone is free and off cooldown. */
    public boolean startStrike(LivingEntity target) {
        if (isAttacking() || this.strikeCooldown > 0 || target == null || !target.isAlive()) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.STRIKE);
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
        if (this.strikeCooldown > 0) {
            this.strikeCooldown--;
        }
        if (this.attackKind == AttackKind.NONE) {
            return;
        }
        LivingEntity target = getTarget();
        this.attackTicks++;
        getNavigation().stop();
        if (this.attackTicks <= this.attackKind.windUpTicks) {
            setDeltaMovement(getDeltaMovement().scale(0.5)); // hover and coil up during the wind-up
        }
        if (target != null) {
            getLookControl().setLookAt(target, 60.0F, 60.0F);
        }
        if (this.attackTicks == this.attackKind.windUpTicks) {
            resolveAttack(target);
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            if (this.attackKind == AttackKind.STRIKE) {
                this.strikeCooldown = 8;
            }
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
        }
    }

    /** The wind-up is over: ram or lunge, but only at a target that is still there. */
    private void resolveAttack(LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return;
        }
        switch (this.attackKind) {
            case STRIKE -> {
                double reach = getBbWidth() * 2.0F * getBbWidth() * 2.0F + target.getBbWidth();
                if (distanceToSqr(target) <= reach * 1.44) {
                    doHurtTarget(target);
                }
            }
            case DASH -> {
                if (distanceToSqr(target) < 100.0) {
                    Vec3 dash = target.position().subtract(position()).normalize().scale(0.75);
                    setDeltaMovement(dash);
                    this.hasImpulse = true;
                }
            }
            default -> {
            }
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public void setVilgaxId(UUID id) {
        this.vilgaxId = id;
    }

    public boolean belongsTo(UUID id) {
        return id.equals(this.vilgaxId);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (++this.lifetime >= MAX_LIFETIME) {
            discard();
            return;
        }
        if (this.vilgaxId != null && this.level() instanceof ServerLevel serverLevel) {
            var owner = serverLevel.getEntity(this.vilgaxId);
            if (owner instanceof VilgaxEntity vilgax) {
                this.ownerSeen = true;
                if (!vilgax.isAlive()) {
                    discard();
                    return;
                }
            } else if (this.ownerSeen) {
                discard();
                return;
            }
        }
        tickAttack();
        LivingEntity target = getTarget();
        if (target != null && target.isAlive() && !isAttacking() && --this.dashCooldown <= 0
                && distanceToSqr(target) < 64.0 && distanceToSqr(target) > 3.0) {
            this.dashCooldown = 40;
            startAttack(AttackKind.DASH);
        } else if (this.dashCooldown < 0) {
            this.dashCooldown = 0;
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            Vec3 dash = living.position().subtract(position()).normalize().scale(0.35);
            living.push(dash.x, 0.15, dash.z);
            living.hurtMarked = true;
            this.dashCooldown = 40;
        }
        return hit;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.vilgaxId != null) {
            tag.putUUID("vilgax", this.vilgaxId);
        }
        tag.putInt("lifetime", this.lifetime);
        tag.putInt("dash_cooldown", this.dashCooldown);
        tag.putBoolean("owner_seen", this.ownerSeen);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.vilgaxId = tag.hasUUID("vilgax") ? tag.getUUID("vilgax") : null;
        this.lifetime = tag.getInt("lifetime");
        this.dashCooldown = tag.contains("dash_cooldown") ? tag.getInt("dash_cooldown") : 30;
        this.ownerSeen = tag.getBoolean("owner_seen");
    }
}
