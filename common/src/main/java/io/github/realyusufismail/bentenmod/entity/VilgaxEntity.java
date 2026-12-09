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
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.ChatFormatting;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class VilgaxEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(VilgaxEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.vilgax.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.vilgax.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.vilgax.run");
    private static final RawAnimation MELEE =
            RawAnimation.begin().thenPlay("animation.vilgax.melee");
    private static final RawAnimation SLAM = RawAnimation.begin().thenPlay("animation.vilgax.slam");
    private static final RawAnimation SUMMON =
            RawAnimation.begin().thenPlay("animation.vilgax.summon");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.vilgax.hurt");

    /**
     * Blocks per tick the walk and run clips were authored for (measured in a GameTest: 0.17 in
     * phase one, about 0.24 with phase two's Speed).
     */
    private static final double WALK_CLIP_SPEED = 0.17;
    private static final double RUN_CLIP_SPEED = 0.24;
    /** Above this horizontal speed (blocks per tick) the run clip replaces the walk clip. */
    private static final double RUN_THRESHOLD = 0.2;

    /** Gap between the two hitboxes that starts a melee swing, and that still lets it land. */
    public static final double MELEE_START_REACH = 2.6;
    public static final double MELEE_STRIKE_REACH = 3.8;
    private static final int MELEE_COOLDOWN = 15;
    private static final double SLAM_START_RANGE = 7.0;

    /**
     * An attack is a short state machine: wind-up (the client plays the anticipation clip, nothing
     * is hurt yet), the strike (damage or effect lands on the last wind-up tick), then recovery.
     * The wind-up and recovery lengths match the clips from tools/alien-gen/export_creatures.py.
     */
    public enum AttackKind {
        NONE(0, 0),
        MELEE(10, 14),
        SLAM(16, 24),
        SUMMON(14, 16);

        public final int windUpTicks;
        public final int recoveryTicks;

        AttackKind(int windUpTicks, int recoveryTicks) {
            this.windUpTicks = windUpTicks;
            this.recoveryTicks = recoveryTicks;
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent =
            new ServerBossEvent(Component.translatable("entity." + BenTenMod.MOD_ID + ".vilgax"),
                    BossBarColor.RED, BossBarOverlay.PROGRESS);
    private AttackKind attackKind = AttackKind.NONE;
    private int attackTicks;
    private int meleeCooldown;
    private int hurtAnimCooldown;
    private int slamCooldown = 160;
    private int summonCooldown = 300;
    private int beaconSummonDelay;
    private int animatedPhase = 1;
    private int phaseSummonTicks;
    private boolean arrivalLineSpoken;
    private boolean phaseLineSpoken;
    private boolean lowHealthLineSpoken;

    public VilgaxEntity(EntityType<? extends VilgaxEntity> type, Level level) {
        super(type, level);
        this.bossEvent.setDarkenScreen(true);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 48)
            .add(Attributes.MOVEMENT_SPEED, 0.28)
            .add(Attributes.ATTACK_DAMAGE, 18)
            .add(Attributes.ATTACK_KNOCKBACK, 3)
            .add(Attributes.ARMOR, 16)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.MAX_HEALTH, 400);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PHASE, 1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new VilgaxAttackGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        super.registerGoals();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Locomotion: idle, walk or run by real speed; the clip speed follows that speed.
        controllers.add(new AnimationController<>(this, "move", 6, this::movementAnimation)
            .setAnimationSpeedHandler(VilgaxEntity::locomotionSpeed));
        // Attacks are triggered from the server (GeckoLib syncs them) and layer over locomotion.
        controllers.add(new AnimationController<>(this, "attack", 3, state -> PlayState.STOP)
            .triggerableAnim("melee", MELEE)
            .triggerableAnim("slam", SLAM)
            .triggerableAnim("summon", SUMMON));
        controllers.add(new AnimationController<>(this, "reaction", 0, state -> PlayState.STOP)
            .triggerableAnim("hurt", HURT));
    }

    private static double horizontalSpeed(VilgaxEntity vilgax) {
        return Math.hypot(vilgax.getX() - vilgax.xo, vilgax.getZ() - vilgax.zo);
    }

    private static double locomotionSpeed(VilgaxEntity vilgax) {
        double speed = horizontalSpeed(vilgax);
        if (speed < 0.01) {
            return 1.0;
        }
        double nominal = speed > RUN_THRESHOLD ? RUN_CLIP_SPEED : WALK_CLIP_SPEED;
        return Math.max(0.5, Math.min(2.0, speed / nominal));
    }

    private PlayState movementAnimation(AnimationState<VilgaxEntity> state) {
        double speed = horizontalSpeed(this);
        if (speed < 0.01) {
            return state.setAndContinue(IDLE);
        }
        return state.setAndContinue(speed > RUN_THRESHOLD ? RUN : WALK);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public int getPhase() {
        return this.entityData.get(PHASE);
    }

    public void beginBeaconSummon(int delayTicks) {
        this.beaconSummonDelay = Math.max(1, delayTicks);
        setPersistenceRequired();
        setInvisible(true);
        setNoAi(true);
        this.bossEvent.setVisible(false);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }

        if (this.beaconSummonDelay > 0) {
            if (--this.beaconSummonDelay == 0) {
                setInvisible(false);
                setNoAi(false);
                this.bossEvent.setVisible(true);
                triggerAnim("attack", "summon");
                this.level()
                    .playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.WITHER_SPAWN,
                            net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 0.8F);
                Player nearest = this.level().getNearestPlayer(this, 64.0);
                if (nearest != null) {
                    this.arrivalLineSpoken = BossChatter.sayVariant(this, ChatFormatting.DARK_RED,
                            "vilgax.arrival", 2, nearest.getName());
                }
            }
            return;
        }

        tickAttack();
        updatePhaseFromHealth();
        if (getPhase() == 2 && !this.phaseLineSpoken) {
            this.phaseLineSpoken =
                    BossChatter.sayVariant(this, ChatFormatting.DARK_RED, "vilgax.phase_two", 2);
        }
        if (!this.lowHealthLineSpoken && getHealth() <= getMaxHealth() * 0.15F) {
            this.lowHealthLineSpoken =
                    BossChatter.sayVariant(this, ChatFormatting.DARK_RED, "vilgax.desperate", 2);
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        if (this.hurtAnimCooldown > 0) {
            this.hurtAnimCooldown--;
        }
        if (getPhase() == 1) {
            if (this.slamCooldown > 0) {
                this.slamCooldown--;
            }
            LivingEntity target = getTarget();
            if (this.slamCooldown <= 0 && target != null && target.isAlive()
                    && distanceToSqr(target) <= SLAM_START_RANGE * SLAM_START_RANGE
                    && startAttack(AttackKind.SLAM)) {
                this.slamCooldown = 160;
            }
        } else {
            applyPhaseTwoEffects();
            if (this.summonCooldown > 0) {
                this.summonCooldown--;
            }
            if (this.summonCooldown <= 0 && startAttack(AttackKind.SUMMON)) {
                BossChatter.sayVariant(this, ChatFormatting.DARK_RED, "vilgax.drone_wave", 3);
                this.summonCooldown = 300;
            }
        }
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

    /**
     * True when the target is close enough to start a swing (or, with a bigger reach, still hit).
     */
    public boolean isInMeleeReach(LivingEntity target, double reach) {
        return getBoundingBox().inflate(reach, 0.8, reach).intersects(target.getBoundingBox());
    }

    /**
     * Starts a melee swing at the target if Vilgax is free, off cooldown and the target is close.
     */
    public boolean startMelee(LivingEntity target) {
        if (isAttacking() || this.meleeCooldown > 0 || target == null || !target.isAlive()
                || !isInMeleeReach(target, MELEE_START_REACH)) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.MELEE);
    }

    /**
     * Begins an attack: the clip starts now on every client, the effect lands after the wind-up.
     */
    public boolean startAttack(AttackKind kind) {
        if (isAttacking() || kind == AttackKind.NONE || this.level().isClientSide
                || this.beaconSummonDelay > 0) {
            return false;
        }
        this.attackKind = kind;
        this.attackTicks = 0;
        getNavigation().stop();
        triggerAnim("attack", kind.name().toLowerCase(java.util.Locale.ROOT));
        return true;
    }

    private void cancelAttack() {
        stopTriggeredAnimation("attack", this.attackKind.name().toLowerCase(java.util.Locale.ROOT));
        this.attackKind = AttackKind.NONE;
        this.attackTicks = 0;
        this.meleeCooldown = 10;
    }

    private void tickAttack() {
        if (this.meleeCooldown > 0) {
            this.meleeCooldown--;
        }
        if (this.attackKind == AttackKind.NONE) {
            return;
        }
        LivingEntity target = getTarget();
        if (this.attackKind == AttackKind.MELEE && (target == null || !target.isAlive())) {
            cancelAttack();
            return;
        }
        this.attackTicks++;
        getNavigation().stop();
        if (target != null && this.attackKind != AttackKind.SUMMON) {
            getLookControl().setLookAt(target, 40.0F, 40.0F);
        }
        if (this.attackTicks == this.attackKind.windUpTicks) {
            resolveAttack(target);
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            if (this.attackKind == AttackKind.MELEE) {
                this.meleeCooldown = MELEE_COOLDOWN;
            }
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
        }
    }

    /** The wind-up is over: land the strike, but only on what is still in reach. */
    private void resolveAttack(LivingEntity target) {
        switch (this.attackKind) {
            case MELEE -> {
                if (target != null && isInMeleeReach(target, MELEE_STRIKE_REACH)) {
                    doHurtTarget(target);
                }
            }
            case SLAM -> groundSlam();
            case SUMMON -> summonDrones();
            default -> {
            }
        }
    }

    private void updatePhaseFromHealth() {
        if (getPhase() == 1 && this.getHealth() <= this.getMaxHealth() * 0.5F) {
            this.entityData.set(PHASE, 2);
            stopAttackForPhase();
            this.bossEvent.setColor(BossBarColor.PURPLE);
            applyPhaseTwoEffects();
            this.phaseLineSpoken =
                    BossChatter.sayVariant(this, ChatFormatting.DARK_RED, "vilgax.phase_two", 2);
        }
    }

    /** The phase change roar: a summon pose without drones, replacing any swing in progress. */
    private void stopAttackForPhase() {
        this.attackKind = AttackKind.NONE;
        this.attackTicks = 0;
        triggerAnim("attack", "summon");
    }

    private void applyPhaseTwoEffects() {
        if (!hasEffect(MobEffects.MOVEMENT_SPEED)) {
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1_000_000, 1, true, false));
        }
        if (!hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
            addEffect(
                    new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1_000_000, 0, true, false));
        }
    }

    private void groundSlam() {
        AABB area = getBoundingBox().inflate(8.0, 3.0, 8.0);
        for (LivingEntity target : this.level()
            .getEntitiesOfClass(LivingEntity.class, area, entity -> entity != this
                    && !(entity instanceof VilgaxDroneEntity) && entity.isAlive())) {
            Vec3 away = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            if (away.lengthSqr() < 1.0E-5) {
                away = new Vec3(0, 0, 1);
            }
            target.hurt(damageSources().mobAttack(this), 8.0F);
            target.push(away.x * 1.6, 0.65, away.z * 1.6);
            target.hurtMarked = true;
        }
        this.level()
            .playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE,
                    net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 0.75F);
    }

    private void summonDrones() {
        int alive = 0;
        if (this.level() instanceof ServerLevel serverLevel) {
            for (net.minecraft.world.entity.Entity entity : serverLevel.getAllEntities()) {
                if (entity instanceof VilgaxDroneEntity drone && drone.isAlive()
                        && drone.belongsTo(getUUID())) {
                    alive++;
                }
            }
        }
        int count = Math.min(3, Math.max(0, 6 - alive));
        for (int i = 0; i < count; i++) {
            VilgaxDroneEntity drone =
                    EntityTypesInit.VILGAX_DRONE_ENTITY.get().create(this.level());
            if (drone == null) {
                continue;
            }
            drone.setVilgaxId(getUUID());
            drone.setPos(getX() + (this.random.nextDouble() - 0.5) * 5.0,
                    getY() + 1.0 + this.random.nextDouble() * 2.0,
                    getZ() + (this.random.nextDouble() - 0.5) * 5.0);
            if (getTarget() != null) {
                drone.setTarget(getTarget());
            }
            this.level().addFreshEntity(drone);
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof Player) {
            BossChatter.sayVariant(this, ChatFormatting.DARK_RED, "vilgax.player_kill", 2);
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && this.hurtAnimCooldown <= 0
                && this.beaconSummonDelay <= 0) {
            this.hurtAnimCooldown = 12;
            triggerAnim("reaction", "hurt");
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        BossChatter.sayVariant(this, ChatFormatting.DARK_RED, "vilgax.death", 2);
        if (this.level() instanceof ServerLevel serverLevel) {
            for (net.minecraft.world.entity.Entity entity : serverLevel.getAllEntities()) {
                if (entity instanceof VilgaxDroneEntity drone && drone.belongsTo(getUUID())) {
                    drone.discard();
                }
            }
        }
        super.die(source);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("phase", getPhase());
        tag.putInt("slam_cooldown", this.slamCooldown);
        tag.putInt("summon_cooldown", this.summonCooldown);
        tag.putInt("beacon_summon_delay", this.beaconSummonDelay);
        tag.putBoolean("chatter_arrival", this.arrivalLineSpoken);
        tag.putBoolean("chatter_phase", this.phaseLineSpoken);
        tag.putBoolean("chatter_low_health", this.lowHealthLineSpoken);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int phase = tag.getInt("phase");
        this.entityData.set(PHASE, phase == 2 ? 2 : 1);
        this.slamCooldown = tag.contains("slam_cooldown") ? tag.getInt("slam_cooldown") : 160;
        this.summonCooldown = tag.contains("summon_cooldown") ? tag.getInt("summon_cooldown") : 300;
        this.beaconSummonDelay = tag.getInt("beacon_summon_delay");
        this.arrivalLineSpoken = tag.getBoolean("chatter_arrival");
        this.phaseLineSpoken = tag.getBoolean("chatter_phase");
        this.lowHealthLineSpoken = tag.getBoolean("chatter_low_health");
        if (getPhase() == 2) {
            this.bossEvent.setColor(BossBarColor.PURPLE);
        }
        if (this.beaconSummonDelay > 0) {
            setInvisible(true);
            setNoAi(true);
            this.bossEvent.setVisible(false);
        }
    }

    /**
     * Chases the target and starts melee swings; the swing itself is the entity's state machine.
     */
    private static final class VilgaxAttackGoal extends Goal {
        private final VilgaxEntity vilgax;
        private int repath;

        VilgaxAttackGoal(VilgaxEntity vilgax) {
            this.vilgax = vilgax;
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.vilgax.getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void stop() {
            this.vilgax.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = this.vilgax.getTarget();
            if (target == null || this.vilgax.isAttacking()) {
                return;
            }
            this.vilgax.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.vilgax.isInMeleeReach(target, MELEE_START_REACH)) {
                this.vilgax.getNavigation().stop();
                if (this.vilgax.getSensing().hasLineOfSight(target)) {
                    this.vilgax.startMelee(target);
                }
            } else if (--this.repath <= 0) {
                this.repath = 4;
                this.vilgax.getNavigation().moveTo(target, 1.0);
            }
        }
    }
}
