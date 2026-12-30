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

import io.github.realyusufismail.bentenmod.entity.animation.DeathCollapse;
import io.github.realyusufismail.bentenmod.entity.animation.EntityLoopController;
import io.github.realyusufismail.bentenmod.rift.RiftMob;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Diagon's heart on its shrine. It never moves or fights; while it beats, the boss can draw on it.
 */
public class HeartShrineEntity extends Mob implements GeoEntity, RiftMob {
    private static final RawAnimation BEAT =
            RawAnimation.begin().thenLoop("animation.heart_shrine.idle");
    private static final RawAnimation FRANTIC =
            RawAnimation.begin().thenLoop("animation.heart_shrine.frantic");
    private static final RawAnimation DEATH =
            RawAnimation.begin().thenPlayAndHold("animation.heart_shrine.death");
    /** Length of the death clip, and the tick on which the heart bursts in it. */
    private static final int DEATH_TICKS = 30;
    private static final int BURST_TICK = 12;
    /** Ticks between heartbeats: the lengths of the two beat clips. */
    public static final int BEAT_TICKS = 30;
    public static final int FRANTIC_BEAT_TICKS = 18;
    private static final DustParticleOptions BLOOD =
            new DustParticleOptions(new Vector3f(0.75F, 0.02F, 0.05F), 2.0F);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int fightId;

    public HeartShrineEntity(EntityType<? extends HeartShrineEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 40.0)
            .add(Attributes.ARMOR, 6.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    /** True while the heart is alive. */
    public boolean isBeating() {
        return isAlive();
    }

    /** Below half health the heart races. */
    public boolean isFrantic() {
        return getHealth() < getMaxHealth() / 2.0F;
    }

    @Override
    public void tick() {
        if (RiftMob.removeIfStale(this)) {
            return;
        }
        super.tick();
        if (!this.level().isClientSide && isBeating()
                && this.tickCount % (isFrantic() ? FRANTIC_BEAT_TICKS : BEAT_TICKS) == 0) {
            playSound(SoundEvents.WARDEN_HEARTBEAT, 0.6F, isFrantic() ? 1.1F : 0.9F);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers
            .add(new EntityLoopController<>(this, "beat", 4, () -> isFrantic() ? FRANTIC : BEAT));
        controllers.add(DeathCollapse.controller(this, 2, DEATH));
    }

    @Override
    protected void tickDeath() {
        if (this.deathTime + 1 == BURST_TICK && this.level() instanceof ServerLevel level) {
            level.sendParticles(BLOOD, getX(), getY() + 1.8, getZ(), 80, 0.6, 0.5, 0.6, 0.2);
            playSound(SoundEvents.SLIME_BLOCK_BREAK, 2.0F, 0.6F);
        }
        DeathCollapse.tick(this, DEATH_TICKS);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !(source.getEntity() instanceof RiftMob) && super.hurt(source, amount);
    }

    // ------------------------------------------------------------------ immovable

    @Override
    public void move(MoverType type, Vec3 movement) {}

    @Override
    public void push(double x, double y, double z) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return isAlive();
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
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
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
