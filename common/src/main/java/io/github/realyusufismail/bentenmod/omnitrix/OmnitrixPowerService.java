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

import io.github.realyusufismail.bentenmod.advancement.OmnitrixTriggers;
import io.github.realyusufismail.bentenmod.alien.AlienDefinition;
import io.github.realyusufismail.bentenmod.alien.power.AlienPower;
import io.github.realyusufismail.bentenmod.alien.power.PowerTypes;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.entity.DittoCloneEntity;
import io.github.realyusufismail.bentenmod.entity.PrisonWardenEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.LlamaSpit;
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
import java.util.Set;
import java.util.Map;
import java.util.Locale;
import java.util.UUID;

/** Runs active alien powers and their server-side cooldowns. */
public final class OmnitrixPowerService {
    private static final Map<UUID, Long> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Long> SECONDARY_COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Long> LAST_READY_MESSAGE = new HashMap<>();
    private static final Map<UUID, Long> FALL_PROTECTION = new HashMap<>();
    private static final Map<UUID, Long> PHASE_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> ROLL_UNTIL = new HashMap<>();
    private static final Map<UUID, Vec3> ROLL_DIRECTION = new HashMap<>();
    private static final Map<UUID, Set<Integer>> ROLL_HIT = new HashMap<>();

    /** Cannonbolt's roll lasts 1.5 seconds. */
    public static final int ROLL_TICKS = 30;
    private static final double ROLL_SPEED = 1.35;
    /** Wildvine's tendril reach in blocks. */
    public static final double VINE_RANGE = 16.0;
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
        AlienDefinition definition = OmnitrixService.activeDefinition(player).orElse(null);
        if (definition == null) {
            return false;
        }
        var chosen = secondary ? definition.secondaryPower() : definition.power();
        if (chosen.isEmpty()) {
            return false;
        }
        Map<UUID, Long> cooldowns = secondary ? SECONDARY_COOLDOWNS : COOLDOWNS;
        AlienPower power = chosen.orElseThrow();
        long now = player.serverLevel().getServer().overworld().getGameTime();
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
        cooldowns.put(player.getUUID(), now + power.cooldownTicks());
        LAST_READY_MESSAGE.remove(player.getUUID());
        OmnitrixTriggers.POWER_USED.trigger(player, power.type());
        return true;
    }

    public static long secondaryCooldownUntil(ServerPlayer player) {
        return SECONDARY_COOLDOWNS.getOrDefault(player.getUUID(), 0L);
    }

    public static long cooldownUntil(ServerPlayer player) {
        return COOLDOWNS.getOrDefault(player.getUUID(), 0L);
    }

    public static void tick(ServerPlayer player, long now) {
        UUID playerId = player.getUUID();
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
        COOLDOWNS.remove(playerId);
        SECONDARY_COOLDOWNS.remove(playerId);
        LAST_READY_MESSAGE.remove(playerId);
        FALL_PROTECTION.remove(playerId);
        PHASE_UNTIL.remove(playerId);
        ROLL_UNTIL.remove(playerId);
        ROLL_DIRECTION.remove(playerId);
        ROLL_HIT.remove(playerId);
    }

    /** Ends a roll early (revert, timeout, fail-safe, death, respawn). Safe when not rolling. */
    public static void cancelRoll(ServerPlayer player) {
        if (ROLL_UNTIL.containsKey(player.getUUID())) {
            endRoll(player);
        }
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
            return vineGrab(player, level, now);
        } else if (power.type().equals(PowerTypes.DITTO_SPLIT.id())) {
            return dittoSplit(player, level);
        } else if (power.type().equals(PowerTypes.EYE_BEAM.id())) {
            eyeBeam(player, level);
        } else if (power.type().equals(PowerTypes.THUNDER_CLAP.id())) {
            FourArmsMoves.thunderClap(player, level);
        } else {
            return false;
        }
        return true;
    }

    private static void fireball(ServerPlayer player, ServerLevel level) {
        Vec3 look = player.getLookAngle();
        SafeSmallFireball fireball = new SafeSmallFireball(level, player, look);
        Vec3 start = player.getEyePosition().add(look.scale(0.7));
        fireball.setPos(start.x, start.y, start.z);
        level.addFreshEntity(fireball);
    }

    public static void applyFireballHit(ServerPlayer owner, SmallFireball projectile,
            Entity target) {
        if (protects(owner, target) || !(target instanceof LivingEntity living)) {
            return;
        }
        living.hurt(owner.damageSources().mobProjectile(projectile, owner), 6.0F);
        if (!living.fireImmune()) {
            living.setSecondsOnFire(4);
        }
    }

    private static void groundSlam(ServerPlayer player, ServerLevel level) {
        AABB bounds = player.getBoundingBox().inflate(4.5);
        for (var target : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                bounds, entity -> entity.isAlive() && !protects(player, entity))) {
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

    private static void shardVolley(ServerPlayer player, ServerLevel level) {
        Vec3 look = player.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0, look.x);
        if (right.lengthSqr() < 1.0e-4) {
            right = new Vec3(1, 0, 0);
        } else {
            right = right.normalize();
        }
        for (double spread : new double[] {-0.22, 0, 0.22}) {
            Vec3 direction = look.add(right.scale(spread)).normalize();
            SafeArrow arrow = new SafeArrow(level, player);
            Vec3 start = player.getEyePosition().add(direction.scale(0.7));
            arrow.setPos(start.x, start.y, start.z);
            arrow.shoot(direction.x, direction.y, direction.z, 1.8F, 0.0F);
            arrow.setBaseDamage(0.0);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            level.addFreshEntity(arrow);
        }
    }

    private static void slimeSpit(ServerPlayer player, ServerLevel level) {
        Vec3 look = player.getLookAngle();
        SafeLlamaSpit spit = new SafeLlamaSpit(level, player);
        Vec3 start = player.getEyePosition().add(look.scale(0.7));
        spit.setPos(start.x, start.y, start.z);
        spit.shoot(look.x, look.y, look.z, 1.55F, 0.6F);
        level.addFreshEntity(spit);
    }

    private static void pounce(ServerPlayer player, ServerLevel level) {
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.scale(1.35).add(0, 0.52, 0));
        player.hurtMarked = true;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(2.0),
                entity -> entity.isAlive() && !protects(player, entity))) {
            target.hurt(player.damageSources().playerAttack(player), 18.0F);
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
        var target = level
            .getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, bounds,
                    entity -> entity.isAlive() && !protects(player, entity))
            .stream()
            .filter(entity -> {
                Vec3 center = entity.getBoundingBox().getCenter();
                Vec3 toward = center.subtract(eye);
                return toward.lengthSqr() <= 20.25 && toward.normalize().dot(look) >= 0.78
                        && level
                            .clip(new ClipContext(eye, center, ClipContext.Block.COLLIDER,
                                    ClipContext.Fluid.NONE, player))
                            .getType() == HitResult.Type.MISS;
            })
            .min((first, second) -> Double.compare(first.distanceToSqr(player),
                    second.distanceToSqr(player)))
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
        for (Mob mob : level.getEntitiesOfClass(Mob.class, bounds,
                target -> (target instanceof Monster || target instanceof AbstractGolem)
                        && !protects(player, target))) {
            mob.hurt(player.damageSources().playerAttack(player), 14.0F);
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3), player);
            mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100), player);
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
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, reach,
                entity -> entity.isAlive() && !protects(player, entity))) {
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

    /** Wildvine: pulls a mob in the crosshair to the player, or the player to a block. */
    private static boolean vineGrab(ServerPlayer player, ServerLevel level, long now) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(VINE_RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        boolean hitBlock = block.getType() == HitResult.Type.BLOCK;
        Vec3 limit = hitBlock ? block.getLocation() : end;
        EntityHitResult entityHit = rayEntity(player, level, eye, limit);
        Vec3 start = eye.add(player.getLookAngle().scale(0.5)).add(0, -0.25, 0);
        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity target) {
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
            particleLine(level, start, entityHit.getLocation(), ParticleTypes.HAPPY_VILLAGER);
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
    private static boolean canPull(ServerPlayer owner, LivingEntity target) {
        if (protects(owner, target)) {
            return false;
        }
        if (target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0
                || target instanceof PrisonWardenEntity || target.getType() == EntityType.WITHER
                || target.getType() == EntityType.ENDER_DRAGON
                || target.getType() == EntityType.WARDEN) {
            return false;
        }
        return !(target instanceof ServerPlayer other) || owner.canHarmPlayer(other);
    }

    /** Ditto: two short-lived clones that draw hostile mobs away from the player. */
    private static boolean dittoSplit(ServerPlayer player, ServerLevel level) {
        for (DittoCloneEntity old : level.getEntitiesOfClass(DittoCloneEntity.class,
                player.getBoundingBox().inflate(64),
                clone -> player.getUUID().equals(clone.getOwnerUUID()))) {
            old.discard();
        }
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

    /** Eye Guy: a hitscan beam from the chest eye that damages and ignites its target. */
    private static void eyeBeam(ServerPlayer player, ServerLevel level) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(EYE_BEAM_RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 limit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        EntityHitResult entityHit = rayEntity(player, level, eye, limit);
        Vec3 impact = entityHit != null ? entityHit.getLocation() : limit;
        particleLine(level, eye.add(look.scale(0.4)).add(0, -0.4, 0), impact,
                net.minecraft.core.particles.DustParticleOptions.REDSTONE);
        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity target) {
            if (target.hurt(player.damageSources().playerAttack(player), 12.0F)
                    && !target.fireImmune()) {
                target.setSecondsOnFire(5);
            }
        }
        level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 6, 0.1, 0.1, 0.1,
                0.02);
    }

    /** The nearest living, targetable entity on the segment, or null. */
    private static EntityHitResult rayEntity(ServerPlayer player, ServerLevel level, Vec3 from,
            Vec3 to) {
        AABB bounds = player.getBoundingBox().expandTowards(to.subtract(from)).inflate(1.0);
        return ProjectileUtil.getEntityHitResult(level, player, from, to, bounds,
                entity -> entity instanceof LivingEntity && entity.isAlive() && entity.isPickable()
                        && !protects(player, entity));
    }

    private static void particleLine(ServerLevel level, Vec3 from, Vec3 to,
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

    static boolean protects(ServerPlayer player, Entity entity) {
        if (entity == player || entity.isAlliedTo(player)) {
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

    private static final class SafeLlamaSpit extends LlamaSpit {
        private SafeLlamaSpit(ServerLevel level, ServerPlayer owner) {
            super(net.minecraft.world.entity.EntityType.LLAMA_SPIT, level);
            setOwner(owner);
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
            if (owner instanceof ServerPlayer player && result
                .getEntity() instanceof net.minecraft.world.entity.LivingEntity target) {
                target.hurt(level().damageSources().mobProjectile(this, player), 12.0F);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1),
                        player);
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 80), player);
            }
            discard();
        }
    }

    private static final class SafeArrow extends Arrow {
        private SafeArrow(ServerLevel level, ServerPlayer owner) {
            super(level, owner);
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
            if (owner instanceof ServerPlayer player && protects(player, target)) {
                discard();
                return;
            }
            if (owner instanceof ServerPlayer player && target instanceof LivingEntity living) {
                living.hurt(level().damageSources().mobProjectile(this, player), 10.0F);
            }
            discard();
        }
    }
}
