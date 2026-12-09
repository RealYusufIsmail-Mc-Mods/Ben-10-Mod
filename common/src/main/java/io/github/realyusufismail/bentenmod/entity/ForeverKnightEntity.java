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

import java.util.EnumSet;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A Forever Knight: a hostile human knight in plate armour with a sword and shield. Knights spawn
 * at night in small patrols that follow their leader. A slash is a short state machine (wind-up,
 * strike, recovery) and a block raises the shield for a while, cutting frontal melee and projectile
 * damage.
 */
public class ForeverKnightEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.forever_knight.idle");
    private static final RawAnimation WALK =
            RawAnimation.begin().thenLoop("animation.forever_knight.walk");
    private static final RawAnimation RUN =
            RawAnimation.begin().thenLoop("animation.forever_knight.run");
    private static final RawAnimation SLASH =
            RawAnimation.begin().thenPlay("animation.forever_knight.slash");
    private static final RawAnimation BLOCK =
            RawAnimation.begin().thenPlay("animation.forever_knight.block");
    private static final RawAnimation HURT =
            RawAnimation.begin().thenPlay("animation.forever_knight.hurt");

    /** Blocks per tick the walk clip was authored for (speed 0.23 * the 0.6 ground factor). */
    private static final double WALK_CLIP_SPEED = 0.138;
    /** Blocks per tick the run clip was authored for (chase speed 1.15 x walk). */
    private static final double RUN_CLIP_SPEED = 0.16;
    /** A slash may land a little beyond the distance that started it. */
    private static final double STRIKE_REACH_FACTOR = 1.6;
    /** Damage left over from a blocked frontal melee or projectile hit. */
    public static final float BLOCKED_DAMAGE_FACTOR = 0.4F;
    /** Ticks between the end of one block and the next chance to start another. */
    public static final int BLOCK_COOLDOWN_TICKS = 100;

    /**
     * An attack is a short state machine: wind-up (the client plays the anticipation clip, nothing
     * is hurt yet), the strike on the last wind-up tick, then recovery. A block is all "wind-up":
     * the shield stays raised for its length. Lengths match the clips from
     * tools/alien-gen/export_creatures.py.
     */
    public enum AttackKind {
        NONE(0, 0),
        SLASH(10, 10),
        BLOCK(30, 0);

        public final int windUpTicks;
        public final int recoveryTicks;

        AttackKind(int windUpTicks, int recoveryTicks) {
            this.windUpTicks = windUpTicks;
            this.recoveryTicks = recoveryTicks;
        }
    }

    /** The group a patrol shares while it spawns: its first member leads. */
    private static final class PatrolGroup implements SpawnGroupData {
        private final ForeverKnightEntity leader;

        private PatrolGroup(ForeverKnightEntity leader) {
            this.leader = leader;
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private AttackKind attackKind = AttackKind.NONE;
    private int attackTicks;
    private int blockCooldown;
    @Nullable
    private ForeverKnightEntity leader;

    public ForeverKnightEntity(EntityType<? extends ForeverKnightEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.FOLLOW_RANGE, 32)
            .add(Attributes.MOVEMENT_SPEED, 0.23)
            .add(Attributes.ATTACK_DAMAGE, 6)
            .add(Attributes.ARMOR, 4)
            .add(Attributes.MAX_HEALTH, 30);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distToTargetSqr) {
                // the slash starts here; the damage lands after the wind-up (tickAttack)
                if (!isShieldUp() && distToTargetSqr <= getAttackReachSqr(target)) {
                    startSlash(target);
                }
            }
        });
        this.goalSelector.addGoal(4, new FollowLeaderGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1,
                new HurtByTargetGoal(this, ForeverKnightEntity.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        super.registerGoals();
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            MobSpawnType spawnType, @Nullable SpawnGroupData groupData, @Nullable CompoundTag tag) {
        if (groupData instanceof PatrolGroup group) {
            this.leader = group.leader;
        } else {
            this.leader = this;
            groupData = new PatrolGroup(this);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData, tag);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        tickAttack();
        if (this.blockCooldown > 0 && !isShieldUp()) {
            this.blockCooldown--;
        }
        LivingEntity target = getTarget();
        if (target != null && target.isAlive() && !isAttacking() && this.blockCooldown == 0
                && distanceToSqr(target) <= 36.0 && this.random.nextInt(30) == 0) {
            startBlock();
        }
    }

    // ------------------------------------------------------------------ animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5, this::movementAnimation)
            .setAnimationSpeedHandler(ForeverKnightEntity::locomotionSpeed));
        controllers.add(new AnimationController<>(this, "reaction", 1, state -> PlayState.STOP)
            .triggerableAnim("hurt", HURT));
        controllers.add(new AnimationController<>(this, "attack", 2, state -> PlayState.STOP)
            .triggerableAnim("slash", SLASH)
            .triggerableAnim("block", BLOCK));
    }

    private static double horizontalSpeed(ForeverKnightEntity knight) {
        return Math.hypot(knight.getX() - knight.xo, knight.getZ() - knight.zo);
    }

    private static boolean running(ForeverKnightEntity knight) {
        return horizontalSpeed(knight) > (WALK_CLIP_SPEED + RUN_CLIP_SPEED) / 2.0;
    }

    private static double locomotionSpeed(ForeverKnightEntity knight) {
        double speed = horizontalSpeed(knight);
        if (speed < 0.01) {
            return 1.0;
        }
        double clip = running(knight) ? RUN_CLIP_SPEED : WALK_CLIP_SPEED;
        return Math.max(0.5, Math.min(2.2, speed / clip));
    }

    private PlayState movementAnimation(AnimationState<ForeverKnightEntity> state) {
        if (horizontalSpeed(this) < 0.01) {
            return state.setAndContinue(IDLE);
        }
        return state.setAndContinue(running(this) ? RUN : WALK);
    }

    // ------------------------------------------------------------------ attacks

    public AttackKind getAttackKind() {
        return this.attackKind;
    }

    public boolean isAttacking() {
        return this.attackKind != AttackKind.NONE;
    }

    /** True while the shield is up. */
    public boolean isShieldUp() {
        return this.attackKind == AttackKind.BLOCK;
    }

    /** Starts a slash at the target if the knight is free. */
    public boolean startSlash(LivingEntity target) {
        if (isAttacking() || target == null || !target.isAlive() || this.level().isClientSide) {
            return false;
        }
        setTarget(target);
        return startAttack(AttackKind.SLASH);
    }

    /** Raises the shield for {@link AttackKind#BLOCK} ticks if the knight is free. */
    public boolean startBlock() {
        return startAttack(AttackKind.BLOCK);
    }

    /**
     * Begins an attack: the clip starts now on every client, the damage lands after the wind-up.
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
        if (this.attackKind == AttackKind.SLASH
                && this.attackTicks == this.attackKind.windUpTicks) {
            resolveSlash(target);
        }
        if (this.attackTicks >= this.attackKind.windUpTicks + this.attackKind.recoveryTicks) {
            if (this.attackKind == AttackKind.BLOCK) {
                this.blockCooldown = BLOCK_COOLDOWN_TICKS;
            }
            this.attackKind = AttackKind.NONE;
            this.attackTicks = 0;
        }
    }

    /** The wind-up is over: land the strike, but only on what is still within reach. */
    private void resolveSlash(LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return;
        }
        double reach = getBbWidth() * 2.0F * getBbWidth() * 2.0F + target.getBbWidth();
        if (distanceToSqr(target) <= reach * STRIKE_REACH_FACTOR) {
            doHurtTarget(target);
        }
    }

    // ------------------------------------------------------------------ blocking

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isShieldUp() && !this.level().isClientSide && blocks(source)) {
            amount *= BLOCKED_DAMAGE_FACTOR;
            this.level()
                .playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, getSoundSource(),
                        1.0F, 0.9F + this.random.nextFloat() * 0.2F);
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && !isAttacking()) {
            triggerAnim("reaction", "hurt");
        }
        return hurt;
    }

    /** The raised shield stops melee blows and projectiles that come from in front. */
    private boolean blocks(DamageSource source) {
        boolean melee = source.getDirectEntity() instanceof LivingEntity;
        if (!melee && !source.is(DamageTypeTags.IS_PROJECTILE)) {
            return false;
        }
        Vec3 from = source.getSourcePosition();
        if (from == null) {
            return false;
        }
        Vec3 toSource = from.subtract(position()).multiply(1.0, 0.0, 1.0);
        Vec3 facing = getViewVector(1.0F).multiply(1.0, 0.0, 1.0);
        if (toSource.lengthSqr() < 1.0E-6 || facing.lengthSqr() < 1.0E-6) {
            return true;
        }
        return toSource.normalize().dot(facing.normalize()) > 0.0;
    }

    // ------------------------------------------------------------------ patrol

    /** The knight a patrol follows. A lone knight, or one whose leader fell, leads itself. */
    @Nullable
    public ForeverKnightEntity getLeader() {
        return this.leader;
    }

    public void setLeader(@Nullable ForeverKnightEntity leader) {
        this.leader = leader;
    }

    private final class FollowLeaderGoal extends Goal {
        private int repathDelay;

        private FollowLeaderGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean follows() {
            if (leader == null || leader == ForeverKnightEntity.this || !leader.isAlive()) {
                return false;
            }
            return getTarget() == null && !isAttacking();
        }

        @Override
        public boolean canUse() {
            return follows() && distanceToSqr(leader) > 36.0;
        }

        @Override
        public boolean canContinueToUse() {
            return follows() && distanceToSqr(leader) > 9.0;
        }

        @Override
        public void start() {
            this.repathDelay = 0;
        }

        @Override
        public void tick() {
            if (this.repathDelay-- <= 0 && leader != null) {
                getNavigation().moveTo(leader, 1.0);
                this.repathDelay = 10;
            }
        }
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VINDICATOR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.6F, 1.0F);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
