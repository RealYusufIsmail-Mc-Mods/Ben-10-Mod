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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Second powers that work on the minds around him: Wildmutt's scent and Ghostfreak's scare. */
final class SenseMoves {
    static final double SCENT_RANGE = 32.0;
    static final int SCENT_TICKS = 160;
    static final double SCARE_RANGE = 8.0;
    static final int SCARE_TICKS = 100;
    static final int SCARE_PLAYER_TICKS = 60;
    private static final double FLEE_SPEED = 1.3;
    /** How often a fleeing mob picks somewhere new to run to. */
    private static final int REPATH_EVERY = 20;

    private SenseMoves() {}

    /** False when there is nothing to smell. */
    static boolean scentTrack(ServerPlayer player) {
        List<LivingEntity> found = player.serverLevel()
            .getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SCENT_RANGE),
                    entity -> entity.isAlive() && !entity.isSpectator()
                            && !(entity instanceof ArmorStand)
                            && !OmnitrixPowerService.protects(player, entity)
                            && entity.distanceTo(player) <= SCENT_RANGE);
        if (found.isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("message.bentenmod.scent_track_none"), true);
            return false;
        }
        LastingPowers.start(player, PowerTypes.SCENT_TRACK, SCENT_TICKS, new Scent(found));
        player.displayClientMessage(
                Component.translatable("message.bentenmod.scent_track", found.size()), true);
        StrikeMoves.sound(player, SoundEvents.SNIFFER_SNIFFING, 1.5F, 0.8F);
        return true;
    }

    /** Holds only the glow, so that leaving the form takes it off again. */
    private static final class Scent implements LastingPowers.LastingPower {
        private final List<LivingEntity> marked;

        private Scent(List<LivingEntity> marked) {
            this.marked = marked;
        }

        @Override
        public boolean step(ServerPlayer player, int age) {
            if (age == 0) {
                for (LivingEntity target : marked) {
                    // ambient without particles marks it as this power's own glow
                    target.addEffect(
                            new MobEffectInstance(MobEffects.GLOWING, SCENT_TICKS, 0, true, false),
                            player);
                }
            }
            return true;
        }

        @Override
        public void end(ServerPlayer player, boolean release) {
            for (LivingEntity target : marked) {
                MobEffectInstance glow = target.getEffect(MobEffects.GLOWING);
                if (glow != null && glow.isAmbient() && !glow.isVisible()
                        && glow.getDuration() <= SCENT_TICKS) {
                    target.removeEffect(MobEffects.GLOWING);
                }
            }
        }
    }

    /** False when there is nobody to scare. */
    static boolean scare(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(SCARE_RANGE),
                mob -> mob.isAlive() && !PowerTargets.unshakable(mob) && inReach(player, eye, mob));
        List<ServerPlayer> others = level.getPlayers(other -> other != player && other.isAlive()
                && !other.isSpectator() && !other.isCreative() && player.canHarmPlayer(other)
                && inReach(player, eye, other));
        if (mobs.isEmpty() && others.isEmpty()) {
            return false;
        }
        for (ServerPlayer other : others) {
            // ambient marks them as the scare's own, to be taken off with it
            other.addEffect(
                    new MobEffectInstance(MobEffects.DARKNESS, SCARE_PLAYER_TICKS, 0, true, true),
                    player);
            other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SCARE_PLAYER_TICKS,
                    1, true, true), player);
        }
        LastingPowers.start(player, PowerTypes.SCARE, SCARE_TICKS, new Scare(mobs, others));
        level.sendParticles(ParticleTypes.SOUL, player.getX(),
                player.getY() + player.getBbHeight() / 2, player.getZ(), 30, 0.6, 0.7, 0.6, 0.08);
        StrikeMoves.sound(player, SoundEvents.ENDERMAN_SCREAM, 1.2F, 0.5F);
        return true;
    }

    private static boolean inReach(ServerPlayer player, Vec3 eye, LivingEntity target) {
        Vec3 point = PowerTargets.nearest(target.getBoundingBox(), eye);
        return !OmnitrixPowerService.protects(player, target)
                && PowerTargets.nearest(target.getBoundingBox(), player.position())
                    .distanceTo(player.position()) <= SCARE_RANGE
                && OmnitrixPowerService.sees(player, eye, point);
    }

    /**
     * Mobs keep their goals: each tick, after theirs have run, the target is taken off them and the
     * way out is put back.
     */
    private static final class Scare implements LastingPowers.LastingPower {
        /** Each scared mob and the path it was last given. */
        private final Map<Mob, Path> fleeing = new LinkedHashMap<>();

        private final List<ServerPlayer> players;

        private Scare(List<Mob> mobs, List<ServerPlayer> players) {
            mobs.forEach(mob -> fleeing.put(mob, null));
            this.players = players;
        }

        @Override
        public boolean step(ServerPlayer player, int age) {
            LastingPowers.whileRunning(player, List.copyOf(fleeing.keySet()), mob -> {
                if (!mob.isAlive() || mob.isRemoved() || mob.level() != player.level()) {
                    fleeing.remove(mob);
                    return;
                }
                mob.setTarget(null);
                mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
                if (mob instanceof Creeper creeper) {
                    creeper.setSwellDir(-1);
                }
                // slimes, shulkers, ghasts and phantoms have no way to walk off
                if (mob instanceof PathfinderMob walker && !(mob instanceof Shulker)
                        && !mob.isPassenger() && !mob.isNoAi()) {
                    flee(player, walker, age);
                }
            });
            return true;
        }

        private void flee(ServerPlayer player, PathfinderMob mob, int age) {
            Path path = fleeing.get(mob);
            if (path == null || path.isDone() || age % REPATH_EVERY == 0) {
                Vec3 away = DefaultRandomPos.getPosAway(mob, 16, 7, player.position());
                if (away != null) {
                    Path found = mob.getNavigation().createPath(away.x, away.y, away.z, 0);
                    if (found != null) {
                        path = found;
                        fleeing.put(mob, path);
                    }
                }
            }
            if (path != null && !path.isDone()) {
                mob.getNavigation().moveTo(path, FLEE_SPEED);
            }
        }

        @Override
        public void end(ServerPlayer player, boolean release) {
            fleeing.forEach((mob, path) -> {
                if (path != null && mob.getNavigation().getPath() == path) {
                    mob.getNavigation().stop();
                }
            });
            for (ServerPlayer other : players) {
                for (var effect : List.of(MobEffects.DARKNESS, MobEffects.MOVEMENT_SLOWDOWN)) {
                    MobEffectInstance given = other.getEffect(effect);
                    if (given != null && given.isAmbient()
                            && given.getDuration() <= SCARE_PLAYER_TICKS) {
                        other.removeEffect(effect);
                    }
                }
            }
        }
    }
}
