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

import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.advancement.OmnitrixTriggers;
import io.github.realyusufismail.bentenmod.alien.AlienDefinition;
import io.github.realyusufismail.bentenmod.alien.power.AlienPower;
import io.github.realyusufismail.bentenmod.alien.power.PowerType;
import io.github.realyusufismail.bentenmod.alien.power.PowerTypes;
import io.github.realyusufismail.bentenmod.entity.part.HitboxPartEntity;
import io.github.realyusufismail.bentenmod.entity.part.PartSearch;
import io.github.realyusufismail.bentenmod.entity.part.PartedMob;
import io.github.realyusufismail.bentenmod.platform.Services;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Enemy;
import org.joml.Vector3f;
import java.util.Comparator;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.entity.CrystalShardEntity;
import io.github.realyusufismail.bentenmod.entity.DittoCloneEntity;
import io.github.realyusufismail.bentenmod.entity.SlimeSpitEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.Locale;
import java.util.UUID;
import java.util.Optional;
import java.util.stream.Stream;

/** Runs active alien powers and their server-side cooldowns. */
public final class OmnitrixPowerService {
    private static final Map<UUID, Long> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Long> SECONDARY_COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Long> LAST_READY_MESSAGE = new HashMap<>();
    /** When the second power key last asked: a held key asks every two ticks. */
    private static final Map<UUID, Long> LAST_SECOND_REQUEST = new HashMap<>();
    /** Requests closer together than this are one press still held down. */
    private static final int KEY_HELD_TICKS = 5;
    /** Players still holding the press that opened the shell. */
    private static final Set<UUID> OPENING_PRESS = new HashSet<>();
    private static final Map<UUID, Long> FALL_PROTECTION = new HashMap<>();
    /** Leaps not yet come down, and until when they are waited for. */
    private static final Map<UUID, Long> LEAP_FALLS = new HashMap<>();
    private static final Map<UUID, Long> PHASE_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> ROLL_UNTIL = new HashMap<>();
    private static final Map<UUID, Vec3> ROLL_DIRECTION = new HashMap<>();
    private static final Map<UUID, Set<Integer>> ROLL_HIT = new HashMap<>();
    private static final Map<UUID, Long> COSMIC_FIRES_AT = new HashMap<>();

    /** Alien clips started by a power; they share the Four Arms action packet. */
    /** How far ahead the crosshair is searched for something to converge on. */
    private static final double AIM_RANGE = 48.0;
    public static final int ACTION_COSMIC_CHARGE = 10;
    public static final int ACTION_HOWL = 11;
    public static final int ACTION_BANDAGE_GRAB = 12;
    public static final int ACTION_LIGHTNING_STRIKE = 13;
    public static final int ACTION_FIREBALL = 14;
    public static final int ACTION_SHARDS = 15;
    public static final int ACTION_SPIT = 16;
    public static final int ACTION_SLAM = 17;
    public static final int ACTION_DASH = 18;
    public static final int ACTION_POUNCE = 19;
    public static final int ACTION_BITE = 20;
    public static final int ACTION_PULSE = 21;
    public static final int ACTION_PHASE = 22;
    public static final int ACTION_ANALYSE = 23;
    public static final int ACTION_VINE_GRAB = 24;
    public static final int ACTION_SPLIT = 25;
    public static final int ACTION_EYE_BEAM = 26;
    public static final int ACTION_FLAME_JET = 27;
    public static final int ACTION_TAIL_SWEEP = 28;
    public static final int ACTION_STOMP = 29;
    public static final int ACTION_ICE_BEAM = 30;
    public static final int ACTION_SEED_BOMBS = 31;
    public static final int ACTION_TORNADO_SPIN = 32;
    /** No clip: it only shakes the stomper's screen as the foot lands. */
    public static final int ACTION_STOMP_LAND = 33;
    public static final int ACTION_LEAP = 34;
    public static final int ACTION_DIVE = 35;
    public static final int ACTION_SHELL_GUARD = 36;
    public static final int ACTION_CLIMB_AND_HIDE = 37;
    public static final int ACTION_SLIP_PAST = 38;
    public static final int ACTION_MAGNETIC_PULL = 39;
    public static final int ACTION_LEAP_LAND = 40;
    /** Ends the clip of a lasting power that stopped before its clip did. */
    public static final int ACTION_STOP = 41;
    public static final int ACTION_CRYSTAL_WALL = 42;
    public static final int ACTION_SCENT_TRACK = 43;
    public static final int ACTION_SCARE = 44;
    public static final int ACTION_TAKE_OVER = 45;
    public static final int ACTION_RECALL_CLONES = 46;
    /** The clip each power plays as it goes off. Powers that wind up send their own action. */
    private static final Map<ResourceLocation, Integer> POWER_ACTIONS =
            Map.ofEntries(Map.entry(PowerTypes.FIREBALL.id(), ACTION_FIREBALL),
                    Map.entry(PowerTypes.CRYSTAL_SHARD_VOLLEY.id(), ACTION_SHARDS),
                    Map.entry(PowerTypes.SLIME_SPIT.id(), ACTION_SPIT),
                    Map.entry(PowerTypes.GROUND_SLAM.id(), ACTION_SLAM),
                    Map.entry(PowerTypes.DASH.id(), ACTION_DASH),
                    Map.entry(PowerTypes.POUNCE.id(), ACTION_POUNCE),
                    Map.entry(PowerTypes.LUNGE_BITE.id(), ACTION_BITE),
                    Map.entry(PowerTypes.EMP_PULSE.id(), ACTION_PULSE),
                    Map.entry(PowerTypes.PHASE.id(), ACTION_PHASE),
                    Map.entry(PowerTypes.ANALYSE.id(), ACTION_ANALYSE),
                    Map.entry(PowerTypes.VINE_GRAB.id(), ACTION_VINE_GRAB),
                    Map.entry(PowerTypes.DITTO_SPLIT.id(), ACTION_SPLIT),
                    Map.entry(PowerTypes.EYE_BEAM.id(), ACTION_EYE_BEAM),
                    Map.entry(PowerTypes.THUNDER_CLAP.id(), FourArmsMoves.ACTION_CLAP),
                    Map.entry(PowerTypes.FLAME_JET.id(), ACTION_FLAME_JET),
                    Map.entry(PowerTypes.TAIL_SWEEP.id(), ACTION_TAIL_SWEEP),
                    Map.entry(PowerTypes.STOMP.id(), ACTION_STOMP),
                    Map.entry(PowerTypes.ICE_BEAM.id(), ACTION_ICE_BEAM),
                    Map.entry(PowerTypes.SEED_BOMBS.id(), ACTION_SEED_BOMBS),
                    Map.entry(PowerTypes.TORNADO_SPIN.id(), ACTION_TORNADO_SPIN),
                    Map.entry(PowerTypes.LEAP.id(), ACTION_LEAP),
                    Map.entry(PowerTypes.DIVE.id(), ACTION_DIVE),
                    Map.entry(PowerTypes.SHELL_GUARD.id(), ACTION_SHELL_GUARD),
                    Map.entry(PowerTypes.CLIMB_AND_HIDE.id(), ACTION_CLIMB_AND_HIDE),
                    Map.entry(PowerTypes.SLIP_PAST.id(), ACTION_SLIP_PAST),
                    Map.entry(PowerTypes.MAGNETIC_PULL.id(), ACTION_MAGNETIC_PULL),
                    Map.entry(PowerTypes.CRYSTAL_WALL.id(), ACTION_CRYSTAL_WALL),
                    Map.entry(PowerTypes.SCENT_TRACK.id(), ACTION_SCENT_TRACK),
                    Map.entry(PowerTypes.SCARE.id(), ACTION_SCARE),
                    Map.entry(PowerTypes.TAKE_OVER.id(), ACTION_TAKE_OVER),
                    Map.entry(PowerTypes.RECALL_CLONES.id(), ACTION_RECALL_CLONES));
    /** Way Big's arms stay crossed for a second before the ray leaves. */
    public static final int COSMIC_CHARGE_TICKS = 20;
    public static final double COSMIC_RAY_RANGE = 48.0;
    public static final double HOWL_RANGE = 12.0;
    public static final double BANDAGE_RANGE = 16.0;
    public static final double LIGHTNING_RANGE = 20.0;
    private static final double LIGHTNING_CHAIN_RANGE = 5.0;

    /** Cannonbolt's roll lasts 1.5 seconds. */
    public static final int ROLL_TICKS = 30;
    private static final double ROLL_SPEED = 1.35;
    /** Wildvine's tendril reach in blocks. */
    public static final double VINE_RANGE = 16.0;
    /** How far Ditto's clones are looked for, and the health a whole one gives back. */
    private static final double CLONE_RANGE = 64.0;
    private static final float CLONE_HEALTH = 3.0F;
    /** Eye Guy's beam reach in blocks. */
    public static final double EYE_BEAM_RANGE = 24.0;

    private OmnitrixPowerService() {}

    public static boolean use(ServerPlayer player) {
        return use(player, false);
    }

    /** Uses the primary power, or the second power when {@code secondary} is true. */
    public static boolean use(ServerPlayer player, boolean secondary) {
        if (!player.isAlive() || player.isSpectator()) {
            return false;
        }
        // at a Rustbucket's wheel the keys work its weapons, and no Omnitrix state changes
        if (player.getVehicle() instanceof RustbucketEntity vehicle
                && RustbucketEntity.isAtWheel(player)) {
            vehicle.useWeapon(player, secondary);
            return false;
        }
        AlienDefinition definition = OmnitrixService.activeDefinition(player).orElse(null);
        if (definition == null) {
            return false;
        }
        var chosen = secondary ? definition.secondaryPower() : definition.power();
        if (chosen.isEmpty()) {
            return false;
        }
        if (player.getVehicle() instanceof RustbucketEntity) {
            player.displayClientMessage(net.minecraft.network.chat.Component
                .translatable("message.bentenmod.rustbucket_no_powers"), true);
            return false;
        }
        Map<UUID, Long> cooldowns = secondary ? SECONDARY_COOLDOWNS : COOLDOWNS;
        AlienPower power = chosen.orElseThrow();
        long now = player.serverLevel().getServer().overworld().getGameTime();
        if (secondary) {
            Long last = LAST_SECOND_REQUEST.put(player.getUUID(), now);
            boolean held = last != null && now - last <= KEY_HELD_TICKS;
            if (!held) {
                OPENING_PRESS.remove(player.getUUID());
            }
            // pressed again, the key opens the shell early, at no further cost
            if (LastingPowers.isRunning(player, PowerTypes.SHELL_GUARD)) {
                if (!held) {
                    LastingPowers.stop(player, true);
                    OPENING_PRESS.add(player.getUUID());
                }
                return false;
            }
            if (OPENING_PRESS.contains(player.getUUID())) {
                return false;
            }
        }
        long cooldownUntil = cooldowns.getOrDefault(player.getUUID(), 0L);
        if (cooldownUntil > now) {
            long remaining = cooldownUntil - now;
            if (remaining > 20
                    && now - LAST_READY_MESSAGE.getOrDefault(player.getUUID(), -20L) >= 20) {
                String seconds = String.format(Locale.ROOT, "%.1f", remaining / 20.0);
                player.displayClientMessage(
                        net.minecraft.network.chat.Component.translatable(
                                "message.bentenmod.power_ready_in",
                                net.minecraft.network.chat.Component.translatable(
                                        "power.bentenmod." + power.type().getPath()),
                                seconds),
                        true);
                LAST_READY_MESSAGE.put(player.getUUID(), now);
            }
            return false;
        }
        if (!activate(player, player.serverLevel(), power, now)) {
            return false;
        }
        Integer clip = POWER_ACTIONS.get(power.type());
        if (clip != null) {
            action(player, clip);
        }
        cooldowns.put(player.getUUID(), now + power.cooldownTicks());
        LAST_READY_MESSAGE.remove(player.getUUID());
        OmnitrixTriggers.POWER_USED.trigger(player, power.type());
        if (secondary) {
            OmnitrixTriggers.EVENT.trigger(player, OmnitrixTriggers.EVENT_SECOND_POWER);
        }
        return true;
    }

    public static long secondaryCooldownUntil(ServerPlayer player) {
        return SECONDARY_COOLDOWNS.getOrDefault(player.getUUID(), 0L);
    }

    public static long cooldownUntil(ServerPlayer player) {
        return COOLDOWNS.getOrDefault(player.getUUID(), 0L);
    }

    /** When the running second power ends, for the client; 0 when there is none to tell of. */
    public static long secondPowerUntil(ServerPlayer player) {
        return LastingPowers.until(player);
    }

    static void protectFall(ServerPlayer player, int ticks) {
        long now = player.serverLevel().getServer().overworld().getGameTime();
        FALL_PROTECTION.merge(player.getUUID(), now + ticks, Math::max);
    }

    static void protectLeap(ServerPlayer player, int maxTicks) {
        long now = player.serverLevel().getServer().overworld().getGameTime();
        LEAP_FALLS.put(player.getUUID(), now + maxTicks);
    }

    static boolean isLeapFalling(ServerPlayer player) {
        return LEAP_FALLS.containsKey(player.getUUID());
    }

    public static void tick(ServerPlayer player, long now) {
        UUID playerId = player.getUUID();
        LastingPowers.tick(player);
        Long leapUntil = LEAP_FALLS.get(playerId);
        // a leap that ran out of time may still be on its way down
        if (leapUntil != null && !LastingPowers.isRunning(player, PowerTypes.LEAP)) {
            if (now < leapUntil && !AirPowers.isDown(player)) {
                player.resetFallDistance();
            } else {
                LEAP_FALLS.remove(playerId);
            }
        }
        Long fallUntil = FALL_PROTECTION.get(playerId);
        if (fallUntil != null) {
            if (now < fallUntil) {
                player.fallDistance = 0;
            } else {
                FALL_PROTECTION.remove(playerId);
            }
        }

        Long phaseUntil = PHASE_UNTIL.get(playerId);
        if (phaseUntil != null) {
            if (now < phaseUntil) {
                AABB bounds = player.getBoundingBox().inflate(48);
                player.serverLevel()
                    .getEntitiesOfClass(Mob.class, bounds, mob -> mob.getTarget() == player)
                    .forEach(mob -> mob.setTarget(null));
            } else {
                PHASE_UNTIL.remove(playerId);
            }
        }

        Long rollUntil = ROLL_UNTIL.get(playerId);
        if (rollUntil != null && (now >= rollUntil || !rollStep(player))) {
            endRoll(player);
        }

        Long firesAt = COSMIC_FIRES_AT.get(playerId);
        if (firesAt != null) {
            chargeStep(player, now, firesAt);
        }

        Long cooldownUntil = COOLDOWNS.get(playerId);
        if (cooldownUntil != null && now >= cooldownUntil) {
            COOLDOWNS.remove(playerId);
        }
        Long secondaryUntil = SECONDARY_COOLDOWNS.get(playerId);
        if (secondaryUntil != null && now >= secondaryUntil) {
            SECONDARY_COOLDOWNS.remove(playerId);
        }
    }

    public static void forget(ServerPlayer player) {
        UUID playerId = player.getUUID();
        LastingPowers.stop(player, false);
        COOLDOWNS.remove(playerId);
        SECONDARY_COOLDOWNS.remove(playerId);
        LAST_READY_MESSAGE.remove(playerId);
        LAST_SECOND_REQUEST.remove(playerId);
        OPENING_PRESS.remove(playerId);
        FALL_PROTECTION.remove(playerId);
        LEAP_FALLS.remove(playerId);
        PHASE_UNTIL.remove(playerId);
        ROLL_UNTIL.remove(playerId);
        ROLL_DIRECTION.remove(playerId);
        ROLL_HIT.remove(playerId);
        COSMIC_FIRES_AT.remove(playerId);
    }

    /**
     * Ends a roll, a charging ray or a lasting second power early (revert, timeout, fail-safe,
     * death, respawn, another dimension). Safe when none is running.
     */
    public static void cancelOngoing(ServerPlayer player) {
        LastingPowers.stop(player, true);
        LEAP_FALLS.remove(player.getUUID());
        COSMIC_FIRES_AT.remove(player.getUUID());
        if (ROLL_UNTIL.containsKey(player.getUUID())) {
            endRoll(player);
        }
    }

    /** Whether a second power that lasts is still going, or still winding up. */
    public static boolean isSecondPowerRunning(ServerPlayer player) {
        return LastingPowers.isRunning(player);
    }

    /** The clip action sent as a power is used, or null when the power sends its own. */
    @Nullable
    public static Integer actionFor(ResourceLocation power) {
        return POWER_ACTIONS.get(power);
    }

    /** Whether Way Big is charging the ray. */
    public static boolean isChargingCosmicRay(ServerPlayer player) {
        return COSMIC_FIRES_AT.containsKey(player.getUUID());
    }

    /** Whether the player is part-way through a Cannonbolt roll. */
    public static boolean isRolling(ServerPlayer player) {
        return ROLL_UNTIL.containsKey(player.getUUID());
    }

    private static boolean activate(ServerPlayer player, ServerLevel level, AlienPower power,
            long now) {
        if (power.type().equals(PowerTypes.FIREBALL.id())) {
            fireball(player, level);
        } else if (power.type().equals(PowerTypes.GROUND_SLAM.id())) {
            groundSlam(player, level);
        } else if (power.type().equals(PowerTypes.DASH.id())) {
            dash(player, now);
        } else if (power.type().equals(PowerTypes.CRYSTAL_SHARD_VOLLEY.id())) {
            shardVolley(player, level);
        } else if (power.type().equals(PowerTypes.SLIME_SPIT.id())) {
            slimeSpit(player, level);
        } else if (power.type().equals(PowerTypes.POUNCE.id())) {
            pounce(player, level);
        } else if (power.type().equals(PowerTypes.LUNGE_BITE.id())) {
            lungeBite(player, level);
        } else if (power.type().equals(PowerTypes.EMP_PULSE.id())) {
            empPulse(player, level);
        } else if (power.type().equals(PowerTypes.PHASE.id())) {
            phase(player, now);
        } else if (power.type().equals(PowerTypes.ANALYSE.id())) {
            analyse(player, level);
        } else if (power.type().equals(PowerTypes.CANNON_ROLL.id())) {
            cannonRoll(player, now);
        } else if (power.type().equals(PowerTypes.VINE_GRAB.id())) {
            return vineGrab(player, level, now) || refuse(player, "message.bentenmod.grab_missed");
        } else if (power.type().equals(PowerTypes.DITTO_SPLIT.id())) {
            return dittoSplit(player, level);
        } else if (power.type().equals(PowerTypes.EYE_BEAM.id())) {
            eyeBeam(player, level);
        } else if (power.type().equals(PowerTypes.THUNDER_CLAP.id())) {
            FourArmsMoves.thunderClap(player, level);
        } else if (power.type().equals(PowerTypes.COSMIC_RAY.id())) {
            cosmicCharge(player, level, now);
        } else if (power.type().equals(PowerTypes.HOWL.id())) {
            howl(player, level);
        } else if (power.type().equals(PowerTypes.BANDAGE_GRAB.id())) {
            if (!bandageGrab(player, level)) {
                return refuse(player, "message.bentenmod.grab_missed");
            }
            // reaching out pulls him back together
            if (LastingPowers.isRunning(player, PowerTypes.SLIP_PAST)) {
                LastingPowers.stop(player, true);
            }
        } else if (power.type().equals(PowerTypes.LIGHTNING_STRIKE.id())) {
            return lightningStrike(player, level);
        } else if (power.type().equals(PowerTypes.FLAME_JET.id())) {
            return ElementMoves.flameJet(player);
        } else if (power.type().equals(PowerTypes.TAIL_SWEEP.id())) {
            StrikeMoves.tailSweep(player);
        } else if (power.type().equals(PowerTypes.STOMP.id())) {
            return StrikeMoves.stomp(player);
        } else if (power.type().equals(PowerTypes.ICE_BEAM.id())) {
            ElementMoves.iceBeam(player);
        } else if (power.type().equals(PowerTypes.SEED_BOMBS.id())) {
            ElementMoves.seedBombs(player);
        } else if (power.type().equals(PowerTypes.TORNADO_SPIN.id())) {
            StrikeMoves.tornadoSpin(player);
        } else if (power.type().equals(PowerTypes.LEAP.id())) {
            return AirPowers.leap(player);
        } else if (power.type().equals(PowerTypes.DIVE.id())) {
            return AirPowers.dive(player);
        } else if (power.type().equals(PowerTypes.SHELL_GUARD.id())) {
            if (ROLL_UNTIL.containsKey(player.getUUID())) {
                endRoll(player);
            }
            BodyPowers.shellGuard(player);
        } else if (power.type().equals(PowerTypes.CLIMB_AND_HIDE.id())) {
            BodyPowers.climbAndHide(player);
        } else if (power.type().equals(PowerTypes.SLIP_PAST.id())) {
            BodyPowers.slipPast(player);
        } else if (power.type().equals(PowerTypes.MAGNETIC_PULL.id())) {
            return MagneticPull.pulse(player);
        } else if (power.type().equals(PowerTypes.CRYSTAL_WALL.id())) {
            return CrystalWall.raise(player);
        } else if (power.type().equals(PowerTypes.SCENT_TRACK.id())) {
            return SenseMoves.scentTrack(player);
        } else if (power.type().equals(PowerTypes.SCARE.id())) {
            return SenseMoves.scare(player);
        } else if (power.type().equals(PowerTypes.TAKE_OVER.id())) {
            return TakeOver.use(player);
        } else if (power.type().equals(PowerTypes.RECALL_CLONES.id())) {
            return recallClones(player, player.serverLevel())
                    || refuse(player, "message.bentenmod.recall_no_clones");
        } else {
            return false;
        }
        return true;
    }

    /** Where a shot starts, and the direction that takes it to the crosshair. */
    record Aim(Vec3 from, Vec3 direction) {
    }

    /**
     * Aims from a hand or mouth instead of the eyes.
     *
     * @param side blocks to the right of the eyes, on a player of normal height
     * @param down blocks below the eyes, likewise
     */
    static Aim aimFrom(ServerPlayer player, double side, double down) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double size = player.getBbHeight() / 1.8;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        Vec3 from = eye.add(look.scale(0.7 * size))
            .add(right.scale(side * size))
            .subtract(0, down * size, 0);
        ServerLevel level = player.serverLevel();
        BlockHitResult wall = level.clip(new ClipContext(eye, eye.add(look.scale(AIM_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        PartSearch.Struck struck = rayEntity(player, eye, wall.getLocation());
        Vec3 target = struck == null ? wall.getLocation() : struck.point();
        boolean blocked = level
            .clip(new ClipContext(eye, from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                    player))
            .getType() != HitResult.Type.MISS;
        // point blank, or with the hand inside a wall, the shot goes straight from the eyes
        if (blocked || target.subtract(from).dot(look) < 0.5) {
            return new Aim(eye.add(look.scale(Math.min(0.7, eye.distanceTo(target) * 0.5))), look);
        }
        return new Aim(from, target.subtract(from).normalize());
    }

    private static void fireball(ServerPlayer player, ServerLevel level) {
        Aim aim = aimFrom(player, 0.32, 0.3);
        SafeSmallFireball fireball = new SafeSmallFireball(level, player, aim.direction());
        fireball.setPos(aim.from().x, aim.from().y, aim.from().z);
        level.addFreshEntity(fireball);
        level.sendParticles(ParticleTypes.FLAME, aim.from().x, aim.from().y, aim.from().z, 6, 0.08,
                0.08, 0.08, 0.03);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT,
                SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    private static void groundSlam(ServerPlayer player, ServerLevel level) {
        AABB bounds = player.getBoundingBox().inflate(4.5);
        for (var reached : PartSearch.living(level, bounds,
                entity -> entity.isAlive() && !protects(player, entity))) {
            LivingEntity target = reached.target();
            FourArmsMoves.hurtWithoutCombo(target, player.damageSources().playerAttack(player),
                    24.0F);
            double pushX = player.getX() - target.getX();
            double pushZ = player.getZ() - target.getZ();
            if (pushX * pushX + pushZ * pushZ < 1.0e-4) {
                Vec3 look = player.getLookAngle();
                pushX = -look.x;
                pushZ = -look.z;
            }
            target.knockback(1.35, pushX, pushZ);
        }
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.15, player.getZ(),
                36, 2.4, 0.08, 2.4, 0.02);
        level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 0.2, player.getZ(),
                24, 1.8, 0.1, 1.8, 0.12);
    }

    private static void dash(ServerPlayer player, long now) {
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.scale(1.65).add(0, 0.18, 0));
        player.hurtMarked = true;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60), player);
        FALL_PROTECTION.put(player.getUUID(), now + 60);
    }

    public static void applyFireballHit(ServerPlayer owner, SmallFireball projectile,
            Entity target) {
        LivingEntity living = HitboxPartEntity.livingBehind(target);
        if (living == null || protects(owner, target)) {
            return;
        }
        if (target.hurt(owner.damageSources().mobProjectile(projectile, owner), 6.0F)
                && !living.fireImmune()) {
            living.setSecondsOnFire(4);
        }
    }

    private static void shardVolley(ServerPlayer player, ServerLevel level) {
        Aim aim = aimFrom(player, 0.34, 0.25);
        for (float spread : new float[] {-12.0F, 0.0F, 12.0F}) {
            Vec3 direction = aim.direction().yRot(spread * Mth.DEG_TO_RAD);
            CrystalShardEntity shard = new CrystalShardEntity(player, aim.from());
            shard.shoot(direction.x, direction.y, direction.z, 1.8F, 0.0F);
            level.addFreshEntity(shard);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.0F, 1.5F);
    }

    private static void slimeSpit(ServerPlayer player, ServerLevel level) {
        Aim aim = aimFrom(player, 0.0, 0.2);
        SafeSlimeSpit spit = new SafeSlimeSpit(level, player);
        spit.setPos(aim.from().x, aim.from().y, aim.from().z);
        spit.shoot(aim.direction().x, aim.direction().y, aim.direction().z, 1.55F, 0.6F);
        level.addFreshEntity(spit);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LLAMA_SPIT,
                SoundSource.PLAYERS, 0.8F, 0.8F);
    }

    private static void pounce(ServerPlayer player, ServerLevel level) {
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.scale(1.35).add(0, 0.52, 0));
        player.hurtMarked = true;
        for (var reached : PartSearch.living(level, player.getBoundingBox().inflate(2.0),
                entity -> entity.isAlive() && !protects(player, entity))) {
            reached.target().hurt(player.damageSources().playerAttack(player), 18.0F);
        }
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(12),
                Mob::isAlive)) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200), player);
        }
    }

    private static void lungeBite(ServerPlayer player, ServerLevel level) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        AABB bounds = player.getBoundingBox().expandTowards(look.scale(4.5)).inflate(1.2);
        LivingEntity target = PartSearch.living(level, bounds,
                entity -> entity.isAlive() && !protects(player, entity), reached -> {
                    Vec3 toward = reached.centre().subtract(eye);
                    return toward.lengthSqr() <= 20.25 && toward.normalize().dot(look) >= 0.78
                            && sees(player, eye, reached.centre());
                })
            .stream()
            .min(Comparator
                .comparingDouble(reached -> reached.position().distanceToSqr(player.position())))
            .map(PartSearch.Reached::target)
            .orElse(null);
        player.setDeltaMovement(look.scale(player.isInWater() ? 1.0 : 0.75).add(0, 0.12, 0));
        player.hurtMarked = true;
        if (target != null) {
            float damage = player.isInWater() || target.isInWater() ? 30.0F : 24.0F;
            target.hurt(player.damageSources().playerAttack(player), damage);
        }
    }

    private static void empPulse(ServerPlayer player, ServerLevel level) {
        AABB bounds = player.getBoundingBox().inflate(12);
        for (var reached : PartSearch.living(level, bounds,
                target -> (target instanceof Monster || target instanceof AbstractGolem
                        || target instanceof PartedMob && target instanceof Enemy)
                        && !protects(player, target))) {
            LivingEntity target = reached.target();
            target.hurt(player.damageSources().playerAttack(player), 14.0F);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3), player);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100), player);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 0.8,
                player.getZ(), 48, 4, 1.0, 4, 0.08);
    }

    private static void phase(ServerPlayer player, long now) {
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100), player);
        PHASE_UNTIL.put(player.getUUID(), now + 100);
    }

    private static void analyse(ServerPlayer player, ServerLevel level) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24),
                Mob::isAlive)) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200), player);
        }
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200), player);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 200), player);
    }

    /** Curls up and launches forward for {@link #ROLL_TICKS}; {@link #rollStep} does the rest. */
    private static void cannonRoll(ServerPlayer player, long now) {
        if (LastingPowers.isRunning(player, PowerTypes.SHELL_GUARD)) {
            LastingPowers.stop(player, true);
        }
        UUID playerId = player.getUUID();
        Vec3 look = player.getLookAngle();
        Vec3 direction = new Vec3(look.x, 0, look.z);
        if (direction.lengthSqr() < 1.0e-4) {
            float yaw = player.getYRot() * (float) (Math.PI / 180.0);
            direction = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        }
        direction = direction.normalize();
        ROLL_UNTIL.put(playerId, now + ROLL_TICKS);
        ROLL_DIRECTION.put(playerId, direction);
        ROLL_HIT.put(playerId, new HashSet<>());
        FALL_PROTECTION.put(playerId, now + ROLL_TICKS + 20);
        player.setDeltaMovement(direction.x * ROLL_SPEED, 0.1, direction.z * ROLL_SPEED);
        player.hurtMarked = true;
    }

    /**
     * One tick of a roll: keeps the speed up, hits mobs in the way and stops at a wall.
     *
     * @return false when something solid is ahead and the roll should end
     */
    private static boolean rollStep(ServerPlayer player) {
        UUID playerId = player.getUUID();
        Vec3 direction = ROLL_DIRECTION.get(playerId);
        if (direction == null) {
            return false;
        }
        boolean hasRollPower = OmnitrixService.activeDefinition(player)
            .flatMap(AlienDefinition::power)
            .filter(power -> power.type().equals(PowerTypes.CANNON_ROLL.id()))
            .isPresent();
        if (!hasRollPower) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        Set<Integer> alreadyHit = ROLL_HIT.computeIfAbsent(playerId, id -> new HashSet<>());
        AABB reach = player.getBoundingBox().inflate(0.5, 0.1, 0.5).move(direction.scale(0.4));
        for (var reached : PartSearch.living(level, reach,
                entity -> entity.isAlive() && !protects(player, entity))) {
            LivingEntity target = reached.target();
            if (alreadyHit.add(target.getId())) {
                if (target.hurt(player.damageSources().playerAttack(player), 14.0F)) {
                    target.knockback(1.6, -direction.x, -direction.z);
                    target.hurtMarked = true;
                }
            }
        }
        AABB ahead = player.getBoundingBox().move(direction.scale(0.5));
        // a step the player can walk up (a slab, stairs) doesn't stop the roll
        if (!level.noCollision(player, ahead)
                && !level.noCollision(player, ahead.move(0, player.maxUpStep(), 0))) {
            return false;
        }
        player.setDeltaMovement(direction.x * ROLL_SPEED, player.getDeltaMovement().y,
                direction.z * ROLL_SPEED);
        player.hurtMarked = true;
        player.fallDistance = 0;
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1, player.getZ(),
                2, 0.3, 0.05, 0.3, 0.01);
        return true;
    }

    private static void endRoll(ServerPlayer player) {
        UUID playerId = player.getUUID();
        Vec3 direction = ROLL_DIRECTION.get(playerId);
        ROLL_UNTIL.remove(playerId);
        ROLL_DIRECTION.remove(playerId);
        ROLL_HIT.remove(playerId);
        if (direction != null) {
            player.setDeltaMovement(direction.x * 0.1, player.getDeltaMovement().y,
                    direction.z * 0.1);
            player.hurtMarked = true;
        }
    }

    /** Says why nothing happened; always false, so the power costs no cooldown. */
    private static boolean refuse(ServerPlayer player, String message) {
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(message),
                true);
        return false;
    }

    /** Wildvine: pulls a mob in the crosshair to the player, or the player to a block. */
    private static boolean vineGrab(ServerPlayer player, ServerLevel level, long now) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(VINE_RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        boolean hitBlock = block.getType() == HitResult.Type.BLOCK;
        Vec3 limit = hitBlock ? block.getLocation() : end;
        PartSearch.Struck struck = rayEntity(player, eye, limit);
        Vec3 start = eye.add(player.getLookAngle().scale(0.5)).add(0, -0.25, 0);
        if (struck != null) {
            LivingEntity target = struck.target();
            if (!canPull(player, target)) {
                return false; // refused: no cooldown
            }
            Vec3 toPlayer = player.position()
                .add(0, player.getBbHeight() * 0.5, 0)
                .subtract(target.position().add(0, target.getBbHeight() * 0.5, 0));
            double distance = toPlayer.length();
            double speed = Math.min(2.2, 0.6 + distance * 0.12);
            Vec3 pull = distance < 1.0e-3 ? Vec3.ZERO : toPlayer.normalize().scale(speed);
            target.setDeltaMovement(pull.x, pull.y + 0.25, pull.z);
            target.hurtMarked = true;
            target.fallDistance = 0;
            particleLine(level, start, struck.point(), ParticleTypes.HAPPY_VILLAGER);
            return true;
        }
        if (hitBlock) {
            Vec3 pull = block.getLocation().subtract(eye);
            double distance = pull.length();
            double speed = Math.max(0.6, Math.min(2.0, 0.5 + distance * 0.1));
            Vec3 velocity = distance < 1.0e-3 ? Vec3.ZERO : pull.normalize().scale(speed);
            player.setDeltaMovement(velocity.x, velocity.y + 0.15, velocity.z);
            player.hurtMarked = true;
            player.fallDistance = 0;
            FALL_PROTECTION.put(player.getUUID(), now + 60);
            particleLine(level, start, block.getLocation(), ParticleTypes.HAPPY_VILLAGER);
            return true;
        }
        return false;
    }

    /** Bosses and heavy mobs resist the vine; other players only when PvP allows it. */
    static boolean canPull(ServerPlayer owner, LivingEntity target) {
        if (protects(owner, target) || PowerTargets.unshakable(target)) {
            return false;
        }
        return !(target instanceof ServerPlayer other) || owner.canHarmPlayer(other);
    }

    /** Ditto: two short-lived clones that draw hostile mobs away from the player. */
    private static boolean dittoSplit(ServerPlayer player, ServerLevel level) {
        clones(player, level).forEach(Entity::discard);
        Vec3 look = player.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0, look.x);
        right = right.lengthSqr() < 1.0e-4 ? new Vec3(1, 0, 0) : right.normalize();
        int spawned = 0;
        for (int side : new int[] {1, -1}) {
            DittoCloneEntity clone = EntityTypesInit.DITTO_CLONE.get().create(level);
            if (clone == null) {
                continue;
            }
            Vec3 at = player.position().add(right.scale(1.6 * side));
            clone.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
            if (!level.noCollision(clone)) {
                clone.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
            }
            clone.setOwner(player.getUUID());
            level.addFreshEntity(clone);
            level.sendParticles(ParticleTypes.POOF, clone.getX(), clone.getY() + 0.6, clone.getZ(),
                    10, 0.25, 0.4, 0.25, 0.02);
            spawned++;
        }
        return spawned > 0;
    }

    private static List<DittoCloneEntity> clones(ServerPlayer player, ServerLevel level) {
        return level.getEntitiesOfClass(DittoCloneEntity.class,
                player.getBoundingBox().inflate(CLONE_RANGE),
                clone -> clone.isAlive() && player.getUUID().equals(clone.getOwnerUUID()));
    }

    /** Ditto: the clones come back into him, each giving back health as much as it has left. */
    private static boolean recallClones(ServerPlayer player, ServerLevel level) {
        List<DittoCloneEntity> clones = clones(player, level);
        if (clones.isEmpty()) {
            return false;
        }
        float health = 0;
        Vec3 chest = player.getBoundingBox().getCenter();
        for (DittoCloneEntity clone : clones) {
            health += CLONE_HEALTH * clone.getHealth() / clone.getMaxHealth();
            Vec3 from = clone.getBoundingBox().getCenter();
            particleLine(level, from, chest, ParticleTypes.HAPPY_VILLAGER);
            level.sendParticles(ParticleTypes.POOF, from.x, from.y, from.z, 10, 0.25, 0.4, 0.25,
                    0.02);
            clone.discard();
        }
        player.heal(health);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SLIME_SQUISH,
                SoundSource.PLAYERS, 1.0F, 1.5F);
        return true;
    }

    /** Eye Guy: a hitscan beam from the chest eye that damages and ignites its target. */
    private static void eyeBeam(ServerPlayer player, ServerLevel level) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(EYE_BEAM_RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 limit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        PartSearch.Struck struck = rayEntity(player, eye, limit);
        Vec3 impact = struck != null ? struck.point() : limit;
        particleLine(level, eye.add(look.scale(0.4)).add(0, -0.4, 0), impact,
                net.minecraft.core.particles.DustParticleOptions.REDSTONE);
        if (struck != null) {
            LivingEntity target = struck.target();
            if (target.hurt(player.damageSources().playerAttack(player), 12.0F)
                    && !target.fireImmune()) {
                target.setSecondsOnFire(5);
            }
        }
        level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 6, 0.1, 0.1, 0.1,
                0.02);
    }

    static boolean hasPower(ServerPlayer player, PowerType type) {
        return OmnitrixService.activeDefinition(player)
            .filter(alien -> Stream.of(alien.power(), alien.secondaryPower())
                .flatMap(Optional::stream)
                .anyMatch(power -> power.type().equals(type.id())))
            .isPresent();
    }

    static void action(ServerPlayer player, int action) {
        Services.PLATFORM.sendFourArmsAction(player, action);
    }

    static boolean sees(ServerPlayer player, Vec3 from, Vec3 to) {
        return player.level()
            .clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                    player))
            .getType() == HitResult.Type.MISS;
    }

    private static void cosmicCharge(ServerPlayer player, ServerLevel level, long now) {
        COSMIC_FIRES_AT.put(player.getUUID(), now + COSMIC_CHARGE_TICKS);
        action(player, ACTION_COSMIC_CHARGE);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 1.6F);
    }

    /** Gathers light at the crossed arms, then fires along wherever the player now looks. */
    private static void chargeStep(ServerPlayer player, long now, long firesAt) {
        if (!player.isAlive() || player.isSpectator() || !hasPower(player, PowerTypes.COSMIC_RAY)) {
            COSMIC_FIRES_AT.remove(player.getUUID());
            return;
        }
        if (now >= firesAt) {
            COSMIC_FIRES_AT.remove(player.getUUID());
            fireCosmicRay(player, player.serverLevel());
            return;
        }
        Vec3 arms = cosmicRayOrigin(player);
        player.serverLevel()
            .sendParticles(ParticleTypes.END_ROD, arms.x, arms.y, arms.z, 8, 0.5, 0.35, 0.5, 0.04);
    }

    private static Vec3 cosmicRayOrigin(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        return player.position()
            .add(0, player.getBbHeight() * 0.72, 0)
            .add(look.x * 2.0, 0, look.z * 2.0);
    }

    private static void fireCosmicRay(ServerPlayer player, ServerLevel level) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(COSMIC_RAY_RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 limit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        PartSearch.Struck struck = rayEntity(player, eye, limit);
        Vec3 impact = struck != null ? struck.point() : limit;
        LivingEntity direct = struck == null ? null : struck.target();
        if (direct != null) {
            direct.hurt(player.damageSources().playerAttack(player), 20.0F);
        }
        // the splash is measured from just short of the surface, so it can't reach through it
        Vec3 burst = impact.subtract(look.scale(0.1));
        for (var reached : PartSearch.living(level, new AABB(burst, burst).inflate(3.0),
                entity -> entity != direct && entity.isAlive() && !protects(player, entity),
                reached -> sees(player, burst, reached.centre()))) {
            reached.target().hurt(player.damageSources().playerAttack(player), 8.0F);
        }
        Vec3 from = cosmicRayOrigin(player);
        Vec3 beam = impact.subtract(from);
        double length = beam.length();
        for (double d = 0; d <= length; d += 0.7) {
            Vec3 at = from.add(beam.scale(d / Math.max(length, 1.0e-3)));
            // long-distance particles, or the far end of the ray would not be sent
            for (ServerPlayer viewer : level.players()) {
                level.sendParticles(viewer, ParticleTypes.END_ROD, true, at.x, at.y, at.z, 2, 0.12,
                        0.12, 0.12, 0.0);
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 3, 0.8, 0.8, 0.8,
                0.0);
        level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS, 1.5F, 1.4F);
    }

    /** Blitzwolfer: a sonic cone that damages, throws back and slows. */
    private static void howl(ServerPlayer player, ServerLevel level) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (var reached : PartSearch.living(level, player.getBoundingBox().inflate(HOWL_RANGE),
                entity -> entity.isAlive() && !protects(player, entity), reached -> {
                    Vec3 toward = reached.centre().subtract(eye);
                    return toward.length() <= HOWL_RANGE && toward.normalize().dot(look) >= 0.8
                            && sees(player, eye, reached.centre());
                })) {
            LivingEntity target = reached.target();
            Vec3 toward = reached.centre().subtract(eye);
            if (target.hurt(player.damageSources().playerAttack(player), 6.0F)) {
                target.knockback(2.0, -toward.x, -toward.z);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2),
                        player);
                target.hurtMarked = true;
            }
        }
        for (double d = 2.0; d <= HOWL_RANGE; d += 2.5) {
            Vec3 at = eye.add(look.scale(d));
            level.sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WOLF_HOWL,
                SoundSource.PLAYERS, 2.0F, 0.9F);
        action(player, ACTION_HOWL);
    }

    /** Snare-oh: bandages pull a mob in and bind it. The player is never pulled. */
    private static boolean bandageGrab(ServerPlayer player, ServerLevel level) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(BANDAGE_RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 limit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        PartSearch.Struck struck = rayEntity(player, eye, limit);
        LivingEntity target = struck == null ? null : struck.target();
        if (target == null || !canPull(player, target)
                || !target.hurt(player.damageSources().playerAttack(player), 4.0F)) {
            return false; // nothing caught: no cooldown
        }
        Vec3 toPlayer = player.position().subtract(target.position());
        double distance = toPlayer.length();
        double speed = Math.min(2.0, Math.max(0, distance - 1.5) * 0.16);
        Vec3 pull = distance < 1.0e-3 ? Vec3.ZERO : toPlayer.normalize().scale(speed);
        target.setDeltaMovement(pull.x, pull.y + 0.3, pull.z);
        target.hurtMarked = true;
        target.fallDistance = 0;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 6), player);
        particleLine(level, eye.add(0, -0.4, 0), struck.point(),
                new DustParticleOptions(new Vector3f(0.85F, 0.78F, 0.6F), 1.2F));
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1.5F, 0.7F);
        action(player, ACTION_BANDAGE_GRAB);
        return true;
    }

    /** Frankenstrike: a bolt that jumps on to hostile mobs near the one it hits, weakening. */
    private static boolean lightningStrike(ServerPlayer player, ServerLevel level) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(LIGHTNING_RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 limit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        PartSearch.Struck hit = rayEntity(player, eye, limit);
        if (hit == null || !hit.target().hurt(player.damageSources().playerAttack(player), 8.0F)) {
            return false;
        }
        LivingEntity first = hit.target();
        PartSearch.Reached from = new PartSearch.Reached(first, hit.box());
        spark(level, eye.add(0, -0.3, 0), from.centre());
        Set<LivingEntity> struck = new HashSet<>();
        struck.add(first);
        for (float damage : new float[] {6.0F, 4.0F, 3.0F}) {
            PartSearch.Reached source = from;
            PartSearch.Reached next = PartSearch
                .living(level, source.box().inflate(LIGHTNING_CHAIN_RANGE),
                        entity -> entity instanceof Enemy && entity.isAlive()
                                && !struck.contains(entity) && !protects(player, entity),
                        reached -> reached.position()
                            .distanceTo(source.position()) <= LIGHTNING_CHAIN_RANGE
                                && sees(player, source.centre(), reached.centre()))
                .stream()
                .min(Comparator.comparingDouble(
                        reached -> reached.position().distanceToSqr(source.position())))
                .orElse(null);
            if (next == null) {
                break;
            }
            struck.add(next.target());
            if (next.target().hurt(player.damageSources().playerAttack(player), damage)) {
                spark(level, source.centre(), next.centre());
            }
            from = next;
        }
        level.playSound(null, first.getX(), first.getY(), first.getZ(),
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8F, 1.3F);
        action(player, ACTION_LIGHTNING_STRIKE);
        return true;
    }

    private static void spark(ServerLevel level, Vec3 from, Vec3 to) {
        particleLine(level, from, to, ParticleTypes.ELECTRIC_SPARK);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 12, 0.3, 0.4, 0.3, 0.1);
    }

    /** The nearest living, targetable thing on the segment, or null. */
    @Nullable
    static PartSearch.Struck rayEntity(ServerPlayer player, Vec3 from, Vec3 to) {
        return PartSearch.ray(player, from, to, entity -> !protects(player, entity));
    }

    static void particleLine(ServerLevel level, Vec3 from, Vec3 to,
            net.minecraft.core.particles.ParticleOptions particle) {
        Vec3 step = to.subtract(from);
        double length = step.length();
        if (length < 1.0e-3) {
            return;
        }
        Vec3 unit = step.scale(1.0 / length);
        for (double d = 0; d <= length; d += 0.6) {
            Vec3 at = from.add(unit.scale(d));
            level.sendParticles(particle, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    public static boolean protects(ServerPlayer player, Entity entity) {
        if (entity instanceof HitboxPartEntity part && part.owner() != null) {
            return protects(player, part.owner());
        }
        if (entity == player || entity.isAlliedTo(player) || TakeOver.controls(player, entity)) {
            return true;
        }
        return entity instanceof OwnableEntity ownable
                && player.getUUID().equals(ownable.getOwnerUUID());
    }

    private static final class SafeSmallFireball extends SmallFireball {
        private SafeSmallFireball(ServerLevel level, ServerPlayer owner, Vec3 direction) {
            super(level, owner, direction.x, direction.y, direction.z);
        }

        @Override
        protected boolean canHitEntity(Entity entity) {
            Entity owner = getOwner();
            return !(owner instanceof ServerPlayer player && protects(player, entity))
                    && super.canHitEntity(entity);
        }

        @Override
        protected void onHitEntity(EntityHitResult result) {
            Entity owner = getOwner();
            Entity target = result.getEntity();
            if (owner instanceof ServerPlayer player) {
                applyFireballHit(player, this, target);
            }
            discard();
        }

        @Override
        protected void onHitBlock(BlockHitResult hit) {
            super.onHitBlock(hit);
            if (level().isClientSide
                    || !level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
                return;
            }
            BlockPos firePos = hit.getBlockPos().relative(hit.getDirection());
            if (level().isEmptyBlock(firePos)) {
                level().setBlockAndUpdate(firePos, BaseFireBlock.getState(level(), firePos));
            }
        }
    }

    private static final class SafeSlimeSpit extends SlimeSpitEntity {
        private SafeSlimeSpit(ServerLevel level, ServerPlayer owner) {
            super(EntityTypesInit.LEPIDOPTERAN_SLIME.get(), owner, level);
        }

        @Override
        protected boolean canHitEntity(Entity entity) {
            Entity owner = getOwner();
            return !(owner instanceof ServerPlayer player && protects(player, entity))
                    && super.canHitEntity(entity);
        }

        @Override
        protected void onHitEntity(EntityHitResult result) {
            Entity owner = getOwner();
            if (owner instanceof ServerPlayer player && protects(player, result.getEntity())) {
                discard();
                return;
            }
            LivingEntity target = HitboxPartEntity.livingBehind(result.getEntity());
            if (owner instanceof ServerPlayer player && target != null) {
                // refused when PvP is off
                if (result.getEntity()
                    .hurt(level().damageSources().mobProjectile(this, player), 12.0F)) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1),
                            player);
                    target.addEffect(new MobEffectInstance(MobEffects.POISON, 80), player);
                }
            }
            discard();
        }
    }
}
