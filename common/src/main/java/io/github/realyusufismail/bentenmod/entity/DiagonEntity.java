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

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.entity.animation.ActionController;
import io.github.realyusufismail.bentenmod.entity.animation.DeathCollapse;
import io.github.realyusufismail.bentenmod.entity.animation.EntityLoopController;
import io.github.realyusufismail.bentenmod.entity.part.MobParts;
import io.github.realyusufismail.bentenmod.entity.part.PartBox;
import io.github.realyusufismail.bentenmod.entity.part.PartedMob;
import io.github.realyusufismail.bentenmod.rift.RiftFight;
import io.github.realyusufismail.bentenmod.rift.RiftMob;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Diagon. He starts as a colossus rooted in the middle of his arena, hit through several boxes. At
 * half health the colossus splits and a serpent climbs out, which glides about the arena. This
 * class is his body and what can hurt it; an attack is a timed clip with an impact tick, and
 * {@link DiagonAttacks} decides what each one does.
 */
public class DiagonEntity extends Monster implements GeoEntity, RiftMob, PartedMob {
    public static final int TRANSITION_TICKS = 60;
    public static final int EMERGE_TICKS = 20;
    public static final int DEATH_TICKS = 120;
    public static final int WOUND_TICKS = 100;
    public static final float MAX_HIT = 40.0F;
    public static final float ASCALON_MIN_HIT = 10.0F;
    public static final float HEAD_DAMAGE_MULTIPLIER = 1.5F;
    public static final double BOSS_BAR_RANGE = 64.0;

    public static final int TORSO_LOW = 0;
    public static final int TORSO_HIGH = 1;
    public static final int HEAD = 2;
    public static final int RIGHT_SHOULDER = 3;
    public static final int LEFT_SHOULDER = 4;
    // forward, to his right, up, width, height: blocks, matching the colossus model
    private static final float[][] PARTS = {{0.2F, 0.0F, 0.0F, 6.0F, 4.5F},
            {0.0F, 0.0F, 4.5F, 7.0F, 4.75F}, {0.9F, 0.0F, 9.25F, 5.5F, 6.5F},
            {0.0F, 4.0F, 6.0F, 2.5F, 4.75F}, {0.0F, -4.0F, 6.0F, 2.5F, 4.75F}};

    static final byte SLAM_EVENT = 101;
    private static final EntityDimensions SERPENT_SIZE = EntityDimensions.fixed(2.4F, 5.0F);
    private static final float COLOSSUS_TURN = 2.0F;
    private static final float SERPENT_TURN = 7.0F;
    private static final double GLIDE_SPEED = 0.17;
    private static final double GLIDE_STOP = 3.5;
    private static final int XP_REWARD = 500;
    private static final int TOO_FAR_MESSAGE_TICKS = 40;

    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(DiagonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_TRANSITIONING =
            SynchedEntityData.defineId(DiagonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_GLIDING =
            SynchedEntityData.defineId(DiagonEntity.class, EntityDataSerializers.BOOLEAN);

    private static Consumer<Vec3> slamShake = at -> {
    };
    private static final RawAnimation COLOSSUS_IDLE = loop("diagon_colossus.idle");
    private static final RawAnimation CRACK = once("diagon_colossus.crack");
    private static final RawAnimation SERPENT_IDLE = loop("diagon_serpent.idle");
    private static final RawAnimation GLIDE = loop("diagon_serpent.glide");
    private static final RawAnimation EMERGE = once("diagon_serpent.emerge");
    private static final RawAnimation DEATH = once("diagon_serpent.death");

    /**
     * An attack is a wind-up, an impact tick and a recovery. The lengths match the clips from
     * tools/alien-gen/clips.py.
     */
    public enum AttackKind {
        NONE(0, 0, false, false),
        SLAM(24, 24, true, false),
        LIGHTNING(30, 20, true, true),
        WAVE(20, 20, true, false),
        BITE(10, 12, false, true),
        RAIN(40, 20, false, true),
        BLINK(10, 10, false, true);

        public final int windUpTicks;
        public final int recoveryTicks;
        private final boolean colossus;
        private final boolean serpent;

        AttackKind(int windUpTicks, int recoveryTicks, boolean colossus, boolean serpent) {
            this.windUpTicks = windUpTicks;
            this.recoveryTicks = recoveryTicks;
            this.colossus = colossus;
            this.serpent = serpent;
        }

        public boolean usableIn(int phase) {
            return phase == 1 ? this.colossus : this.serpent;
        }

        /** The trigger on the attack controller; lightning has a clip for each shape. */
        private String trigger(int phase) {
            String clip = name().toLowerCase(Locale.ROOT);
            return phase == 1 ? "colossus_" + clip : clip;
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final MobParts parts = new MobParts(this);
    private final DiagonAttacks attacks = new DiagonAttacks(this);
    private final ServerBossEvent bossEvent =
            new ServerBossEvent(Component.translatable("entity." + BenTenMod.MOD_ID + ".diagon"),
                    BossBarColor.GREEN, BossBarOverlay.PROGRESS);
    private int fightId;
    /** Where he is rooted, or null until his first tick finds out. */
    @Nullable
    private Vec3 anchor;
    private AttackKind attackKind = AttackKind.NONE;
    private int attackTicks;
    private int transitionTicks;
    private int woundTicks;
    private int emergeTicks;
    private boolean experienceOwed;
    /** When each player was last told they are too far away. */
    private final Map<UUID, Long> toldTooFar = new HashMap<>();

    public DiagonEntity(EntityType<? extends DiagonEntity> type, Level level) {
        super(type, level);
        this.xpReward = XP_REWARD;
        this.bossEvent.setDarkenScreen(true);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 800.0)
            .add(Attributes.ARMOR, 14.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.FOLLOW_RANGE, 64.0)
            .add(Attributes.MOVEMENT_SPEED, GLIDE_SPEED)
            .add(Attributes.ATTACK_DAMAGE, 18.0);
    }

    /** Client set-up only: how the local player feels a slam that lands at a point. */
    public static void onSlamSeen(Consumer<Vec3> effect) {
        slamShake = effect;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SLAM_EVENT) {
            slamShake.accept(position());
        } else {
            super.handleEntityEvent(id);
        }
    }

    public DiagonAttacks attacks() {
        return this.attacks;
    }

    private static RawAnimation loop(String clip) {
        return RawAnimation.begin().thenLoop("animation." + clip);
    }

    private static RawAnimation once(String clip) {
        return RawAnimation.begin().thenPlayAndHold("animation." + clip);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 1);
        this.entityData.define(DATA_TRANSITIONING, false);
        this.entityData.define(DATA_GLIDING, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DATA_PHASE.equals(key)) {
            refreshDimensions();
            // only a change seen happening: not the state of a serpent that has just come into view
            if (level().isClientSide && this.tickCount > 0 && getPhase() == 2) {
                this.emergeTicks = EMERGE_TICKS;
            }
        }
        super.onSyncedDataUpdated(key);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1,
                new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    /** True while the colossus is cracking open: nothing hurts him and he does not attack. */
    public boolean isTransitioning() {
        return this.entityData.get(DATA_TRANSITIONING);
    }

    public boolean isGliding() {
        return this.entityData.get(DATA_GLIDING);
    }

    /** Ascalon has cut him: he cannot heal until it closes. */
    public boolean isWounded() {
        return this.woundTicks > 0;
    }

    /**
     * Roots him in this block, which is the one his feet are in: the floor is the block below. He
     * moves there at once, and the serpent glides at that height.
     */
    public void setArenaCentre(BlockPos centre) {
        this.anchor = Vec3.atBottomCenterOf(centre);
        setPos(this.anchor);
    }

    public BlockPos getArenaCentre() {
        return this.anchor == null ? blockPosition() : BlockPos.containing(this.anchor);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return getPhase() == 2 ? SERPENT_SIZE : super.getDimensions(pose);
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        if (RiftMob.removeIfStale(this)) {
            return;
        }
        super.tick();
        if (level() instanceof ServerLevel level) {
            serverTick(level);
        } else if (this.emergeTicks > 0) {
            this.emergeTicks--;
        }
        this.parts.tick();
    }

    private void serverTick(ServerLevel level) {
        this.bossEvent.setProgress(getHealth() / getMaxHealth());
        if (this.tickCount % 10 == 1) {
            updateBossBar(level);
        }
        if (isDeadOrDying()) {
            return;
        }
        if (this.anchor == null) {
            this.anchor = position();
        }
        setDeltaMovement(Vec3.ZERO);
        if (getPhase() == 1 && position().distanceToSqr(this.anchor) > 1.0E-6) {
            setPos(this.anchor);
        }
        if (this.woundTicks > 0) {
            this.woundTicks--;
        }
        if (this.transitionTicks > 0) {
            if (--this.transitionTicks == 0) {
                finishChange();
            }
            return;
        }
        if (owesChange()) {
            startChange();
            return;
        }
        if (this.emergeTicks > 0) {
            this.emergeTicks--;
        }
        if (!isNoAi()) {
            turnAndGlide();
        }
        tickAttack();
        this.attacks.tick(level);
    }

    boolean isEmerging() {
        return this.emergeTicks > 0;
    }

    private void updateBossBar(ServerLevel level) {
        double range = BOSS_BAR_RANGE * BOSS_BAR_RANGE;
        for (ServerPlayer player : List.copyOf(this.bossEvent.getPlayers())) {
            if (player.isRemoved() || player.level() != level || distanceToSqr(player) > range) {
                this.bossEvent.removePlayer(player);
            }
        }
        for (ServerPlayer player : level.players()) {
            if (distanceToSqr(player) <= range) {
                this.bossEvent.addPlayer(player);
            }
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        // unloaded, he and they come back together
        if (reason.shouldDestroy() && !isRemoved()) {
            this.attacks.end();
        }
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
    }

    private void turnAndGlide() {
        boolean glided = false;
        if (getPhase() == 1) {
            Player nearest = level().getNearestPlayer(getX(), getY(), getZ(), BOSS_BAR_RANGE,
                    EntitySelector.NO_SPECTATORS);
            if (nearest != null && this.attackKind != AttackKind.SLAM) {
                face(Mth.approachDegrees(getYRot(), yawTo(nearest), COLOSSUS_TURN));
            }
        } else {
            LivingEntity target = getTarget();
            if (target != null && target.isAlive()) {
                if (this.attackKind != AttackKind.BITE) {
                    face(Mth.approachDegrees(getYRot(), yawTo(target), SERPENT_TURN));
                }
                glided = this.emergeTicks == 0 && !isAttacking() && glideTowards(target);
            }
        }
        this.entityData.set(DATA_GLIDING, glided);
    }

    private boolean glideTowards(Entity target) {
        Vec3 offset = target.position().subtract(position()).multiply(1, 0, 1);
        double distance = offset.length();
        if (distance <= GLIDE_STOP) {
            return false;
        }
        Vec3 step = offset.scale(Math.min(GLIDE_SPEED, distance - GLIDE_STOP) / distance);
        // slide along an edge or a wall rather than stopping dead at it
        for (Vec3 way : new Vec3[] {step, new Vec3(step.x, 0, 0), new Vec3(0, 0, step.z)}) {
            if (way.lengthSqr() > 1.0E-6 && canStandAt(position().add(way))) {
                setPos(position().add(way));
                return true;
            }
        }
        return false;
    }

    /** Floor under the middle and every corner, and nothing in the way: he never leaves it. */
    boolean canStandAt(Vec3 feet) {
        double half = getBbWidth() / 2.0 - 0.05;
        for (double[] corner : new double[][] {{0, 0}, {-half, -half}, {-half, half}, {half, -half},
                {half, half}}) {
            BlockPos under =
                    BlockPos.containing(feet.x + corner[0], feet.y - 0.5, feet.z + corner[1]);
            if (level().getBlockState(under).getCollisionShape(level(), under).isEmpty()) {
                return false;
            }
        }
        AABB box = getDimensions(getPose()).makeBoundingBox(feet).deflate(0.01);
        return level().noCollision(this, box);
    }

    private float yawTo(Entity target) {
        return (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG)
                - 90.0F;
    }

    void face(float yaw) {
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
                DiagonEntity.this.yBodyRot = DiagonEntity.this.yHeadRot;
            }
        };
    }

    // ------------------------------------------------------------------ the change of shape

    private boolean owesChange() {
        return getPhase() == 1 && !isTransitioning() && getHealth() <= getMaxHealth() / 2.0F;
    }

    private void startChange() {
        setHealth(getMaxHealth() / 2.0F);
        cancelAttack();
        this.transitionTicks = TRANSITION_TICKS;
        this.entityData.set(DATA_TRANSITIONING, true);
        this.entityData.set(DATA_GLIDING, false);
        playSound(SoundEvents.WARDEN_ROAR, 4.0F, 0.6F);
        this.attacks.onChange();
    }

    private void finishChange() {
        this.entityData.set(DATA_TRANSITIONING, false);
        this.entityData.set(DATA_PHASE, 2);
        this.emergeTicks = EMERGE_TICKS;
        playSound(SoundEvents.GENERIC_EXPLODE, 3.0F, 0.6F);
    }

    // ------------------------------------------------------------------ attacks

    /**
     * Begins an attack: the clip starts now on every client, and the impact comes after the
     * wind-up. Refused while one is under way, during the change of shape, while he is staggered,
     * for an attack the current shape does not have, and for a blink with nowhere to go.
     */
    public boolean startAttack(AttackKind kind) {
        if (level().isClientSide || !isAlive() || isAttacking() || isTransitioning()
                || !kind.usableIn(getPhase()) || !this.attacks.prepare(kind)) {
            return false;
        }
        this.attackKind = kind;
        this.attackTicks = 0;
        triggerAnim("attack", kind.trigger(getPhase()));
        this.attacks.windUp(kind);
        return true;
    }

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
    }

    /** Ticks since the current attack began (0 while idle). */
    public int getAttackTicks() {
        return this.attackTicks;
    }

    /** The wind-up is over: this is the tick the blow lands. */
    protected void onAttackImpact(AttackKind kind) {
        this.attacks.impact(kind);
    }

    private void tickAttack() {
        if (this.attackKind == AttackKind.NONE) {
            return;
        }
        this.attackTicks++;
        if (this.attackTicks == this.attackKind.windUpTicks) {
            onAttackImpact(this.attackKind);
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
        }
    }

    void cancelAttack() {
        if (this.attackKind != AttackKind.NONE) {
            stopTriggeredAnimation("attack", this.attackKind.trigger(getPhase()));
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
        }
    }

    // ------------------------------------------------------------------ damage

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof RiftMob) {
            return false;
        }
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // on Peaceful he can't hurt anyone, so nobody gets to hurt him
            if (isTransitioning() || level().getDifficulty() == Difficulty.PEACEFUL) {
                return false;
            }
            if (source.getEntity() instanceof LivingEntity attacker && isOutOfRange(attacker)) {
                tellTooFar(attacker);
                return false;
            }
        }
        return this.parts.hurt(source, amount, this::takeHit);
    }

    /** Further than his lightning reaches, and so able to shoot him without risk. */
    private boolean isOutOfRange(LivingEntity attacker) {
        return attacker.position()
            .distanceToSqr(Vec3.atBottomCenterOf(getArenaCentre())) > DiagonAttacks.LIGHTNING_RANGE
                    * DiagonAttacks.LIGHTNING_RANGE;
    }

    private void tellTooFar(LivingEntity attacker) {
        if (!(attacker instanceof ServerPlayer player) || isDeadOrDying()) {
            return;
        }
        long now = level().getGameTime();
        Long last = this.toldTooFar.get(player.getUUID());
        if (last == null || now - last >= TOO_FAR_MESSAGE_TICKS) {
            this.toldTooFar.put(player.getUUID(), now);
            player.displayClientMessage(
                    Component.translatable("message." + BenTenMod.MOD_ID + ".diagon_too_far"),
                    true);
        }
    }

    /** Runs once per hit, however many boxes it reached. */
    private boolean takeHit(DamageSource source, float amount) {
        boolean ascalon = isAscalonBlow(source);
        if (ascalon) {
            amount = Math.max(amount, ASCALON_MIN_HIT);
        }
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount = Math.min(amount, MAX_HIT);
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && ascalon) {
            this.woundTicks = WOUND_TICKS;
        }
        return hurt;
    }

    private static boolean isAscalonBlow(DamageSource source) {
        return source.getEntity() instanceof LivingEntity attacker
                && source.getDirectEntity() == attacker
                && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK))
                && attacker.getMainHandItem().is(ItemInit.SWORD.get());
    }

    // one blow can't take him past the half: what is left over is lost
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && owesChange()) {
            startChange();
        }
    }

    @Override
    public void heal(float amount) {
        if (!isWounded()) {
            super.heal(amount);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING)
                || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING)
                || super.isInvulnerableTo(source);
    }

    // ------------------------------------------------------------------ parts

    @Override
    public MobParts parts() {
        return this.parts;
    }

    @Override
    public int partCount() {
        return getPhase() == 1 ? PARTS.length : 0;
    }

    @Override
    public PartBox partBox(int index) {
        float[] part = PARTS[index];
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.yBodyRot);
        Vec3 bottom = position().add(forward.x * part[0] - forward.z * part[1], part[2],
                forward.z * part[0] + forward.x * part[1]);
        return new PartBox(bottom, part[3], part[4]);
    }

    @Override
    public boolean hurtPart(int index, DamageSource source, float amount) {
        return hurt(source, index == HEAD ? amount * HEAD_DAMAGE_MULTIPLIER : amount);
    }

    // ------------------------------------------------------------------ death

    @Override
    public void die(DamageSource source) {
        boolean wasDead = this.dead;
        super.die(source);
        if (!wasDead && this.dead && !level().isClientSide) {
            cancelAttack();
            this.attacks.end();
            this.transitionTicks = 0;
            this.entityData.set(DATA_TRANSITIONING, false);
            this.entityData.set(DATA_GLIDING, false);
            // only the serpent has a death clip, so even /kill on the colossus ends as one
            this.entityData.set(DATA_PHASE, 2);
            this.experienceOwed = this.lastHurtByPlayerTime > 0
                    && level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
            this.attacks.farewell();
            RiftFight.onBossFalling((ServerLevel) level(), this);
        }
    }

    // the player's claim on it runs out long before the death does, so it is noted in die
    @Override
    protected void dropExperience() {}

    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel level && this.deathTime + 1 >= DEATH_TICKS
                && !isRemoved()) {
            if (this.experienceOwed) {
                ExperienceOrb.award(level, position(), getExperienceReward());
                this.experienceOwed = false;
            }
            onDeathFinished();
        }
        DeathCollapse.tick(this, DEATH_TICKS);
    }

    /** Runs once on the server, on the last tick of the death, just before he is removed. */
    protected void onDeathFinished() {
        RiftFight.onBossDeath((ServerLevel) level(), this);
    }

    /** The falling body must not soak up swings meant for whoever is behind it. */
    @Override
    public boolean isPickable() {
        return super.isPickable() && !isDeadOrDying();
    }

    // ------------------------------------------------------------------ nothing moves him

    // walking, gravity, pistons, water and blasts all come through here; he places himself
    @Override
    public void move(MoverType type, Vec3 movement) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {}

    @Override
    protected void pushEntities() {}

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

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
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof RiftMob) && super.canAttack(target);
    }

    // ------------------------------------------------------------------ looks and sounds

    @Override
    public AABB getBoundingBoxForCulling() {
        // the colossus sweeps his arms far out; the serpent stretches up and falls his own length
        double out = getPhase() == 1 ? 12.0 : 7.0;
        double up = getPhase() == 1 ? 18.0 : 10.0;
        return new AABB(getX() - out, getY(), getZ() - out, getX() + out, getY() + up,
                getZ() + out);
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ELDER_GUARDIAN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ELDER_GUARDIAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 3.0F;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    // ------------------------------------------------------------------ save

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
        tag.putInt("Phase", getPhase());
        tag.putInt("TransitionTicks", this.transitionTicks);
        tag.putInt("WoundTicks", this.woundTicks);
        tag.putBoolean("ExperienceOwed", this.experienceOwed);
        this.attacks.save(tag);
        if (this.anchor != null) {
            tag.putDouble("ArenaX", this.anchor.x);
            tag.putDouble("ArenaY", this.anchor.y);
            tag.putDouble("ArenaZ", this.anchor.z);
        }
    }

    // an attack isn't saved: he comes back waiting
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        loadFightId(tag);
        this.entityData.set(DATA_PHASE, tag.getInt("Phase") == 2 ? 2 : 1);
        this.transitionTicks = tag.getInt("TransitionTicks");
        this.entityData.set(DATA_TRANSITIONING, this.transitionTicks > 0);
        this.woundTicks = tag.getInt("WoundTicks");
        this.experienceOwed = tag.getBoolean("ExperienceOwed");
        this.attacks.load(tag);
        if (tag.contains("ArenaX")) {
            this.anchor = new Vec3(tag.getDouble("ArenaX"), tag.getDouble("ArenaY"),
                    tag.getDouble("ArenaZ"));
        }
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new EntityLoopController<>(this, "stance", 6, this::stance));
        // no blend: the serpent has to take over exactly where the colossus left him
        controllers.add(new EntityLoopController<>(this, "change", 0, this::change));
        ActionController<DiagonEntity> attack = new ActionController<>(this, "attack", 2);
        for (AttackKind kind : AttackKind.values()) {
            for (int phase = 1; phase <= 2; phase++) {
                if (kind.usableIn(phase)) {
                    String model = phase == 1 ? "diagon_colossus." : "diagon_serpent.";
                    attack.triggerableAnim(kind.trigger(phase), RawAnimation.begin()
                        .thenPlay("animation." + model + kind.name().toLowerCase(Locale.ROOT)));
                }
            }
        }
        controllers.add(attack);
        controllers.add(DeathCollapse.controller(this, 3, DEATH));
    }

    private RawAnimation stance() {
        if (getPhase() == 1) {
            return COLOSSUS_IDLE;
        }
        return isGliding() ? GLIDE : SERPENT_IDLE;
    }

    @Nullable
    private RawAnimation change() {
        if (isTransitioning()) {
            return CRACK;
        }
        return getPhase() == 2 && this.emergeTicks > 0 ? EMERGE : null;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
