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

import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.entity.SixSixMissileEntity;
import io.github.realyusufismail.bentenmod.entity.part.HitboxPartEntity;
import io.github.realyusufismail.bentenmod.entity.part.PartSearch;
import io.github.realyusufismail.bentenmod.omnitrix.PowerTargets;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The missile from a {@link RustbucketEntity}'s pod: SixSix's in looks and flight. Whom it may hurt
 * is the beam's rule, judged for the player who fired it at the moment it is asked, wherever he has
 * got to since. It stops at the edge of the loaded world, and changes no block.
 */
public final class RustbucketMissileEntity extends SixSixMissileEntity {
    private static final float DAMAGE = 14.0F;
    private static final double BLAST_RADIUS = 3.0;
    private static final double SPEED = 1.2;
    /** Less, and it flies past somebody walking across and circles until it is spent. */
    private static final double TURN = 0.35;
    private static final int MAX_AGE_TICKS = 40;
    /** How long past its flight one may still turn up, having been saved or left unticked. */
    private static final int STALE_TICKS = 20;
    /** How far outside an entity's box a projectile meets it. */
    private static final double HIT_MARGIN = 0.3;
    private static final double BACK_OFF = 0.1;

    @Nullable
    private UUID firerId;
    /** For when he has logged out, and can't be looked up. */
    @Nullable
    private ServerPlayer firer;
    @Nullable
    private UUID vehicleId;
    private long firedAt;
    @Nullable
    private LivingEntity target;
    /** Where on its target it steers, from the target's position. */
    private Vec3 aimOffset = Vec3.ZERO;

    public RustbucketMissileEntity(EntityType<? extends RustbucketMissileEntity> type,
            Level level) {
        super(type, level);
    }

    RustbucketMissileEntity(ServerPlayer firer, RustbucketEntity vehicle, Vec3 from) {
        this(EntityTypesInit.RUSTBUCKET_MISSILE.get(), vehicle.level());
        setPos(from);
        setOwner(firer);
        this.firerId = firer.getUUID();
        this.firer = firer;
        this.vehicleId = vehicle.getUUID();
        this.firedAt = vehicle.level().getGameTime();
    }

    void home(LivingEntity target, Vec3 at) {
        this.target = target;
        this.aimOffset = at.subtract(target.position());
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            // or a portal or a gateway would take it, and a gateway loads where it sends to
            setPortalCooldown();
            double step = SPEED + 1.0;
            if (level().getGameTime() - this.firedAt > MAX_AGE_TICKS + STALE_TICKS
                    || !RustbucketEdges.isLoaded(level(),
                            getBoundingBox().inflate(step, 0.0, step))) {
                discard();
                return;
            }
        }
        super.tick();
    }

    @Override
    protected float damage() {
        return DAMAGE;
    }

    @Override
    protected double blastRadius() {
        return BLAST_RADIUS;
    }

    @Override
    protected double speed() {
        return SPEED;
    }

    @Override
    protected double turn() {
        return TURN;
    }

    @Override
    protected int maxAge() {
        return MAX_AGE_TICKS;
    }

    @Nullable
    @Override
    protected Vec3 homingPoint() {
        if (this.target == null || !this.target.isAlive() || this.target.level() != level()
                || !isVictim(this.target)) {
            return null;
        }
        return this.target.position().add(this.aimOffset);
    }

    /** The one who fired, as he is now: respawned, in another dimension or logged out. */
    @Nullable
    private ServerPlayer firer() {
        if (this.firerId == null) {
            return null;
        }
        ServerPlayer online = getServer().getPlayerList().getPlayer(this.firerId);
        if (online != null) {
            return online;
        }
        return getOwner() instanceof ServerPlayer here ? here : this.firer;
    }

    /** With nobody to judge it for, as one loaded after he left has, it hurts nobody. */
    @Override
    protected boolean isVictim(LivingEntity entity) {
        ServerPlayer player = firer();
        return player != null && this.vehicleId != null
                && RustbucketWeapons.isTarget(player, this.vehicleId, entity);
    }

    @Override
    protected boolean reaches(PartSearch.Reached reached) {
        Vec3 near = PowerTargets.nearest(reached.box().deflate(0.01), position());
        return near.distanceToSqr(position()) <= BLAST_RADIUS * BLAST_RADIUS
                && (RustbucketWeapons.isClear(this, position(), near)
                        || RustbucketWeapons.isClear(this, position(), reached.centre()));
    }

    @Override
    protected DamageSource blastSource() {
        return RustbucketWeapons.source(this, firer());
    }

    @Override
    protected void strike(LivingEntity victim) {
        PowerTargets.hit(victim, blastSource(), DAMAGE);
    }

    /** It flies through its own vehicle, and through anyone it may not hurt. */
    @Override
    protected boolean canHitEntity(Entity entity) {
        if (!super.canHitEntity(entity)) {
            return false;
        }
        if (level().isClientSide) {
            return true;
        }
        Entity of = entity instanceof RustbucketPartEntity part ? part.vehicle() : entity;
        if (of != null && of.getUUID().equals(this.vehicleId)) {
            return false;
        }
        LivingEntity living = HitboxPartEntity.livingBehind(entity);
        return living == null || isVictim(living);
    }

    @Override
    protected void onHit(HitResult result) {
        if (!level().isClientSide) {
            setPos(impact(result));
        }
        super.onHit(result);
    }

    /** Where it goes off, which is where it met what it hit rather than where the tick began. */
    private Vec3 impact(HitResult result) {
        if (result instanceof EntityHitResult hit) {
            return hit.getEntity()
                .getBoundingBox()
                .inflate(HIT_MARGIN)
                .clip(position(), position().add(getDeltaMovement()))
                .orElse(position());
        }
        // just short of the face, or every way out of the blast would start inside the block
        return result.getLocation().subtract(getDeltaMovement().normalize().scale(BACK_OFF));
    }

    /** No bell rung, leaf tipped or pot broken: the block it meets is told nothing. */
    @Override
    protected void onHitBlock(BlockHitResult hit) {}

    /** It trips no wire and presses no plate as it passes. */
    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.vehicleId != null) {
            tag.putUUID("Vehicle", this.vehicleId);
        }
        tag.putLong("FiredAt", this.firedAt);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.firerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.vehicleId = tag.hasUUID("Vehicle") ? tag.getUUID("Vehicle") : null;
        this.firedAt = tag.getLong("FiredAt");
    }
}
