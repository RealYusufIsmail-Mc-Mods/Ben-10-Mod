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
package io.github.realyusufismail.bentenmod.omnitrix;

import io.github.realyusufismail.bentenmod.alien.power.PowerTypes;
import io.github.realyusufismail.bentenmod.core.init.TagsInit;
import io.github.realyusufismail.bentenmod.entity.VilgaxDroneEntity;
import io.github.realyusufismail.bentenmod.entity.part.PartSearch;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Upgrade's second power. A machine mob he takes over fights for him while the power runs; nothing
 * about it is written on the mob, so a reload leaves an ordinary machine. A furnace he reaches into
 * finishes its item at once.
 */
public final class TakeOver {
    static final double RANGE = 8.0;
    static final int TICKS = 400;
    private static final double HOSTILE_RANGE = 16.0;
    private static final double LEASH_RANGE = 32.0;
    private static final double FOLLOW_DISTANCE = 4.0;
    private static final double SPEED = 1.2;
    /** A hit this recent still says what he wants attacked. */
    private static final int RECENT_TICKS = 100;
    /** The data slots of a furnace menu. */
    private static final int LIT_TIME = 0;
    private static final int COOK_TIME = 2;
    private static final int COOK_TIME_TOTAL = 3;
    private static final DustParticleOptions MARK =
            new DustParticleOptions(new Vector3f(0.2F, 1.0F, 0.3F), 1.2F);

    /** Who holds each taken-over mob, for as long as the power runs. */
    private static final Map<Entity, Machine> CONTROLLED = new IdentityHashMap<>();

    private TakeOver() {}

    /** False when there is nothing there to take over. */
    static boolean use(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(RANGE));
        // grass and torches are no wall between him and a mob, but a furnace is picked as seen
        BlockHitResult wall = clip(player, eye, end, ClipContext.Block.COLLIDER);
        Vec3 limit = wall.getType() == HitResult.Type.MISS ? end : wall.getLocation();
        BlockHitResult block = clip(player, eye, end, ClipContext.Block.OUTLINE);
        PartSearch.Struck struck = OmnitrixPowerService.rayEntity(player, eye, limit);
        if (struck != null) {
            if (struck.target() instanceof Mob mob && controllable(mob)) {
                LastingPowers.start(player, PowerTypes.TAKE_OVER, TICKS, new Machine(player, mob));
                OmnitrixPowerService.particleLine(level, eye.add(0, -0.4, 0), struck.point(), MARK);
                StrikeMoves.sound(player, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.8F);
                return true;
            }
        } else if (block.getType() != HitResult.Type.MISS && level
            .getBlockEntity(block.getBlockPos()) instanceof AbstractFurnaceBlockEntity furnace) {
            return finish(player, block.getBlockPos(), furnace);
        }
        refuse(player, "message.bentenmod.take_over_refused");
        return false;
    }

    private static BlockHitResult clip(ServerPlayer player, Vec3 from, Vec3 to,
            ClipContext.Block shapes) {
        return player.serverLevel()
            .clip(new ClipContext(from, to, shapes, ClipContext.Fluid.NONE, player));
    }

    private static boolean controllable(Mob mob) {
        // an iron golem never gives ground, so only the tag for bosses and fixed things counts
        return mob.getType().is(TagsInit.EntityTypes.CONTROLLABLE_MACHINES)
                && !mob.getType().is(TagsInit.EntityTypes.UNSHAKABLE)
                && !CONTROLLED.containsKey(mob);
    }

    private static void refuse(ServerPlayer player, String message) {
        player.displayClientMessage(Component.translatable(message), true);
    }

    /**
     * One tick of the furnace's own cooking, with the fire and the progress set so that the item is
     * done on it. Recipes, output room and experience are therefore the furnace's.
     */
    private static boolean finish(ServerPlayer player, BlockPos pos,
            AbstractFurnaceBlockEntity furnace) {
        ServerLevel level = player.serverLevel();
        if (!level.mayInteract(player, pos)) {
            refuse(player, "message.bentenmod.take_over_refused");
            return false;
        }
        // null for a locked furnace, which says so itself
        AbstractContainerMenu menu = furnace.createMenu(0, player.getInventory(), player);
        if (menu == null) {
            return false;
        }
        int input = furnace.getItem(0).getCount();
        if (!(menu instanceof AbstractFurnaceMenu) || input == 0) {
            refuse(player, "message.bentenmod.take_over_furnace");
            return false;
        }
        CompoundTag before = furnace.saveWithoutMetadata();
        int total = Math.max(1, before.getInt("CookTimeTotal"));
        menu.setData(COOK_TIME_TOTAL, total);
        menu.setData(COOK_TIME, total - 1);
        // two, as the tick burns one before it looks
        menu.setData(LIT_TIME, 2);
        AbstractFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), furnace);
        menu.setData(LIT_TIME, before.getInt("BurnTime"));
        if (furnace.getItem(0).getCount() == input) {
            menu.setData(COOK_TIME, before.getInt("CookTime"));
            menu.setData(COOK_TIME_TOTAL, before.getInt("CookTimeTotal"));
            refuse(player, "message.bentenmod.take_over_furnace");
            return false;
        }
        level.sendParticles(MARK, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 20, 0.45,
                0.45, 0.45, 0);
        StrikeMoves.sound(player, SoundEvents.FIRECHARGE_USE, 0.8F, 1.6F);
        return true;
    }

    /** Whether this player has taken this entity over. */
    static boolean controls(ServerPlayer player, Entity entity) {
        Machine machine = CONTROLLED.get(entity);
        return machine != null && machine.owner == player;
    }

    /** False for a blow a taken-over machine may not land. */
    static boolean allowsDamage(LivingEntity victim, DamageSource source) {
        Entity attacker = source.getEntity();
        if (attacker == null || victim.level().isClientSide) {
            return true;
        }
        Machine machine = CONTROLLED.get(attacker);
        return machine == null || !OmnitrixPowerService.protects(machine.owner, victim)
                && !(victim instanceof Player other && !machine.owner.canHarmPlayer(other));
    }

    /** Remembers what he hits and what hits him, which his machine goes after. */
    static void onHurt(LivingEntity victim, DamageSource source) {
        if (CONTROLLED.isEmpty() || !(source.getEntity() instanceof LivingEntity attacker)
                || attacker == victim) {
            return;
        }
        for (Machine machine : CONTROLLED.values()) {
            if (attacker == machine.owner) {
                machine.struck = victim;
            } else if (victim == machine.owner) {
                machine.attacker = attacker;
            }
        }
    }

    private static final class Machine implements LastingPowers.LastingPower {
        private final ServerPlayer owner;
        private final Mob mob;
        @Nullable
        private LivingEntity struck;
        @Nullable
        private LivingEntity attacker;

        private Machine(ServerPlayer owner, Mob mob) {
            this.owner = owner;
            this.mob = mob;
            if (owner.tickCount - owner.getLastHurtMobTimestamp() <= RECENT_TICKS) {
                this.struck = owner.getLastHurtMob();
            }
            this.attacker = owner.getLastHurtByMob();
        }

        @Override
        public boolean announced() {
            return true;
        }

        @Override
        public boolean step(ServerPlayer player, int age) {
            if (age == 0) {
                CONTROLLED.put(mob, this);
            }
            if (!mob.isAlive() || mob.isRemoved() || mob.level() != player.level()) {
                return false;
            }
            // a golem that he, or anything, has angered would otherwise turn on him; the target is
            // left, as it is set just below
            if (mob instanceof NeutralMob neutral) {
                neutral.setPersistentAngerTarget(null);
                neutral.setRemainingPersistentAngerTime(0);
                neutral.setLastHurtByMob(null);
            }
            // his own old grudges would put their target back over this one
            MobTargets.hold(mob);
            LivingEntity target = target(player);
            if (mob.getTarget() != target) {
                mob.setTarget(target);
            }
            if (age % 10 == 0) {
                steer(player, target);
            }
            // a drone's melee goal gives up whenever its path ends and then waits a second, long
            // enough for its dash to carry it past
            if (target != null && mob instanceof VilgaxDroneEntity drone
                    && drone.inStrikeReach(target)) {
                drone.startStrike(target);
            }
            if (age % 5 == 0) {
                player.serverLevel()
                    .sendParticles(MARK, mob.getX(), mob.getY() + mob.getBbHeight() + 0.3,
                            mob.getZ(), 3, 0.15, 0.1, 0.15, 0);
            }
            return true;
        }

        private void steer(ServerPlayer player, @Nullable LivingEntity target) {
            if (target != null) {
                mob.getNavigation().moveTo(target, SPEED);
            } else if (mob.distanceTo(player) > FOLLOW_DISTANCE) {
                mob.getNavigation().moveTo(player, SPEED);
            } else {
                mob.getNavigation().stop();
            }
        }

        /** What he last hit, else what last hit him, else the nearest hostile mob. */
        @Nullable
        private LivingEntity target(ServerPlayer player) {
            if (fair(player, struck)) {
                return struck;
            }
            if (fair(player, attacker)) {
                return attacker;
            }
            return player.serverLevel()
                .getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(HOSTILE_RANGE),
                        other -> other instanceof Enemy && fair(player, other)
                                && other.distanceTo(player) <= HOSTILE_RANGE)
                .stream()
                .sorted(Comparator.comparingDouble(player::distanceToSqr))
                // not one down a cave that neither of them knows of
                .filter(other -> mob.hasLineOfSight(other) || player.hasLineOfSight(other))
                .findFirst()
                .orElse(null);
        }

        private boolean fair(ServerPlayer player, @Nullable LivingEntity target) {
            if (target == null || target == mob || !target.isAlive() || target.isRemoved()
                    || target.level() != player.level() || target instanceof ArmorStand
                    || OmnitrixPowerService.protects(player, target)
                    || target.distanceTo(player) > LEASH_RANGE) {
                return false;
            }
            return !(target instanceof Player other)
                    || !other.isCreative() && !other.isSpectator() && player.canHarmPlayer(other);
        }

        @Override
        public void end(ServerPlayer player, boolean release) {
            CONTROLLED.remove(mob);
            MobTargets.release(mob);
            if (mob instanceof NeutralMob neutral) {
                neutral.stopBeingAngry();
            }
            mob.setTarget(null);
            mob.setLastHurtByMob(null);
            mob.getNavigation().stop();
        }
    }
}
