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

import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import net.minecraft.nbt.CompoundTag;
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

import java.util.Locale;

public class LepidopterranEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.lepidopterran.idle");
    private static final RawAnimation FLY =
            RawAnimation.begin().thenLoop("animation.lepidopterran.fly");
    private static final RawAnimation BITE =
            RawAnimation.begin().thenPlay("animation.lepidopterran.bite");
    private static final RawAnimation SPIT =
            RawAnimation.begin().thenPlay("animation.lepidopterran.spit");

    /** Blocks per tick the fly clip was authored for (an estimate: the wingbeat follows it). */
    private static final double FLY_CLIP_SPEED = 0.2;
    private static final double STRIKE_REACH_FACTOR = 1.44;

    /**
     * An attack is a short state machine: wind-up (the client plays the anticipation clip, nothing
     * is hurt or spat yet), the strike on the last wind-up tick, then recovery. Lengths match the
     * clips from tools/alien-gen/export_creatures.py.
     */
    public enum AttackKind {
        NONE(0, 0),
        BITE(6, 14),
        SPIT(10, 12);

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
    private int spitCooldown = 50;
    private int diveCooldown;

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level,
            net.minecraft.world.entity.MobSpawnType spawnType) {
        return super.checkSpawnRules(level, spawnType)
                && (spawnType != net.minecraft.world.entity.MobSpawnType.NATURAL
                        && spawnType != net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION
                        || NullVoidSpawns.hasGroundBelow(level, blockPosition(),
                                NullVoidSpawns.FLYER_HEIGHT));
    }

    public LepidopterranEntity(EntityType<? extends LepidopterranEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.MOVEMENT_SPEED, 0.42)
            .add(Attributes.FLYING_SPEED, 0.9)
            .add(Attributes.ATTACK_DAMAGE, 4.0)
            .add(Attributes.MAX_HEALTH, 20.0);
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
                // the bite starts here; the damage lands after the wind-up (tickAttack)
                if (distToTargetSqr <= getAttackReachSqr(target)) {
                    startBite(target);
                }
            }
        });
        this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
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
        if (this.spitCooldown > 0) {
            this.spitCooldown--;
        }
        if (this.diveCooldown > 0) {
            this.diveCooldown--;
        }
        tickAttack();
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || distanceToSqr(target) > 400.0) {
            return;
        }
        if (distanceToSqr(target) <= 196.0 && this.spitCooldown <= 0) {
            startSpit(target);
        }
        if (distanceToSqr(target) > 9.0 && distanceToSqr(target) < 225.0) {
            Vec3 direction = target.position().subtract(position()).normalize();
            setDeltaMovement(getDeltaMovement().scale(0.75).add(direction.scale(0.13)));
            hasImpulse = true;
            if (this.diveCooldown <= 0 && distanceToSqr(target) < 49.0) {
                this.diveCooldown = 35;
            }
        }
    }

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
    }

    /** Starts a bite at the target if the lepidopterran is free. */
    public boolean startBite(LivingEntity target) {
        if (isAttacking() || target == null || !target.isAlive() || this.level().isClientSide) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.BITE);
    }

    /** Starts a spit at the target: it leaves after the wind-up, not on this tick. */
    public boolean startSpit(LivingEntity target) {
        if (isAttacking() || target == null || !target.isAlive() || this.level().isClientSide) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.SPIT);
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
        if (this.attackKind == AttackKind.NONE) {
            return;
        }
        LivingEntity target = getTarget();
        this.attackTicks++;
        if (target != null) {
            getLookControl().setLookAt(target, 40.0F, 40.0F);
        }
        if (this.attackTicks == this.attackKind.windUpTicks) {
            resolveAttack(target);
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
        }
    }

    /** The wind-up is over: land the bite or fire the spit, but only at what is still there. */
    private void resolveAttack(LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return;
        }
        switch (this.attackKind) {
            case BITE -> {
                double reach = getBbWidth() * 2.0F * getBbWidth() * 2.0F + target.getBbWidth();
                if (distanceToSqr(target) <= reach * STRIKE_REACH_FACTOR) {
                    doHurtTarget(target);
                }
            }
            case SPIT -> {
                if (distanceToSqr(target) <= 225.0) {
                    spit(target);
                }
            }
            default -> {
            }
        }
    }

    private void spit(LivingEntity target) {
        Vec3 aim = target.getBoundingBox().getCenter().subtract(getEyePosition());
        SlimeSpitEntity spit =
                new SlimeSpitEntity(EntityTypesInit.LEPIDOPTERAN_SLIME.get(), this, this.level());
        spit.setPos(getX(), getEyeY(), getZ());
        spit.shoot(aim.x, aim.y, aim.z, 1.65F, 1.0F);
        this.level().addFreshEntity(spit);
        this.spitCooldown = 60;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5, this::movementAnimation)
            .setAnimationSpeedHandler(LepidopterranEntity::locomotionSpeed));
        controllers.add(new AnimationController<>(this, "attack", 2, state -> PlayState.STOP)
            .triggerableAnim("bite", BITE)
            .triggerableAnim("spit", SPIT));
    }

    private static double speed(LepidopterranEntity bug) {
        return bug.position().distanceTo(new Vec3(bug.xo, bug.yo, bug.zo));
    }

    private static double locomotionSpeed(LepidopterranEntity bug) {
        double speed = speed(bug);
        if (speed < 0.01) {
            return 1.0;
        }
        return Math.max(0.8, Math.min(1.5, speed / FLY_CLIP_SPEED));
    }

    private PlayState movementAnimation(AnimationState<LepidopterranEntity> state) {
        return state.setAndContinue(speed(this) < 0.03 ? IDLE : FLY);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("spit_cooldown", this.spitCooldown);
        tag.putInt("dive_cooldown", this.diveCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.spitCooldown = tag.getInt("spit_cooldown");
        this.diveCooldown = tag.getInt("dive_cooldown");
        setNoGravity(true);
    }
}
