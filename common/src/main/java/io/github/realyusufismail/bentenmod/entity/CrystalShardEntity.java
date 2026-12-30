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
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixPowerService;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A shard of Diamondhead's own crystal. It flies fast and nearly flat, and shatters on impact. */
public class CrystalShardEntity extends ThrowableProjectile implements GeoEntity {
    public static final float DAMAGE = 10.0F;
    private static final RawAnimation SPIN =
            RawAnimation.begin().thenLoop("animation.crystal_shard.idle");
    private static final int MAX_AGE_TICKS = 60;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public CrystalShardEntity(EntityType<? extends CrystalShardEntity> type, Level level) {
        super(type, level);
    }

    public CrystalShardEntity(LivingEntity owner, Vec3 from) {
        super(EntityTypesInit.CRYSTAL_SHARD.get(), from.x, from.y, from.z, owner.level());
        setOwner(owner);
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected float getGravity() {
        return 0.012F;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount > MAX_AGE_TICKS) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        Entity owner = getOwner();
        if (owner == null || entity.is(owner) || !super.canHitEntity(entity)) {
            return false;
        }
        return !(owner instanceof ServerPlayer player
                && OmnitrixPowerService.protects(player, entity));
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide
                && HitboxPartEntity.livingBehind(result.getEntity()) != null) {
            LivingEntity owner = getOwner() instanceof LivingEntity living ? living : null;
            result.getEntity().hurt(damageSources().mobProjectile(this, owner), DAMAGE);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level() instanceof ServerLevel server) {
            Vec3 at = result.getLocation();
            server.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK,
                            Blocks.EMERALD_BLOCK.defaultBlockState()),
                    at.x, at.y, at.z, 12, 0.1, 0.1, 0.1, 0.12);
            playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.9F,
                    1.2F + this.random.nextFloat() * 0.3F);
            discard();
        }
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
