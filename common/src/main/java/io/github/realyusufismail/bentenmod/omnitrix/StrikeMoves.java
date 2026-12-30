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
import io.github.realyusufismail.bentenmod.entity.part.PartSearch;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.Set;

/** Second powers thrown with the body: Ripjaws' tail, Way Big's foot and XLR8's spin. */
final class StrikeMoves {
    /** Ticks from the key to the tail coming round. */
    static final int SWEEP_DELAY = 5;
    private static final double SWEEP_RANGE = 3.5;
    private static final double SWEEP_RANGE_IN_WATER = 5.0;
    /** Ticks from the key to Way Big's foot landing. */
    static final int STOMP_DELAY = 12;
    private static final int STOMP_RING_TICKS = 5;
    private static final double STOMP_RANGE = 10.0;
    private static final double STOMP_REACH_UP_DOWN = 3.0;
    static final int TORNADO_TICKS = 40;
    private static final int TORNADO_HIT_EVERY = 10;
    private static final double TORNADO_RANGE = 5.0;

    private StrikeMoves() {}

    static void tailSweep(ServerPlayer player) {
        LastingPowers.after(player, PowerTypes.TAIL_SWEEP, SWEEP_DELAY, StrikeMoves::sweep);
    }

    private static void sweep(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        boolean water = player.isInWater()
                || level.getFluidState(player.blockPosition()).is(FluidTags.WATER);
        double range = water ? SWEEP_RANGE_IN_WATER : SWEEP_RANGE;
        Vec3 centre = player.getBoundingBox().getCenter();
        AABB area = player.getBoundingBox().inflate(range, water ? range : 0.5, range);
        var swept = PartSearch.living(level, area,
                entity -> entity.isAlive() && !OmnitrixPowerService.protects(player, entity),
                found -> {
                    Vec3 point = PowerTargets.nearest(found.box(), centre);
                    double away = water ? point.distanceTo(centre) : flatDistance(point, centre);
                    return away <= range && OmnitrixPowerService.sees(player, centre, point);
                });
        LastingPowers.whileRunning(player, swept, reached -> {
            LivingEntity target = reached.target();
            if (PowerTargets.hit(player, target, 10.0F)) {
                Vec3 away = reached.centre().subtract(centre);
                if (!water) {
                    away = new Vec3(away.x, 0, away.z);
                }
                if (away.lengthSqr() < 1.0e-4) {
                    away = Vec3.directionFromRotation(0, player.getYRot());
                }
                PowerTargets.shove(target, away.normalize().scale(1.2).add(0, water ? 0 : 0.35, 0));
            }
        });
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            double x = player.getX() + Math.cos(angle) * 2.2;
            double z = player.getZ() + Math.sin(angle) * 2.2;
            level.sendParticles(water ? ParticleTypes.BUBBLE : ParticleTypes.SWEEP_ATTACK, x,
                    player.getY() + 0.5, z, water ? 6 : 1, water ? 0.4 : 0, water ? 0.4 : 0,
                    water ? 0.4 : 0, 0);
        }
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
        sound(player, SoundEvents.GUARDIAN_FLOP, 1.0F, 0.8F);
    }

    /** Way Big: a shock through the ground, which walls don't stop and flyers don't feel. */
    static boolean stomp(ServerPlayer player) {
        if (!player.onGround()) {
            player.displayClientMessage(Component.translatable("message.bentenmod.stomp_airborne"),
                    true);
            return false;
        }
        LastingPowers.start(player, PowerTypes.STOMP, STOMP_DELAY + STOMP_RING_TICKS,
                new LastingPowers.LastingPower() {
                    private Vec3 landed;

                    @Override
                    public boolean step(ServerPlayer who, int age) {
                        if (age == STOMP_DELAY) {
                            landed = who.position();
                            land(who);
                        }
                        if (age >= STOMP_DELAY) {
                            ring(who.serverLevel(), landed, age - STOMP_DELAY + 1);
                        }
                        return true;
                    }
                });
        sound(player, SoundEvents.RAVAGER_STEP, 2.0F, 0.5F);
        return true;
    }

    private static void land(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB area = player.getBoundingBox()
            .inflate(STOMP_RANGE, 0, STOMP_RANGE)
            .setMinY(player.getY() - STOMP_REACH_UP_DOWN)
            .setMaxY(player.getY() + STOMP_REACH_UP_DOWN);
        var shaken = PartSearch.living(level, area,
                entity -> entity.isAlive() && !OmnitrixPowerService.protects(player, entity),
                found -> flatDistance(PowerTargets.nearest(found.box(), player.position()),
                        player.position()) <= STOMP_RANGE
                        && Math.abs(found.position().y - player.getY()) <= STOMP_REACH_UP_DOWN
                        && standing(found.target(), found.box()));
        LastingPowers.whileRunning(player, shaken, reached -> {
            LivingEntity target = reached.target();
            if (PowerTargets.hit(player, target, 14.0F)) {
                Vec3 moving = target.getDeltaMovement();
                PowerTargets.shove(target, new Vec3(moving.x, 0.4, moving.z));
            }
        });
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.4,
                player.getZ(), 6, 1.6, 0.2, 1.6, 0);
        sound(player, SoundEvents.GENERIC_EXPLODE, 2.0F, 0.55F);
        OmnitrixPowerService.action(player, OmnitrixPowerService.ACTION_STOMP_LAND);
    }

    /** Something solid right under it, and not swimming. */
    private static boolean standing(LivingEntity target, AABB box) {
        AABB under = new AABB(box.minX, box.minY - 0.1, box.minZ, box.maxX, box.minY, box.maxZ);
        return !target.isInWater()
                && target.level().getBlockCollisions(target, under).iterator().hasNext();
    }

    private static void ring(ServerLevel level, Vec3 centre, int step) {
        double radius = STOMP_RANGE * step / STOMP_RING_TICKS;
        int points = (int) (radius * 5);
        BlockState floor = level.getBlockState(
                net.minecraft.core.BlockPos.containing(centre.x, centre.y - 0.2, centre.z));
        for (int i = 0; i < points; i++) {
            double angle = i * 2 * Math.PI / points;
            double x = centre.x + Math.cos(angle) * radius;
            double z = centre.z + Math.sin(angle) * radius;
            level.sendParticles(ParticleTypes.CLOUD, x, centre.y + 0.2, z, 2, 0.2, 0.1, 0.2, 0.02);
            if (!floor.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), x,
                        centre.y + 0.2, z, 4, 0.3, 0.2, 0.3, 0.1);
            }
        }
    }

    static void tornadoSpin(ServerPlayer player) {
        LastingPowers.start(player, PowerTypes.TORNADO_SPIN, TORNADO_TICKS, new Tornado());
    }

    /** Pulls in what it hits, carries it round and throws it out at the end. */
    private static final class Tornado implements LastingPowers.LastingPower {
        private final Set<LivingEntity> caught = new LinkedHashSet<>();

        @Override
        public boolean step(ServerPlayer player, int age) {
            ServerLevel level = player.serverLevel();
            if (age % TORNADO_HIT_EVERY == 0) {
                AABB area = player.getBoundingBox().inflate(TORNADO_RANGE);
                var near = PartSearch.living(level, area,
                        entity -> entity.isAlive()
                                && !OmnitrixPowerService.protects(player, entity),
                        found -> inReach(player, found.box()));
                LastingPowers.whileRunning(player, near, reached -> {
                    if (PowerTargets.hit(player, reached.target(), 3.0F)) {
                        caught.add(reached.target());
                    }
                });
                sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.6F);
            }
            LastingPowers.whileRunning(player, caught, target -> {
                if (holds(player, target)) {
                    swirl(player, target);
                }
            });
            for (int i = 0; i < 6; i++) {
                double angle = age * 0.9 + i * Math.PI / 3;
                double radius = 0.8 + i * 0.4;
                level.sendParticles(ParticleTypes.CLOUD, player.getX() + Math.cos(angle) * radius,
                        player.getY() + 0.1 + i * 0.35, player.getZ() + Math.sin(angle) * radius, 1,
                        0.05, 0.05, 0.05, 0.01);
            }
            return true;
        }

        @Override
        public void end(ServerPlayer player, boolean release) {
            if (!release) {
                return;
            }
            for (LivingEntity target : caught) {
                if (holds(player, target)) {
                    Vec3 out = outward(player, target);
                    PowerTargets.shove(target, new Vec3(out.x * 1.3, 0.55, out.z * 1.3));
                }
            }
            sound(player, SoundEvents.PHANTOM_FLAP, 2.0F, 0.7F);
        }

        private static boolean inReach(ServerPlayer player, AABB box) {
            Vec3 centre = player.getBoundingBox().getCenter();
            Vec3 point = PowerTargets.nearest(box, centre);
            return point.distanceTo(centre) <= TORNADO_RANGE
                    && OmnitrixPowerService.sees(player, centre, point);
        }

        private static boolean holds(ServerPlayer player, LivingEntity target) {
            // a block further than the catch, so the swirl doesn't drop what it carries
            Vec3 centre = player.getBoundingBox().getCenter();
            return target.isAlive() && target.level() == player.level()
                    && PowerTargets.nearest(target.getBoundingBox(), centre)
                        .distanceTo(centre) <= TORNADO_RANGE + 1
                    && !OmnitrixPowerService.protects(player, target);
        }

        private static Vec3 outward(ServerPlayer player, LivingEntity target) {
            Vec3 out = new Vec3(target.getX() - player.getX(), 0, target.getZ() - player.getZ());
            return out.lengthSqr() < 1.0e-4 ? Vec3.directionFromRotation(0, player.getYRot())
                    : out.normalize();
        }

        private static void swirl(ServerPlayer player, LivingEntity target) {
            Vec3 out = outward(player, target);
            double pull = Math.max(-0.5, Math.min(0.5,
                    (1.8 - flatDistance(target.position(), player.position())) * 0.3));
            double lift =
                    Math.max(-0.2, Math.min(0.2, (player.getY() + 0.8 - target.getY()) * 0.2));
            PowerTargets.shove(target,
                    new Vec3(-out.z * 0.6 + out.x * pull, lift, out.x * 0.6 + out.z * pull));
            target.fallDistance = 0;
        }
    }

    private static double flatDistance(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    private static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent sound,
            float volume, float pitch) {
        player.serverLevel()
            .playSound(null, player.getX(), player.getY(), player.getZ(), sound,
                    SoundSource.PLAYERS, volume, pitch);
    }
}
