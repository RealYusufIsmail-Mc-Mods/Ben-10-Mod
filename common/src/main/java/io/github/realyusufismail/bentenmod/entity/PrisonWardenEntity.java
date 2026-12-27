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
import io.github.realyusufismail.bentenmod.entity.animation.ActionController;
import io.github.realyusufismail.bentenmod.entity.animation.DeathCollapse;
import io.github.realyusufismail.bentenmod.entity.animation.LocomotionController;
import io.github.realyusufismail.bentenmod.entity.animation.LocomotionController.Gait;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class PrisonWardenEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.prison_warden.idle");
    private static final RawAnimation WALK =
            RawAnimation.begin().thenLoop("animation.prison_warden.walk");
    private static final RawAnimation ATTACK =
            RawAnimation.begin().thenPlay("animation.prison_warden.attack");
    private static final RawAnimation SUMMON =
            RawAnimation.begin().thenPlay("animation.prison_warden.summon");
    private static final RawAnimation DEATH =
            RawAnimation.begin().thenPlayAndHold("animation.prison_warden.death");
    /** Length of the death clip. */
    private static final int DEATH_TICKS = 30;
    private static final int SUMMON_INTERVAL = 20 * 20;
    private static final int MAX_PRISONERS = 4;
    /** Blocks per tick the walk clip was authored for (speed 0.24 * the 0.6 ground factor). */
    private static final double WALK_CLIP_SPEED = 0.127;
    /** A swing may land a little beyond the distance that started it. */
    private static final double STRIKE_REACH_FACTOR = 1.44;

    /**
     * An attack is a short state machine: wind-up (the client plays the anticipation clip, nothing
     * is hurt or summoned yet), the strike on the last wind-up tick, then recovery. Lengths match
     * the clips from tools/alien-gen/export_creatures.py.
     */
    public enum AttackKind {
        NONE(0, 0),
        ATTACK(12, 8),
        SUMMON(23, 7);

        public final int windUpTicks;
        public final int recoveryTicks;

        AttackKind(int windUpTicks, int recoveryTicks) {
            this.windUpTicks = windUpTicks;
            this.recoveryTicks = recoveryTicks;
        }
    }

    private AttackKind attackKind = AttackKind.NONE;
    private int attackTicks;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity." + BenTenMod.MOD_ID + ".prison_warden"),
            BossBarColor.RED, BossBarOverlay.PROGRESS);
    private int summonCooldown = SUMMON_INTERVAL;
    private boolean firstSightLineSpoken;
    private boolean summonLineSpoken;

    public PrisonWardenEntity(EntityType<? extends PrisonWardenEntity> type, Level level) {
        super(type, level);
        this.bossEvent.setDarkenScreen(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 40.0)
            .add(Attributes.MOVEMENT_SPEED, 0.24)
            .add(Attributes.ATTACK_DAMAGE, 10.0)
            .add(Attributes.ARMOR, 10.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
            .add(Attributes.MAX_HEALTH, 150.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {
                // the swing starts here; the damage lands after the wind-up (tickAttack)
                if (distToTargetSqr <= getAttackReachSqr(target)) {
                    startMelee(target);
                }
            }
        });
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        super.registerGoals();
    }

    @Override
    public void tick() {
        super.tick();
        this.bossEvent.setProgress(getHealth() / getMaxHealth());
        if (isDeadOrDying() || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!this.firstSightLineSpoken) {
            Player nearest = this.level().getNearestPlayer(this, 24.0);
            if (nearest != null) {
                this.firstSightLineSpoken = BossChatter.sayVariant(this, ChatFormatting.DARK_RED,
                        "warden.sighting", 2, nearest.getName());
            }
        }
        tickAttack();
        if (--this.summonCooldown <= 0) {
            if (isAttacking()) {
                this.summonCooldown = 10; // finish the swing first
            } else {
                startSummon(serverLevel);
                this.summonCooldown = SUMMON_INTERVAL;
            }
        }
    }

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
    }

    /** Starts a baton swing at the target if the warden is free. */
    public boolean startMelee(LivingEntity target) {
        if (isAttacking() || target == null || !target.isAlive() || this.level().isClientSide) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.ATTACK);
    }

    /** Starts the call for guards when there is room for them: they appear after the wind-up. */
    public boolean startSummon(ServerLevel serverLevel) {
        if (isAttacking() || prisonerRoom(serverLevel) <= 0) {
            return false;
        }
        return startAttack(AttackKind.SUMMON);
    }

    /**
     * Begins an attack: the clip starts now on every client, the effect lands after the wind-up.
     */
    private boolean startAttack(AttackKind kind) {
        if (isAttacking() || kind == AttackKind.NONE || this.level().isClientSide) {
            return false;
        }
        this.attackKind = kind;
        this.attackTicks = 0;
        getNavigation().stop();
        triggerAnim("attack", kind.name().toLowerCase(Locale.ROOT));
        return true;
    }

    private void tickAttack() {
        if (this.attackKind == AttackKind.NONE) {
            return;
        }
        LivingEntity target = getTarget();
        this.attackTicks++;
        getNavigation().stop();
        if (target != null) {
            getLookControl().setLookAt(target, 40.0F, 40.0F);
        }
        if (this.attackTicks == this.attackKind.windUpTicks) {
            resolveAttack(target);
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
        }
    }

    /** The wind-up is over: the baton lands on what is still in reach, or the guards appear. */
    private void resolveAttack(LivingEntity target) {
        switch (this.attackKind) {
            case ATTACK -> {
                if (target != null && target.isAlive()) {
                    double reach = getBbWidth() * 2.0F * getBbWidth() * 2.0F + target.getBbWidth();
                    if (distanceToSqr(target) <= reach * STRIKE_REACH_FACTOR) {
                        doHurtTarget(target);
                    }
                }
            }
            case SUMMON -> {
                if (this.level() instanceof ServerLevel serverLevel) {
                    summonPrisoners(serverLevel);
                }
            }
            default -> {
            }
        }
    }

    private int prisonerRoom(ServerLevel serverLevel) {
        int nearby =
                serverLevel
                    .getEntitiesOfClass(NullVoidPrisonerEntity.class,
                            getBoundingBox().inflate(32.0),
                            prisoner -> prisoner.isAlive()
                                    && prisoner.distanceToSqr(this) <= 1024.0)
                    .size();
        return Math.min(2, MAX_PRISONERS - nearby);
    }

    /** Spawns the guards now; the clip's slam is the cue, so callers go through startSummon. */
    public void summonPrisoners(ServerLevel serverLevel) {
        int count = prisonerRoom(serverLevel);
        if (count <= 0) {
            return;
        }
        if (!this.summonLineSpoken) {
            this.summonLineSpoken =
                    BossChatter.sayVariant(this, ChatFormatting.DARK_RED, "warden.summon", 2);
        }
        for (int i = 0; i < count; i++) {
            NullVoidPrisonerEntity prisoner =
                    EntityTypesInit.NULL_VOID_PRISONER.get().create(serverLevel);
            if (prisoner == null) {
                continue;
            }
            prisoner.moveTo(getX() + (this.random.nextDouble() - 0.5) * 6.0, getY(),
                    getZ() + (this.random.nextDouble() - 0.5) * 6.0,
                    this.random.nextFloat() * 360.0F, 0.0F);
            if (getTarget() != null) {
                prisoner.setTarget(getTarget());
            }
            serverLevel.addFreshEntity(prisoner);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            Vec3 knockback = living.position().subtract(position()).normalize().scale(0.65);
            living.push(knockback.x, 0.2, knockback.z);
            living.hurtMarked = true;
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 0));
        }
        return hit;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new LocomotionController<>(this, "move", 6, IDLE,
                Gait.onFoot(WALK, WALK_CLIP_SPEED)));
        controllers.add(new ActionController<>(this, "attack", 3).triggerableAnim("attack", ATTACK)
            .triggerableAnim("summon", SUMMON));
        controllers.add(DeathCollapse.controller(this, 3, DEATH));
    }

    @Override
    protected void tickDeath() {
        DeathCollapse.tick(this, DEATH_TICKS);
    }

    /** The falling body must not soak up swings meant for whoever is behind it. */
    @Override
    public boolean isPickable() {
        return super.isPickable() && !isDeadOrDying();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void die(DamageSource source) {
        BossChatter.sayVariant(this, ChatFormatting.DARK_RED, "warden.death", 2);
        if (level() instanceof ServerLevel server) {
            Component hint = Component.translatable("message.bentenmod.warden_defeated")
                .withStyle(ChatFormatting.GOLD);
            server.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(32.0))
                .forEach(player -> player.sendSystemMessage(hint));
        }
        this.bossEvent.removeAllPlayers();
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("summon_cooldown", this.summonCooldown);
        tag.putBoolean("chatter_sighting", this.firstSightLineSpoken);
        tag.putBoolean("chatter_summon", this.summonLineSpoken);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.summonCooldown =
                tag.contains("summon_cooldown") ? tag.getInt("summon_cooldown") : SUMMON_INTERVAL;
        this.firstSightLineSpoken = tag.getBoolean("chatter_sighting");
        this.summonLineSpoken = tag.getBoolean("chatter_summon");
        setPersistenceRequired();
    }
}
