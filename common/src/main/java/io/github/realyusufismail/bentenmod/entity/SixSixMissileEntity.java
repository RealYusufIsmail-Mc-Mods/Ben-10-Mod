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
import io.github.realyusufismail.bentenmod.entity.part.HitboxPartEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * One of SixSix's missiles. It leaves the rack wide, then turns toward its target, but only so far
 * each tick: running across its path shakes it off. The blast hurts, and never breaks blocks.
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
        shoot(heading.x, heading.y, heading.z, (float) SPEED, 0.0F);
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
        if (!this.level().isClientSide && !isRemoved() && this.tickCount >= MAX_AGE_TICKS) {
            explode();
        }
    }

    private void steer() {
        Vec3 heading = getDeltaMovement().normalize();
        if (this.tickCount > BOOST_TICKS && this.target != null && this.target.isAlive()
                && this.target.level() == this.level()) {
            Vec3 wanted = this.target.getBoundingBox().getCenter().subtract(position()).normalize();
            heading = heading.scale(1.0 - TURN).add(wanted.scale(TURN)).normalize();
        }
        setDeltaMovement(heading.scale(SPEED));
        this.hasImpulse = true;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && !entity.is(getOwner());
    }

    // the blast only searches for the living, so a direct hit on a hit box is passed on here
    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!this.level().isClientSide && hit.getEntity() instanceof HitboxPartEntity part) {
            LivingEntity owner = getOwner() instanceof LivingEntity living ? living : null;
            part.hurt(damageSources().mobProjectile(this, owner), DAMAGE);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            explode();
        }
    }

    /** Whether no block stands between the blast and the victim. */
    private boolean isExposed(LivingEntity victim) {
        return this.level()
            .clip(new ClipContext(position(), victim.getBoundingBox().getCenter(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
            .getType() == HitResult.Type.MISS;
    }

    /** Hurts everything close by except the shooter, once. */
    private void explode() {
        LivingEntity owner = getOwner() instanceof LivingEntity living ? living : null;
        for (LivingEntity victim : this.level()
            .getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(BLAST_RADIUS),
                    e -> e.isAlive() && !e.is(owner) && isExposed(e))) {
            victim.hurt(damageSources().mobProjectile(this, owner), DAMAGE);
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
