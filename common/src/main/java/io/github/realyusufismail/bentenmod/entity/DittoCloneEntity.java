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
import io.github.realyusufismail.bentenmod.entity.animation.LocomotionController;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.UUID;

/**
 * A short-lived copy of Ditto, spawned by the {@code bentenmod:ditto_split} power. Hostile mobs
 * near it that are idle or hunting its owner switch to the clone, and it punches weakly. It is
 * never saved and expires after {@link #LIFETIME_TICKS}.
 */
public class DittoCloneEntity extends PathfinderMob implements GeoEntity, OwnableEntity {
    /** How long a clone lives: 15 seconds. */
    public static final int LIFETIME_TICKS = 300;
    private static final double TAUNT_RANGE = 16.0;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.ditto.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.ditto.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.ditto.run");
    private static final RawAnimation ATTACK =
            RawAnimation.begin().thenPlay("animation.ditto.attack");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerId;
    /** Game time at which the clone expires; -1 until it first ticks on a server. */
    private long expiresAt = -1;

    public DittoCloneEntity(EntityType<? extends DittoCloneEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 10)
            .add(Attributes.MOVEMENT_SPEED, 0.32)
            .add(Attributes.ATTACK_DAMAGE, 1.0)
            .add(Attributes.FOLLOW_RANGE, 24);
    }

    public void setOwner(UUID ownerId) {
        this.ownerId = ownerId;
    }

    @Override
    public UUID getOwnerUUID() {
        return this.ownerId;
    }

    /** Ticks left, from the level's game time; the full lifetime before the first tick. */
    public int remainingTicks() {
        if (this.expiresAt < 0) {
            return LIFETIME_TICKS;
        }
        return (int) Math.max(0, this.expiresAt - this.level().getGameTime());
    }

    /** Lets tests and effects shorten the clone's remaining life. */
    public void setRemainingTicks(int ticks) {
        this.expiresAt = this.level().getGameTime() + ticks;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, true));
        this.goalSelector.addGoal(2, new StayNearOwnerGoal());
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        long now = this.level().getGameTime();
        if (this.expiresAt < 0) {
            this.expiresAt = now + LIFETIME_TICKS;
        }
        if (now >= this.expiresAt) {
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.6, getZ(), 12,
                        0.25, 0.4, 0.25, 0.02);
            }
            discard();
            return;
        }
        if (this.tickCount % 10 == 0) {
            taunt();
            pickTarget();
        }
    }

    /** The clone only fights mobs that are already after its owner or a clone. */
    private void pickTarget() {
        if (getTarget() != null && getTarget().isAlive()) {
            return;
        }
        for (Mob mob : this.level()
            .getEntitiesOfClass(Mob.class, getBoundingBox().inflate(TAUNT_RANGE),
                    other -> other instanceof Enemy && other.isAlive()
                            && !(other instanceof DittoCloneEntity) && other.getTarget() != null
                            && isOwnerSide(other.getTarget()))) {
            setTarget(mob);
            return;
        }
    }

    private boolean isOwnerSide(net.minecraft.world.entity.LivingEntity entity) {
        return this.ownerId != null && (this.ownerId.equals(entity.getUUID())
                || entity instanceof DittoCloneEntity clone && this.ownerId.equals(clone.ownerId));
    }

    /** Hostile mobs already after the owner or a clone go after this clone instead. */
    private void taunt() {
        for (Mob mob : this.level()
            .getEntitiesOfClass(Mob.class, getBoundingBox().inflate(TAUNT_RANGE),
                    other -> other instanceof Enemy && other.isAlive()
                            && !(other instanceof DittoCloneEntity))) {
            var target = mob.getTarget();
            if (target != null && isOwnerSide(target)) {
                mob.setTarget(this);
            }
        }
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        if (super.isAlliedTo(other)) {
            return true;
        }
        if (this.ownerId == null) {
            return false;
        }
        return this.ownerId.equals(other.getUUID())
                || (other instanceof DittoCloneEntity clone && this.ownerId.equals(clone.ownerId));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            triggerAnim("action", "attack");
        }
        return hit;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("RemainingTicks", remainingTicks());
        if (this.ownerId != null) {
            tag.putUUID("Owner", this.ownerId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.expiresAt = tag.contains("RemainingTicks")
                ? this.level().getGameTime() + tag.getInt("RemainingTicks")
                : -1;
        this.ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new LocomotionController<>(this, "movement", 3, IDLE,
                LocomotionController.Gait.onFoot(WALK, 0.216),
                LocomotionController.Gait.onFoot(RUN, 0.3)));
        controllers
            .add(new ActionController<>(this, "action", 2).triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /** Keeps the clone within a few blocks of its owner when it has nothing to fight. */
    private final class StayNearOwnerGoal extends Goal {
        private int repathDelay;

        private StayNearOwnerGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private Player owner() {
            return ownerId == null ? null : level().getPlayerByUUID(ownerId);
        }

        @Override
        public boolean canUse() {
            Player owner = owner();
            return owner != null && getTarget() == null && distanceToSqr(owner) > 36.0;
        }

        @Override
        public boolean canContinueToUse() {
            Player owner = owner();
            return owner != null && getTarget() == null && distanceToSqr(owner) > 9.0;
        }

        @Override
        public void tick() {
            Player owner = owner();
            if (owner != null && this.repathDelay-- <= 0) {
                getNavigation().moveTo(owner, 1.2);
                this.repathDelay = 10;
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
