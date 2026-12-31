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
import io.github.realyusufismail.bentenmod.entity.part.MobParts;
import io.github.realyusufismail.bentenmod.entity.part.PartBox;
import io.github.realyusufismail.bentenmod.entity.part.PartedMob;
import io.github.realyusufismail.bentenmod.rift.RiftMob;
import java.util.Locale;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * One of Diagon's tentacles. It bursts out of the floor, slams down along a strip it marks first,
 * and lies there for a moment, which is the time to hit it. Left alone it picks its own targets; a
 * boss takes over with {@link #setControlled}.
 */
public class DiagonTentacleEntity extends Mob implements GeoEntity, RiftMob, PartedMob, Enemy {
    public static final int EMERGE_TICKS = 20;
    public static final int EMERGE_SAFE_TICKS = 10;
    public static final int SLAM_WIND_UP_TICKS = 24;
    public static final int SLAM_IMPACT_TICK = 27;
    public static final int STUCK_TICKS = 40;
    public static final int RISE_TICKS = 14;
    public static final int SUBMERGE_TICKS = 20;
    public static final int DEATH_TICKS = 30;
    public static final float SLAM_DAMAGE = 12.0F;
    public static final float STUCK_DAMAGE_MULTIPLIER = 1.5F;
    public static final double STRIP_LENGTH = 8.5;
    public static final double STRIP_HALF_WIDTH = 1.0;
    public static final double JUMP_CLEARANCE = 1.2;
    public static final double SHAKE_RANGE = 16.0;

    private static final double AUTO_RANGE = 14.0;
    private static final int FIRST_SLAM_DELAY = 20;
    private static final int MIN_SLAM_PERIOD = 60;
    private static final int MAX_SLAM_PERIOD = 100;
    private static final float TURN_PER_TICK = 6.0F;
    private static final double KNOCK_UP = 0.75;
    private static final byte SLAM_EVENT = 100;
    private static final float[] PART_WIDTHS = {1.5F, 1.2F, 0.95F, 0.75F};
    private static final DustParticleOptions MARK =
            new DustParticleOptions(new Vector3f(0.62F, 1.0F, 0.23F), 1.4F);

    private static final RawAnimation EMERGE = hold("emerge");
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.diagon_tentacle.idle");
    private static final RawAnimation SLAM = hold("slam");
    private static final RawAnimation STUCK = hold("stuck");
    private static final RawAnimation RISE = hold("rise");
    private static final RawAnimation SUBMERGE = hold("submerge");
    private static final RawAnimation DEATH = hold("death");

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(DiagonTentacleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SLAM_YAW =
            SynchedEntityData.defineId(DiagonTentacleEntity.class, EntityDataSerializers.FLOAT);

    private static Consumer<Vec3> slamShake = at -> {
    };

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final MobParts parts = new MobParts(this);
    private int fightId;
    private int stateTicks;
    private int slamCooldown = FIRST_SLAM_DELAY;
    private boolean controlled;
    private Runnable severedHook = () -> {
    };

    public enum State {
        EMERGE,
        IDLE,
        SLAM,
        STUCK,
        RISE,
        SUBMERGE;

        private final String arc = name().toLowerCase(Locale.ROOT);
    }

    public DiagonTentacleEntity(EntityType<? extends DiagonTentacleEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 60.0)
            .add(Attributes.ARMOR, 4.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.MOVEMENT_SPEED, 0.0)
            .add(Attributes.FOLLOW_RANGE, AUTO_RANGE);
    }

    /** Client set-up only: how the local player feels a slam that lands at a point. */
    public static void onSlamSeen(Consumer<Vec3> effect) {
        slamShake = effect;
    }

    private static RawAnimation hold(String clip) {
        return RawAnimation.begin().thenPlayAndHold("animation.diagon_tentacle." + clip);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, State.EMERGE.ordinal());
        this.entityData.define(DATA_SLAM_YAW, 0.0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DATA_STATE.equals(key)) {
            this.stateTicks = 0;
        }
        super.onSyncedDataUpdated(key);
    }

    public State getState() {
        return State.values()[this.entityData.get(DATA_STATE)];
    }

    private void setState(State state) {
        this.entityData.set(DATA_STATE, state.ordinal());
    }

    /** Upright and waiting, so it can be told to slam. */
    public boolean isFree() {
        return isAlive() && getState() == State.IDLE;
    }

    /** Aims at where the target stands now; returns false if the tentacle is busy. */
    public boolean startSlam(LivingEntity target) {
        if (!isFree()) {
            return false;
        }
        this.entityData.set(DATA_SLAM_YAW, yawTo(target));
        face(yawTo(target));
        setState(State.SLAM);
        this.slamCooldown = Mth.nextInt(this.random, MIN_SLAM_PERIOD, MAX_SLAM_PERIOD);
        playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 2.0F, 0.5F);
        return true;
    }

    /** Sinks back into the floor and is gone, without dying. */
    public void submerge() {
        if (isAlive() && getState() != State.SUBMERGE) {
            setState(State.SUBMERGE);
        }
    }

    /** A controlled tentacle picks no targets and slams only when told to. */
    public void setControlled(boolean controlled) {
        this.controlled = controlled;
    }

    public boolean isControlled() {
        return this.controlled;
    }

    /** Runs once if the tentacle is killed. Hooks aren't saved. */
    public void setOnSevered(Runnable hook) {
        this.severedHook = hook;
    }

    protected void onSevered() {
        this.severedHook.run();
    }

    @Override
    public void tick() {
        if (RiftMob.removeIfStale(this)) {
            return;
        }
        super.tick();
        if (isAlive()) {
            this.stateTicks++;
            if (level() instanceof ServerLevel level) {
                serverStateTick(level);
            }
        }
        this.parts.tick();
    }

    private void serverStateTick(ServerLevel level) {
        State state = getState();
        if (state != State.EMERGE && this.slamCooldown > 0) {
            this.slamCooldown--;
        }
        switch (state) {
            case EMERGE -> {
                if (this.stateTicks <= 14 && this.stateTicks % 2 == 1) {
                    burst(level, position(), 24, 0.8);
                    playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.5F);
                }
                if (this.stateTicks >= EMERGE_TICKS) {
                    setState(State.IDLE);
                }
            }
            case IDLE -> watch();
            case SLAM -> {
                face(this.entityData.get(DATA_SLAM_YAW));
                if (this.stateTicks >= SLAM_IMPACT_TICK) {
                    land(level);
                    setState(State.STUCK);
                } else if (this.stateTicks <= SLAM_WIND_UP_TICKS && this.stateTicks % 3 == 1) {
                    mark(level);
                }
            }
            case STUCK -> {
                if (this.stateTicks >= STUCK_TICKS) {
                    setState(State.RISE);
                }
            }
            case RISE -> {
                if (this.stateTicks >= RISE_TICKS) {
                    setState(State.IDLE);
                }
            }
            case SUBMERGE -> {
                if (this.stateTicks >= SUBMERGE_TICKS) {
                    discard();
                } else if (this.stateTicks % 4 == 1) {
                    burst(level, position(), 12, 0.8);
                }
            }
        }
    }

    private void watch() {
        if (isNoAi()) {
            return;
        }
        if (!this.controlled) {
            setTarget(level().getNearestPlayer(getX(), getY(), getZ(), AUTO_RANGE,
                    EntitySelector.NO_CREATIVE_OR_SPECTATOR
                        .and(EntitySelector.LIVING_ENTITY_STILL_ALIVE)));
        }
        LivingEntity target = getTarget();
        if (target == null) {
            return;
        }
        face(Mth.approachDegrees(getYRot(), yawTo(target), TURN_PER_TICK));
        if (!this.controlled && this.slamCooldown == 0) {
            startSlam(target);
        }
    }

    private float yawTo(Entity target) {
        return (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG)
                - 90.0F;
    }

    private void face(float yaw) {
        setYRot(yaw);
        setYHeadRot(yaw);
        this.yBodyRot = yaw;
    }

    // it turns as one piece: the body follows the head instead of lagging behind it
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                DiagonTentacleEntity.this.yBodyRot = DiagonTentacleEntity.this.yHeadRot;
            }
        };
    }

    private Vec3 slamDirection() {
        return Vec3.directionFromRotation(0.0F, this.entityData.get(DATA_SLAM_YAW));
    }

    /** A point of the strip: blocks out from the base and to one side of the middle line. */
    private Vec3 stripPoint(Vec3 forward, double along, double side) {
        return position().add(forward.x * along - forward.z * side, 0.15,
                forward.z * along + forward.x * side);
    }

    private void mark(ServerLevel level) {
        Vec3 forward = slamDirection();
        for (double along = 1.0; along <= STRIP_LENGTH; along += 0.75) {
            spark(level, MARK, stripPoint(forward, along, STRIP_HALF_WIDTH));
            spark(level, MARK, stripPoint(forward, along, -STRIP_HALF_WIDTH));
        }
        for (double side = -STRIP_HALF_WIDTH; side <= STRIP_HALF_WIDTH; side += 0.5) {
            spark(level, MARK, stripPoint(forward, STRIP_LENGTH, side));
        }
    }

    private static void spark(ServerLevel level, ParticleOptions particle, Vec3 at) {
        level.sendParticles(particle, at.x, at.y, at.z, 1, 0.05, 0.0, 0.05, 0.0);
    }

    private void land(ServerLevel level) {
        Vec3 forward = slamDirection();
        AABB around = new AABB(position(), position()).inflate(STRIP_LENGTH + 2.0, 3.0,
                STRIP_LENGTH + 2.0);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, around,
                victim -> isUnderSlam(victim, forward))) {
            // a raised shield makes hurt return false, and then there is no knock-up either
            if (victim.hurt(damageSources().mobAttack(this), SLAM_DAMAGE)) {
                double lift = KNOCK_UP * Math.max(0.0,
                        1.0 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                Vec3 motion = victim.getDeltaMovement();
                victim.setDeltaMovement(motion.x, Math.max(motion.y, lift), motion.z);
                victim.hurtMarked = true;
            }
        }
        for (double along = 1.0; along <= STRIP_LENGTH; along += 1.0) {
            burst(level, stripPoint(forward, along, STRIP_HALF_WIDTH), 6, 0.2);
            burst(level, stripPoint(forward, along, -STRIP_HALF_WIDTH), 6, 0.2);
            spark(level, ParticleTypes.POOF, stripPoint(forward, along, STRIP_HALF_WIDTH));
            spark(level, ParticleTypes.POOF, stripPoint(forward, along, -STRIP_HALF_WIDTH));
        }
        burst(level, stripPoint(forward, STRIP_LENGTH, 0.0), 24, 0.6);
        playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 0.6F);
        level.broadcastEntityEvent(this, SLAM_EVENT);
    }

    private boolean isUnderSlam(LivingEntity victim, Vec3 forward) {
        if (victim == this || !victim.isAlive() || victim instanceof RiftMob || victim.isSpectator()
                || victim instanceof Player player && player.isCreative()) {
            return false;
        }
        Vec3 offset = victim.position().subtract(position());
        double along = offset.x * forward.x + offset.z * forward.z;
        double side = Math.abs(offset.z * forward.x - offset.x * forward.z);
        double girth = victim.getBbWidth() / 2.0;
        return along >= 0.0 && along <= STRIP_LENGTH + girth && side <= STRIP_HALF_WIDTH + girth
                && offset.y < JUMP_CLEARANCE && victim.getBoundingBox().maxY > getY() - 0.5;
    }

    /** Chunks of whatever it stands on. */
    private void burst(ServerLevel level, Vec3 at, int count, double spread) {
        BlockState floor = level.getBlockState(blockPosition().below());
        if (!floor.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x,
                    at.y + 0.2, at.z, count, spread, 0.2, spread, 0.15);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SLAM_EVENT) {
            slamShake.accept(position());
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public MobParts parts() {
        return this.parts;
    }

    @Override
    public int partCount() {
        return PART_WIDTHS.length;
    }

    // each box covers two segments of the model, and the last one the claw as well
    @Override
    public PartBox partBox(int index) {
        State state = getState();
        Vec2[] joints = TentacleArc.joints(state.arc, this.stateTicks);
        Vec2 from = joints[2 * index];
        Vec2 to = joints[index == PART_WIDTHS.length - 1 ? joints.length - 1 : 2 * index + 2];
        boolean aimed = state == State.SLAM || state == State.STUCK || state == State.RISE;
        Vec3 forward = Vec3.directionFromRotation(0.0F,
                aimed ? this.entityData.get(DATA_SLAM_YAW) : this.yBodyRot);
        float width = Math.max(PART_WIDTHS[index], Math.abs(to.x - from.x));
        float height = Math.max(PART_WIDTHS[index], Math.abs(to.y - from.y));
        Vec3 middle = position().add(forward.scale((from.x + to.x) / 2.0))
            .add(0.0, (from.y + to.y) / 2.0, 0.0);
        return new PartBox(middle.subtract(0.0, height / 2.0, 0.0), width, height);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean breakingOut = getState() == State.EMERGE && this.stateTicks < EMERGE_SAFE_TICKS
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (breakingOut || source.getEntity() instanceof RiftMob) {
            return false;
        }
        // applied after the parts have sorted out the hit, so no route counts it twice
        return this.parts.hurt(source, amount, (from, dealt) -> super.hurt(from,
                getState() == State.STUCK ? dealt * STUCK_DAMAGE_MULTIPLIER : dealt));
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)
                || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING)
                || super.isInvulnerableTo(source);
    }

    @Override
    public void die(DamageSource source) {
        boolean wasDead = this.dead;
        super.die(source);
        if (!wasDead && this.dead && !level().isClientSide) {
            onSevered();
        }
    }

    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel level && this.deathTime % 4 == 0) {
            burst(level, position(), 16, 0.8);
        }
        DeathCollapse.tick(this, DEATH_TICKS);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof RiftMob) && super.canAttack(target);
    }

    // rooted: nothing walks, throws, floats or carries it off
    @Override
    public void move(MoverType type, Vec3 movement) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {}

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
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
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(STRIP_LENGTH + 0.5, 7.5, STRIP_LENGTH + 0.5);
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 2.0F;
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }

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
        tag.putBoolean("Emerged", getState() != State.EMERGE);
        tag.putBoolean("Submerging", getState() == State.SUBMERGE);
        tag.putBoolean("Controlled", this.controlled);
    }

    // a slam isn't saved: it comes back upright
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        loadFightId(tag);
        this.controlled = tag.getBoolean("Controlled");
        if (tag.getBoolean("Submerging")) {
            setState(State.SUBMERGE);
        } else if (tag.getBoolean("Emerged")) {
            setState(State.IDLE);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // on its own with no blend, or it would show upright for a moment before bursting out
        controllers.add(new EntityLoopController<>(this, "emerge", 0,
                () -> getState() == State.EMERGE ? EMERGE : null));
        controllers.add(new EntityLoopController<>(this, "state", 2, this::clip));
        controllers.add(DeathCollapse.controller(this, 2, DEATH));
    }

    @Nullable
    private RawAnimation clip() {
        return switch (getState()) {
            case EMERGE -> null;
            case IDLE -> IDLE;
            case SLAM -> SLAM;
            case STUCK -> STUCK;
            case RISE -> RISE;
            case SUBMERGE -> SUBMERGE;
        };
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
