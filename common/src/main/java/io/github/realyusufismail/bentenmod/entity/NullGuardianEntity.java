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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Locale;

public class NullGuardianEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.null_guardian.idle");
    private static final RawAnimation FLY =
            RawAnimation.begin().thenLoop("animation.null_guardian.fly");
    private static final RawAnimation BUMP =
            RawAnimation.begin().thenPlay("animation.null_guardian.bump");
    private static final RawAnimation BEAM =
            RawAnimation.begin().thenPlay("animation.null_guardian.beam");

    /** Blocks per tick the fly clip was authored for (an estimate: the pulse rate follows it). */
    private static final double FLY_CLIP_SPEED = 0.1;
    private static final double STRIKE_REACH_FACTOR = 1.44;
    /** Ticks of the beam clip's wind-up, before the pull starts. */
    private static final int BEAM_WIND_UP = 12;
    private static final int BEAM_PULL = 40;
    private static final int BEAM_COOLDOWN = 100;

    /**
     * An attack is a short state machine: wind-up (the client plays the anticipation clip, nothing
     * happens yet), the strike on the last wind-up tick (the bump lands, or the tractor pull
     * begins), then recovery. Lengths match the clips from tools/alien-gen/export_creatures.py. The
     * beam's recovery is its 2 s pull hold plus the release.
     */
    public enum AttackKind {
        NONE(0, 0),
        BUMP(8, 12),
        BEAM(BEAM_WIND_UP, BEAM_PULL + 12);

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
    private int beamTicks;
    private int beamCooldown;
    private BlockPos patrolOrigin;

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level,
            net.minecraft.world.entity.MobSpawnType spawnType) {
        return super.checkSpawnRules(level, spawnType)
                && (spawnType != net.minecraft.world.entity.MobSpawnType.NATURAL
                        && spawnType != net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION
                        || NullVoidSpawns.hasGroundBelow(level, blockPosition(), 1));
    }

    public NullGuardianEntity(EntityType<? extends NullGuardianEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.MOVEMENT_SPEED, 0.28)
            .add(Attributes.FLYING_SPEED, 0.5)
            .add(Attributes.ATTACK_DAMAGE, 8.0)
            .add(Attributes.ARMOR, 8.0)
            .add(Attributes.MAX_HEALTH, 60.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FlyingPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new DelayedMeleeAttackGoal());
        this.goalSelector.addGoal(2, new RandomStrollGoal(this, 0.75));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        super.registerGoals();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide
                && source.getEntity() instanceof LivingEntity attacker) {
            startBeam(attacker);
            if (attacker instanceof Player) {
                for (NullGuardianEntity ally : this.level()
                    .getEntitiesOfClass(NullGuardianEntity.class, getBoundingBox().inflate(24.0),
                            other -> other != this && other.isAlive())) {
                    ally.startBeam(attacker);
                }
            }
        }
        return hurt;
    }

    /** Starts the tractor beam: the pull begins after the wind-up, not on this tick. */
    public boolean startBeam(LivingEntity target) {
        setTarget(target);
        if (isAttacking() || this.beamTicks > 0 || this.beamCooldown > 0
                || this.level().isClientSide) {
            return false;
        }
        return startAttack(AttackKind.BEAM);
    }

    /** Starts a bump at the target if the guardian is free. */
    public boolean startBump(LivingEntity target) {
        if (isAttacking() || this.beamTicks > 0 || target == null || !target.isAlive()
                || this.level().isClientSide) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.BUMP);
    }

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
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

    private void tickAttack(LivingEntity target) {
        if (this.attackKind == AttackKind.NONE) {
            return;
        }
        this.attackTicks++;
        if (target != null) {
            getLookControl().setLookAt(target, 40.0F, 40.0F);
        }
        if (this.attackKind == AttackKind.BUMP) {
            getNavigation().stop();
        }
        if (this.attackTicks == this.attackKind.windUpTicks) {
            resolveAttack(target);
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
        }
    }

    /** The wind-up is over: the bump lands on what is still in reach, or the pull begins. */
    private void resolveAttack(LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return;
        }
        switch (this.attackKind) {
            case BUMP -> {
                double reach = getBbWidth() * 2.0F * getBbWidth() * 2.0F + target.getBbWidth();
                if (distanceToSqr(target) <= reach * STRIKE_REACH_FACTOR) {
                    doHurtTarget(target);
                }
            }
            case BEAM -> this.beamTicks = BEAM_PULL;
            default -> {
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (this.patrolOrigin == null) {
            this.patrolOrigin = blockPosition();
            restrictTo(this.patrolOrigin, 16);
        }
        if (this.beamCooldown > 0) {
            this.beamCooldown--;
        }
        LivingEntity target = getTarget();
        tickAttack(target);
        if (target == null || !target.isAlive()) {
            this.beamTicks = 0;
            return;
        }
        if (!isAttacking() && this.beamTicks <= 0 && this.beamCooldown <= 0
                && distanceToSqr(target) <= 400.0) {
            startBeam(target);
        }
        if (this.beamTicks > 0) {
            pullWithBeam(target);
            this.beamTicks--;
            if (this.beamTicks == 0) {
                this.beamCooldown = BEAM_COOLDOWN;
            }
        }
    }

    private void pullWithBeam(LivingEntity target) {
        Vec3 start = getEyePosition();
        Vec3 end = target.getBoundingBox().getCenter();
        Vec3 pull = start.subtract(end).normalize().scale(0.2).add(0.0, 0.06, 0.0);
        target.setDeltaMovement(target.getDeltaMovement().scale(0.55).add(pull));
        target.hasImpulse = true;
        target.hurtMarked = true;
        if (this.level() instanceof ServerLevel serverLevel && this.tickCount % 3 == 0) {
            Vec3 beam = end.subtract(start);
            for (int i = 1; i <= 6; i++) {
                Vec3 point = start.add(beam.scale(i / 7.0));
                serverLevel.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 1,
                        0.015, 0.015, 0.015, 0.0);
            }
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        if (this.beamTicks > 0) {
            return false;
        }
        return super.doHurtTarget(target);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 6, this::movementAnimation)
            .setAnimationSpeedHandler(NullGuardianEntity::locomotionSpeed));
        controllers.add(new AnimationController<>(this, "attack", 3, state -> PlayState.STOP)
            .triggerableAnim("bump", BUMP)
            .triggerableAnim("beam", BEAM));
    }

    private static double speed(NullGuardianEntity guardian) {
        return guardian.position().distanceTo(new Vec3(guardian.xo, guardian.yo, guardian.zo));
    }

    private static double locomotionSpeed(NullGuardianEntity guardian) {
        double speed = speed(guardian);
        if (speed < 0.01) {
            return 1.0;
        }
        return Math.max(0.7, Math.min(1.8, speed / FLY_CLIP_SPEED));
    }

    private PlayState movementAnimation(AnimationState<NullGuardianEntity> state) {
        return state.setAndContinue(speed(this) < 0.02 ? IDLE : FLY);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    private final class DelayedMeleeAttackGoal extends MeleeAttackGoal {
        private DelayedMeleeAttackGoal() {
            super(NullGuardianEntity.this, 1.0, false);
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {
            // the bump starts here; the damage lands after the wind-up (tickAttack)
            if (distToTargetSqr <= getAttackReachSqr(target)) {
                startBump(target);
            }
        }

        @Override
        public boolean canUse() {
            return beamTicks <= 0 && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return beamTicks <= 0 && super.canContinueToUse();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("beam_ticks", this.beamTicks);
        tag.putInt("beam_cooldown", this.beamCooldown);
        if (this.patrolOrigin != null) {
            tag.putLong("patrol_origin", this.patrolOrigin.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.beamTicks = tag.getInt("beam_ticks");
        this.beamCooldown = tag.getInt("beam_cooldown");
        this.patrolOrigin =
                tag.contains("patrol_origin") ? BlockPos.of(tag.getLong("patrol_origin")) : null;
        if (this.patrolOrigin != null) {
            restrictTo(this.patrolOrigin, 16);
        }
        setNoGravity(true);
    }
}
