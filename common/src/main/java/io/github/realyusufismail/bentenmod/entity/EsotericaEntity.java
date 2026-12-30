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
import java.util.EnumSet;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A cultist of Diagon. It throws bolts of dark energy, stabs with a dagger up close, and steps out
 * of the world to come back behind whoever goes for it.
 */
public class EsotericaEntity extends Monster implements GeoEntity, RiftMob {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.esoterica.idle");
    private static final RawAnimation WALK =
            RawAnimation.begin().thenLoop("animation.esoterica.walk");
    private static final RawAnimation BOLT =
            RawAnimation.begin().thenPlay("animation.esoterica.bolt");
    private static final RawAnimation DAGGER =
            RawAnimation.begin().thenPlay("animation.esoterica.dagger");
    private static final RawAnimation DEATH =
            RawAnimation.begin().thenPlayAndHold("animation.esoterica.death");
    private static final int DEATH_TICKS = 30;

    /** Blocks per tick the walk clip was authored for. */
    private static final double WALK_CLIP_SPEED = 0.13;
    private static final double DAGGER_START_RANGE = 2.0;
    private static final double STRIKE_REACH_FACTOR = 2.5;
    private static final double BOLT_RANGE = 16.0;
    private static final int BOLT_COOLDOWN_TICKS = 40;
    public static final int FADE_TICKS = 12;
    /** How long before it reappears the sound at its destination plays. */
    private static final int WARNING_TICKS = 8;
    public static final int DODGE_COOLDOWN_TICKS = 80;
    private static final double[] BEHIND_DISTANCES = {2.5, 3.0, 2.0};
    private static final float[] BEHIND_ANGLES = {0.0F, 25.0F, -25.0F};

    /** Lengths match the clips from tools/alien-gen/export_creatures.py. */
    public enum AttackKind {
        NONE(0, 0),
        BOLT(16, 10),
        DAGGER(10, 10);

        public final int windUpTicks;
        public final int recoveryTicks;

        AttackKind(int windUpTicks, int recoveryTicks) {
            this.windUpTicks = windUpTicks;
            this.recoveryTicks = recoveryTicks;
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int fightId;
    private AttackKind attackKind = AttackKind.NONE;
    private int attackTicks;
    private int boltCooldown = 20;
    private int dodgeCooldown;
    private int fadeTicks;
    @Nullable
    private Vec3 destination;
    @Nullable
    private LivingEntity dodged;

    public EsotericaEntity(EntityType<? extends EsotericaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 30.0)
            .add(Attributes.MOVEMENT_SPEED, 0.25)
            .add(Attributes.ATTACK_DAMAGE, 4.0)
            .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new CultistAttackGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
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
        if (this.level().isClientSide || isDeadOrDying()) {
            return;
        }
        if (this.boltCooldown > 0) {
            this.boltCooldown--;
        }
        if (this.dodgeCooldown > 0) {
            this.dodgeCooldown--;
        }
        if (isFaded()) {
            tickFade();
            return;
        }
        watchForProjectiles();
        tickAttack();
    }

    // ------------------------------------------------------------------ attacks

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
    }

    public boolean startBolt(LivingEntity target) {
        return startAttack(AttackKind.BOLT, target);
    }

    public boolean startDagger(LivingEntity target) {
        return startAttack(AttackKind.DAGGER, target);
    }

    private boolean startAttack(AttackKind kind, LivingEntity target) {
        if (this.level().isClientSide || isAttacking() || isFaded() || target == null
                || !target.isAlive() || !canAttack(target)) {
            return false;
        }
        setTarget(target);
        this.attackKind = kind;
        this.attackTicks = 0;
        getNavigation().stop();
        triggerAnim("attack", kind.name().toLowerCase(Locale.ROOT));
        return true;
    }

    private void tickAttack() {
        if (!isAttacking()) {
            return;
        }
        LivingEntity target = getTarget();
        this.attackTicks++;
        getNavigation().stop();
        if (target != null) {
            getLookControl().setLookAt(target, 40.0F, 40.0F);
        }
        if (this.attackTicks == this.attackKind.windUpTicks && target != null && target.isAlive()) {
            if (this.attackKind == AttackKind.BOLT) {
                throwBolt(target);
            } else {
                stab(target);
            }
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            this.attackKind = AttackKind.NONE;
        }
    }

    private void throwBolt(LivingEntity target) {
        this.boltCooldown = BOLT_COOLDOWN_TICKS;
        EsotericBoltEntity bolt = new EsotericBoltEntity(this.level(), this);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(bolt.position());
        bolt.shoot(aim.x, aim.y, aim.z, EsotericBoltEntity.SPEED, 0.0F);
        this.level().addFreshEntity(bolt);
        playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 0.8F);
    }

    private void stab(LivingEntity target) {
        double reach = getBbWidth() * 2.0F * getBbWidth() * 2.0F + target.getBbWidth();
        if (distanceToSqr(target) <= reach * STRIKE_REACH_FACTOR) {
            doHurtTarget(target);
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.3F);
        }
    }

    // ------------------------------------------------------------------ the dodge

    public boolean isFaded() {
        return this.fadeTicks > 0;
    }

    /** Where it will reappear, or null while it is not fading. */
    @Nullable
    public Vec3 getDodgeDestination() {
        return this.destination;
    }

    /** Fades out to come back behind the attacker, if it is ready and there is room there. */
    public boolean tryDodge(LivingEntity attacker) {
        if (this.level().isClientSide || isFaded() || this.dodgeCooldown > 0 || isDeadOrDying()
                || attacker == this || attacker instanceof RiftMob) {
            return false;
        }
        Vec3 spot = spotBehind(attacker);
        if (spot == null) {
            return false;
        }
        this.destination = spot;
        this.dodged = attacker;
        this.fadeTicks = 1;
        this.dodgeCooldown = DODGE_COOLDOWN_TICKS;
        this.attackKind = AttackKind.NONE;
        getNavigation().stop();
        portalParticles(position());
        setInvisible(true);
        return true;
    }

    private void tickFade() {
        setInvisible(true);
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        int elapsed = this.fadeTicks++;
        if (elapsed == FADE_TICKS - WARNING_TICKS) {
            this.level()
                .playSound(null, this.destination.x, this.destination.y, this.destination.z,
                        SoundEvents.ENDERMAN_TELEPORT, getSoundSource(), 1.0F, 0.7F);
            portalParticles(this.destination);
        }
        if (elapsed >= FADE_TICKS) {
            reappear();
        }
    }

    private void reappear() {
        // someone may have built there since
        if (fits(this.destination)) {
            teleportTo(this.destination.x, this.destination.y, this.destination.z);
        }
        if (this.dodged != null && this.dodged.isAlive()) {
            Vec3 to = this.dodged.position().subtract(position());
            float yaw = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0F;
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
        }
        this.fadeTicks = 0;
        this.destination = null;
        this.dodged = null;
        setInvisible(hasEffect(MobEffects.INVISIBILITY));
        portalParticles(position());
    }

    private void portalParticles(Vec3 at) {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.0, at.z, 30, 0.25, 0.6,
                    0.25, 0.02);
        }
    }

    @Nullable
    private Vec3 spotBehind(LivingEntity attacker) {
        float back = attacker.getYHeadRot() + 180.0F;
        Vec3 eyes = attacker.getEyePosition();
        for (double distance : BEHIND_DISTANCES) {
            for (float angle : BEHIND_ANGLES) {
                Vec3 flat = attacker.position()
                    .add(Vec3.directionFromRotation(0.0F, back + angle).scale(distance));
                for (int step : new int[] {0, 1, -1}) {
                    Vec3 spot = new Vec3(flat.x, Math.floor(attacker.getY() + 0.01) + step, flat.z);
                    if (fits(spot) && this.level()
                        .clip(new ClipContext(spot.add(0.0, getEyeHeight(), 0.0), eyes,
                                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                        .getType() == HitResult.Type.MISS) {
                        return spot;
                    }
                }
            }
        }
        return null;
    }

    /** Solid ground underneath, nothing in the way and dry. */
    private boolean fits(Vec3 spot) {
        BlockPos ground = BlockPos.containing(spot.x, spot.y - 0.5, spot.z);
        AABB box = getDimensions(getPose()).makeBoundingBox(spot);
        return this.level().getBlockState(ground).isFaceSturdy(this.level(), ground, Direction.UP)
                && this.level().noCollision(this, box) && !this.level().containsAnyLiquid(box);
    }

    private void watchForProjectiles() {
        if (this.dodgeCooldown > 0) {
            return;
        }
        for (Projectile projectile : this.level()
            .getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(4.0))) {
            Vec3 motion = projectile.getDeltaMovement();
            if (motion.lengthSqr() > 0.04 && projectile.getOwner() instanceof LivingEntity shooter
                    && getBoundingBox().inflate(0.4)
                        .clip(projectile.position(), projectile.position().add(motion.scale(6.0)))
                        .isPresent()
                    && tryDodge(shooter)) {
                return;
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof RiftMob
                || isFaded() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof LivingEntity attacker) {
            tryDodge(attacker);
        }
        return hurt;
    }

    @Override
    public boolean isPickable() {
        return super.isPickable() && !isDeadOrDying() && !isInvisible();
    }

    @Override
    public boolean isPushable() {
        return super.isPushable() && !isInvisible();
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new LocomotionController<>(this, "move", 5, IDLE,
                Gait.onFoot(WALK, WALK_CLIP_SPEED)));
        controllers.add(new ActionController<>(this, "attack", 2).triggerableAnim("bolt", BOLT)
            .triggerableAnim("dagger", DAGGER));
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
        // saved mid-fade, it comes back visible where it was
        setInvisible(false);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.EVOKER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.EVOKER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.EVOKER_DEATH;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    private final class CultistAttackGoal extends Goal {
        private CultistAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && canAttack(target);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null || isAttacking() || isFaded()) {
                return;
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distance = distanceTo(target);
            boolean sees = hasLineOfSight(target);
            if (sees && distance <= DAGGER_START_RANGE) {
                startDagger(target);
            } else if (sees && distance <= BOLT_RANGE && boltCooldown == 0) {
                startBolt(target);
            } else if (!sees || distance > 9.0 || distance < 3.5) {
                getNavigation().moveTo(target, 1.0);
            } else {
                getNavigation().stop();
            }
        }
    }
}
