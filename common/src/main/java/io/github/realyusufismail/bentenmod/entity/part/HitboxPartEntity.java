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
package io.github.realyusufismail.bentenmod.entity.part;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;

/**
 * One invisible box of a {@link PartedMob}. It can be aimed at and hit, and passes what hits it on
 * to its owner. It is never saved, and removes itself once the owner is gone.
 */
public final class HitboxPartEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(HitboxPartEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> INDEX =
            SynchedEntityData.defineId(HitboxPartEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> WIDTH =
            SynchedEntityData.defineId(HitboxPartEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT =
            SynchedEntityData.defineId(HitboxPartEntity.class, EntityDataSerializers.FLOAT);

    public HitboxPartEntity(EntityType<? extends HitboxPartEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** The living thing behind a hit: the entity itself, the owner of a part, or null. */
    @Nullable
    public static LivingEntity livingBehind(Entity hit) {
        if (hit instanceof HitboxPartEntity part) {
            return part.owner();
        }
        return hit instanceof LivingEntity living ? living : null;
    }

    void attach(LivingEntity owner, int index) {
        this.entityData.set(OWNER, owner.getId());
        this.entityData.set(INDEX, index);
    }

    @Nullable
    public LivingEntity owner() {
        return level().getEntity(this.entityData.get(OWNER)) instanceof LivingEntity living
                && living instanceof PartedMob ? living : null;
    }

    public int index() {
        return this.entityData.get(INDEX);
    }

    void follow(PartBox box) {
        this.entityData.set(WIDTH, box.width());
        this.entityData.set(HEIGHT, box.height());
        setPos(box.bottom().x, box.bottom().y, box.bottom().z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(OWNER, 0);
        this.entityData.define(INDEX, 0);
        this.entityData.define(WIDTH, 0.5F);
        this.entityData.define(HEIGHT, 0.5F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (WIDTH.equals(key) || HEIGHT.equals(key)) {
            refreshDimensions();
        }
        super.onSyncedDataUpdated(key);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(this.entityData.get(WIDTH), this.entityData.get(HEIGHT));
    }

    // none of the vanilla entity tick: no water, fire, portals or void for a box
    @Override
    public void tick() {
        LivingEntity owner = owner();
        if (!level().isClientSide && (owner == null || !owner.isAlive()
                || ((PartedMob) owner).parts().get(index()) != this)) {
            discard();
            return;
        }
        if (owner != null && index() < ((PartedMob) owner).partCount()) {
            follow(((PartedMob) owner).partBox(index()));
        }
    }

    /** Clients work the position out for themselves in {@link #tick}, without the network lag. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps,
            boolean teleport) {}

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        LivingEntity owner = owner();
        if (attacker instanceof Player player && owner != null) {
            ((PartedMob) owner).parts().swing(player, index());
        }
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        LivingEntity owner = owner();
        if (level().isClientSide || owner == null || source.getEntity() == owner) {
            return false;
        }
        return ((PartedMob) owner).hurtPart(index(), source, amount);
    }

    /** A burning arrow sets the mob alight, not the box. */
    @Override
    public void setSecondsOnFire(int seconds) {
        LivingEntity owner = owner();
        if (owner != null) {
            owner.setSecondsOnFire(seconds);
        }
    }

    @Override
    public void push(double x, double y, double z) {}

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
