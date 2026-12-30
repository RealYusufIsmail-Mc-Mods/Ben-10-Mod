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
import io.github.realyusufismail.bentenmod.rift.RiftMob;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.joml.Vector3f;

/** A slow, straight bolt of dark red energy. It passes over the other rift mobs. */
public class EsotericBoltEntity extends ThrowableProjectile {
    public static final float DAMAGE = 5.0F;
    public static final float SPEED = 0.65F;
    private static final int LIFETIME_TICKS = 60;
    private static final DustParticleOptions TRAIL =
            new DustParticleOptions(new Vector3f(0.55F, 0.0F, 0.06F), 1.2F);

    public EsotericBoltEntity(EntityType<? extends EsotericBoltEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public EsotericBoltEntity(Level level, LivingEntity owner) {
        this(EntityTypesInit.ESOTERIC_BOLT.get(), level);
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.3, owner.getZ());
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        // drag would otherwise bring it to a stop short of its target
        var motion = getDeltaMovement();
        super.tick();
        setDeltaMovement(motion);
        if (level().isClientSide) {
            level().addParticle(TRAIL, getX(), getY() + 0.1, getZ(), 0, 0, 0);
        } else if (this.tickCount >= LIFETIME_TICKS) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(HitboxPartEntity.livingBehind(entity) instanceof RiftMob)
                && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level() instanceof ServerLevel level
                && HitboxPartEntity.livingBehind(hit.getEntity()) != null) {
            Entity owner = getOwner();
            hit.getEntity()
                .hurt(damageSources().mobProjectile(this,
                        owner instanceof LivingEntity living ? living : null), DAMAGE);
            burst(level);
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level() instanceof ServerLevel level) {
            burst(level);
        }
        discard();
    }

    private void burst(ServerLevel level) {
        level.sendParticles(TRAIL, getX(), getY(), getZ(), 12, 0.15, 0.15, 0.15, 0.04);
        level.playSound(null, blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE,
                0.4F, 0.6F);
    }
}
