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
package io.github.realyusufismail.bentenmod.entity.rustbucket;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;

/**
 * The front or rear box of a {@link RustbucketEntity}. It is solid, and passes hits and clicks on
 * to the vehicle. It is never saved, and does nothing once the vehicle is gone.
 */
public final class RustbucketPartEntity extends Entity {
    private static final EntityDataAccessor<Integer> VEHICLE =
            SynchedEntityData.defineId(RustbucketPartEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BOX =
            SynchedEntityData.defineId(RustbucketPartEntity.class, EntityDataSerializers.INT);

    public RustbucketPartEntity(EntityType<? extends RustbucketPartEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        this.blocksBuilding = true;
    }

    void attach(RustbucketEntity vehicle, int box) {
        this.entityData.set(VEHICLE, vehicle.getId());
        this.entityData.set(BOX, box);
        follow(vehicle);
    }

    @Nullable
    public RustbucketEntity vehicle() {
        return level().getEntity(this.entityData.get(VEHICLE)) instanceof RustbucketEntity vehicle
                && !vehicle.isRemoved() ? vehicle : null;
    }

    /** Which of {@link RustbucketBoxes} this is. */
    public int box() {
        return this.entityData.get(BOX);
    }

    void follow(RustbucketEntity vehicle) {
        setPos(RustbucketBoxes.centre(vehicle.position(), vehicle.getYRot(), box()));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(VEHICLE, 0);
        this.entityData.define(BOX, RustbucketBoxes.FRONT);
    }

    // none of the vanilla entity tick: no water, fire, portals or void for a box
    @Override
    public void tick() {
        RustbucketEntity vehicle = vehicle();
        if (!level().isClientSide && (vehicle == null || vehicle.part(box()) != this)) {
            discard();
            return;
        }
        if (vehicle != null) {
            follow(vehicle);
        }
    }

    /** Clients work the position out for themselves in {@link #tick}, without the network lag. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps,
            boolean teleport) {}

    @Override
    public boolean isPickable() {
        RustbucketEntity vehicle = vehicle();
        return vehicle != null && !vehicle.carriesLocalPlayer();
    }

    /** So that riders are no more in each other's way with it than with the vehicle. */
    @Override
    public Entity getRootVehicle() {
        RustbucketEntity vehicle = vehicle();
        return vehicle == null ? this : vehicle.getRootVehicle();
    }

    @Override
    public boolean canBeCollidedWith() {
        return vehicle() != null;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        RustbucketEntity vehicle = vehicle();
        return vehicle != null && vehicle.skipAttackInteraction(attacker);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        RustbucketEntity vehicle = vehicle();
        return vehicle != null && vehicle.hurt(source, amount);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        RustbucketEntity vehicle = vehicle();
        return vehicle == null ? InteractionResult.PASS : vehicle.interact(player, hand);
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
