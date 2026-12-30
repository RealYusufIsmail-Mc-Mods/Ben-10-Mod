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
import io.github.realyusufismail.bentenmod.entity.animation.LocomotionController.Gait;
import io.github.realyusufismail.bentenmod.mission.MissionMenu;
import io.github.realyusufismail.bentenmod.mission.MissionSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * The Plumber officer at a wrecked outpost, who hands out missions. He never leaves his post for
 * long, never fights, and monsters leave him alone.
 */
public class PlumberEntity extends PathfinderMob implements GeoEntity {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.plumber.idle");
    private static final RawAnimation WALK =
            RawAnimation.begin().thenLoop("animation.plumber.walk");
    private static final RawAnimation TALK =
            RawAnimation.begin().thenPlay("animation.plumber.talk");
    private static final RawAnimation SALUTE =
            RawAnimation.begin().thenPlay("animation.plumber.salute");

    /** Blocks per tick the walk clip was authored for. */
    private static final double WALK_CLIP_SPEED = 0.09;
    /** How far from his post he may be before he is put back. */
    public static final double LEASH_RANGE = 8.0;
    /** He strolls and walks back within this much of the post. */
    private static final int STROLL_RANGE = 5;
    private static final double GREET_RANGE = 6.0;
    private static final int GREET_AGAIN_TICKS = 6000;
    /** Ticks without being hurt before he heals. */
    private static final int OUT_OF_COMBAT_TICKS = 100;
    private static final int TALK_TICKS = 40;
    private static final int LINES = 3;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<UUID, Integer> greeted = new WeakHashMap<>();
    @Nullable
    private BlockPos post;
    private int lastHurtTick = -OUT_OF_COMBAT_TICKS;
    private int talkTicks;
    @Nullable
    private Player talkingTo;

    public PlumberEntity(EntityType<? extends PlumberEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 40)
            .add(Attributes.ARMOR, 10)
            .add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
            .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1.0));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    public BlockPos getPost() {
        return post;
    }

    public void setPost(BlockPos pos) {
        this.post = pos.immutable();
        restrictTo(this.post, STROLL_RANGE);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (post == null) {
            setPost(blockPosition());
        }
        if (talkTicks > 0) {
            talkTicks--;
            getNavigation().stop();
            if (talkingTo != null) {
                getLookControl().setLookAt(talkingTo, 30.0F, 30.0F);
            }
        }
        if (tickCount % 20 == 0) {
            if (distanceToSqr(post.getX() + 0.5, post.getY(), post.getZ() + 0.5) > LEASH_RANGE
                    * LEASH_RANGE || getY() < post.getY() - 4) {
                returnToPost();
            }
            if (getHealth() < getMaxHealth() && tickCount - lastHurtTick >= OUT_OF_COMBAT_TICKS) {
                heal(1.0F);
            }
            greetArrivals();
        }
    }

    /** Puts him on the nearest safe spot beside the post. */
    private void returnToPost() {
        BlockPos spot = standingSpot(level(), post);
        getNavigation().stop();
        fallDistance = 0;
        setDeltaMovement(0, 0, 0);
        teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
    }

    /** Somewhere to stand next to a post, or on top of it when everything around is gone. */
    public static BlockPos standingSpot(Level level, BlockPos post) {
        for (int range = 1; range <= 2; range++) {
            for (BlockPos pos : BlockPos.betweenClosed(post.offset(-range, -1, -range),
                    post.offset(range, 1, range))) {
                if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir()
                        && level.getBlockState(pos.below()).isSolid()) {
                    return pos.immutable();
                }
            }
        }
        return post.above();
    }

    private void greetArrivals() {
        for (Player player : level().players()) {
            if (player instanceof ServerPlayer near && !near.isSpectator()
                    && distanceToSqr(near) <= GREET_RANGE * GREET_RANGE && hasLineOfSight(near)) {
                Integer last = greeted.get(near.getUUID());
                if (last == null || tickCount - last >= GREET_AGAIN_TICKS) {
                    greeted.put(near.getUUID(), tickCount);
                    talkTo(near);
                    say(near, "greet");
                    triggerAnim("action", "salute");
                }
            }
        }
    }

    private void talkTo(Player player) {
        talkingTo = player;
        talkTicks = TALK_TICKS;
    }

    /** Says one of the variants of a line to one player. */
    private void say(ServerPlayer player, String line) {
        int variant = random.nextInt(LINES) + 1;
        player.sendSystemMessage(Component.empty()
            .append(getDisplayName().copy().withStyle(ChatFormatting.GREEN))
            .append(": ")
            .append(Component.translatable("dialogue.bentenmod.plumber." + line + "." + variant)));
    }

    /** A player took a mission from him. */
    public void accepted(ServerPlayer player) {
        talkTo(player);
        say(player, "accept");
        triggerAnim("action", "talk");
    }

    /** A player turned a mission in. */
    public void rewarded(ServerPlayer player) {
        talkTo(player);
        say(player, "turn_in");
        triggerAnim("action", "salute");
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            talkTo(player);
            triggerAnim("action", "talk");
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, ignored) -> new MissionMenu(id, inventory, this),
                    Component.translatable("screen.bentenmod.missions")));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt) {
            lastHurtTick = tickCount;
        }
        return hurt;
    }

    /** A Plumber who has fallen is not replaced. */
    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level && post != null) {
            MissionSavedData.get(level).addOutpost(post);
        }
        super.die(source);
    }

    /** Monsters do not pick him as a target. */
    @Override
    public boolean canBeSeenAsEnemy() {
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
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (post != null) {
            tag.putLong("Post", post.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Post", Tag.TAG_LONG)) {
            setPost(BlockPos.of(tag.getLong("Post")));
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new LocomotionController<>(this, "move", 5, IDLE,
                Gait.onFoot(WALK, WALK_CLIP_SPEED)));
        controllers.add(new ActionController<>(this, "action", 4).triggerableAnim("talk", TALK)
            .triggerableAnim("salute", SALUTE));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
