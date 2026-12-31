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
import io.github.realyusufismail.bentenmod.entity.part.PartSearch;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * One of SixSix's missiles. It leaves the rack wide, then turns toward its target, but only so far
 * each tick: running across its path shakes it off. The blast hurts, and never breaks blocks. A
 * missile of another kind overrides how hard, how far and how fast, whom and as what.
 */
public class SixSixMissileEntity extends ThrowableProjectile implements GeoEntity {
    private static final RawAnimation SPIN =
            RawAnimation.begin().thenLoop("animation.sixsix_missile.idle");
    private static final float DAMAGE = 6.0F;
    private static final double BLAST_RADIUS = 1.8;
    private static final double SPEED = 0.8;
    /** Ticks it flies straight before it starts to turn. */
    private static final int BOOST_TICKS = 3;
    /** How much of its heading it can swap for the target's direction in one tick. */
    private static final double TURN = 0.11;
    private static final int MAX_AGE_TICKS = 60;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private LivingEntity target;

    public SixSixMissileEntity(EntityType<? extends SixSixMissileEntity> type, Level level) {
        super(type, level);
    }

    public SixSixMissileEntity(LivingEntity owner, Vec3 from, LivingEntity target) {
        super(EntityTypesInit.SIXSIX_MISSILE.get(), from.x, from.y, from.z, owner.level());
        setOwner(owner);
        this.target = target;
    }

    public void launch(Vec3 heading) {
        shoot(heading.x, heading.y, heading.z, (float) speed(), 0.0F);
    }

    protected float damage() {
        return DAMAGE;
    }

    protected double blastRadius() {
        return BLAST_RADIUS;
    }

    protected double speed() {
        return SPEED;
    }

    protected double turn() {
        return TURN;
    }

    protected int maxAge() {
        return MAX_AGE_TICKS;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        if (this.level().isClientSide) {
            this.level()
                .addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.15, getZ(), 0.0, 0.0, 0.0);
        } else {
            steer();
        }
        super.tick();
        if (!this.level().isClientSide && !isRemoved() && this.tickCount >= maxAge()) {
            explode();
        }
    }

    private void steer() {
        Vec3 heading = getDeltaMovement().normalize();
        Vec3 point = this.tickCount > BOOST_TICKS ? homingPoint() : null;
        if (point != null) {
            Vec3 wanted = point.subtract(position()).normalize();
            heading = heading.scale(1.0 - turn()).add(wanted.scale(turn())).normalize();
        }
        setDeltaMovement(heading.scale(speed()));
        this.hasImpulse = true;
    }

    /** What it turns toward, or null to fly straight on. */
    @Nullable
    protected Vec3 homingPoint() {
        return this.target != null && this.target.isAlive() && this.target.level() == this.level()
                ? this.target.getBoundingBox().getCenter()
                : null;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && !entity.is(getOwner());
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            explode();
        }
    }

    /** Whether no block stands between the blast and the victim. */
    private boolean isExposed(Vec3 victim) {
        return this.level()
            .clip(new ClipContext(position(), victim, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this))
            .getType() == HitResult.Type.MISS;
    }

    @Nullable
    private LivingEntity shooter() {
        return getOwner() instanceof LivingEntity living ? living : null;
    }

    /** Whom the blast may hurt. */
    protected boolean isVictim(LivingEntity entity) {
        return entity.isAlive() && !entity.is(shooter());
    }

    /** Whether the blast gets to this box of a victim, one inside the square around it. */
    protected boolean reaches(PartSearch.Reached reached) {
        return isExposed(reached.centre());
    }

    protected DamageSource blastSource() {
        return damageSources().mobProjectile(this, shooter());
    }

    protected void strike(LivingEntity victim) {
        victim.hurt(blastSource(), damage());
    }

    /** Hurts everything close by that it may, once. */
    private void explode() {
        for (var reached : PartSearch.living(this.level(), getBoundingBox().inflate(blastRadius()),
                this::isVictim, this::reaches)) {
            strike(reached.target());
        }
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0.0, 0.0, 0.0,
                    0.0);
            server.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2,
                    0.05);
        }
        playSound(SoundEvents.GENERIC_EXPLODE, 0.7F, 1.5F);
        discard();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers
            .add(new AnimationController<>(this, "spin", 0, state -> state.setAndContinue(SPIN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
