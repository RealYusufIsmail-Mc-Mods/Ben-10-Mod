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
import javax.annotation.Nullable;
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
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.stream.Stream;
import java.util.Objects;
import java.util.Comparator;
import java.util.ArrayList;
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
    /** Ticks between two looks at where a fleeing mob is going. */
    private static final int SEARCH_GAP = 10;
    /** Spots drawn for one search, and how many of them may be pathed to. */
    private static final int PICKS = 10;
    private static final int PATH_TRIES = 2;
    private static final double CLEARLY_FURTHER = 4;
    /** How far along a path is looked at to tell where it leads, and the gain that is enough. */
    private static final int STEPS_AHEAD = 6;
    private static final double WORTH_KEEPING = 1;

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
        private final List<LentEffect> glows = new ArrayList<>();

        private Scent(List<LivingEntity> marked) {
            this.marked = marked;
        }

        @Override
        public boolean step(ServerPlayer player, int age) {
            if (age == 0) {
                for (LivingEntity target : marked) {
                    // ambient without particles marks it as this power's own glow
                    glows.add(LentEffect.give(target,
                            new MobEffectInstance(MobEffects.GLOWING, SCENT_TICKS, 0, true, false),
                            player));
                }
            }
            return true;
        }

        @Override
        public void end(ServerPlayer player, boolean release) {
            glows.forEach(LentEffect::takeBack);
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
        List<LentEffect> frights = new ArrayList<>();
        for (ServerPlayer other : others) {
            // ambient marks them as the scare's own, to be taken off with it
            frights.add(LentEffect.give(other,
                    new MobEffectInstance(MobEffects.DARKNESS, SCARE_PLAYER_TICKS, 0, true, true),
                    player));
            frights.add(LentEffect.give(other, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    SCARE_PLAYER_TICKS, 1, true, true), player));
        }
        LastingPowers.start(player, PowerTypes.SCARE, SCARE_TICKS, new Scare(mobs, frights));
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
        /** Each scared mob and the way out it was last given. */
        private final Map<Mob, Flight> fleeing = new LinkedHashMap<>();

        /** What the players caught in it were given. */
        private final List<LentEffect> frights;

        private Scare(List<Mob> mobs, List<LentEffect> frights) {
            mobs.forEach(mob -> fleeing.put(mob, new Flight()));
            this.frights = frights;
        }

        @Override
        public boolean step(ServerPlayer player, int age) {
            LastingPowers.whileRunning(player, List.copyOf(fleeing.keySet()), mob -> {
                if (!mob.isAlive() || mob.isRemoved() || mob.level() != player.level()) {
                    MobTargets.release(mob);
                    fleeing.remove(mob);
                    return;
                }
                MobTargets.hold(mob);
                mob.setTarget(null);
                mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
                if (mob instanceof Creeper creeper) {
                    creeper.setSwellDir(-1);
                }
                // slimes, shulkers, ghasts and phantoms have no way to walk off
                if (mob instanceof PathfinderMob walker && !(mob instanceof Shulker)
                        && !mob.isPassenger() && !mob.isNoAi() && !staysPut(mob)) {
                    flee(player, walker, age);
                }
            });
            return true;
        }

        /** A pet told to sit, or an animal on a lead, stays where its owner left it. */
        private static boolean staysPut(Mob mob) {
            return mob.isLeashed() || mob instanceof TamableAnimal pet && pet.isOrderedToSit();
        }

        private void flee(ServerPlayer player, PathfinderMob mob, int age) {
            Flight flight = fleeing.get(mob);
            // a block changing nearby makes it work out the same path again. Only the new copy
            // counts its steps, and the old one would send it back to the start
            Path walking = mob.getNavigation().getPath();
            if (walking != null && walking.sameAs(flight.path)) {
                flight.path = walking;
            }
            boolean arrived = flight.path == null || flight.path.isDone();
            // searches are at least SEARCH_GAP apart, for a penned mob that never finds a way too
            boolean search = arrived && age - flight.searched >= SEARCH_GAP;
            boolean stuck = false;
            if (!arrived && age - flight.checked >= SEARCH_GAP) {
                // barely moved since the last look: it is caught on something
                stuck = mob.position().distanceToSqr(flight.from) < 0.25;
                search = stuck || gain(player, mob, flight.path) < WORTH_KEEPING;
                flight.checked = age;
                flight.from = mob.position();
            }
            if (search) {
                Path found = wayOut(player, mob, arrived || stuck ? null : flight.path);
                // a mob in the air is turned down at once, which is no search to wait after
                if (found != null || mob.onGround()) {
                    flight.searched = age;
                    flight.checked = age;
                    flight.from = mob.position();
                }
                if (found != null) {
                    flight.path = found;
                }
            }
            if (flight.path != null && !flight.path.isDone()) {
                mob.getNavigation().moveTo(flight.path, FLEE_SPEED);
            }
        }

        /** How much further from him its next steps along this path take the mob. */
        private static double gain(ServerPlayer player, Mob mob, Path path) {
            int ahead = Math.min(path.getNextNodeIndex() + STEPS_AHEAD, path.getNodeCount() - 1);
            return Vec3.atBottomCenterOf(path.getNodePos(ahead)).distanceTo(player.position())
                    - mob.position().distanceTo(player.position());
        }

        /**
         * The path that gets the mob away soonest, or the one it is on when nothing beats it. How
         * far off a path ends says little: it may first lead back past him.
         */
        @Nullable
        private static Path wayOut(ServerPlayer player, PathfinderMob mob, @Nullable Path current) {
            Path best = current;
            double most = current == null ? -Double.MAX_VALUE : gain(player, mob, current);
            for (Vec3 spot : spots(player, mob)) {
                Path path = mob.getNavigation().createPath(spot.x, spot.y, spot.z, 0);
                if (path != null && path.getNodeCount() > 0 && gain(player, mob, path) > most) {
                    best = path;
                    most = gain(player, mob, path);
                }
            }
            return best;
        }

        /**
         * The spots worth running for, the furthest on in the direction it is already in first. One
         * pick is as likely to be a step to the side as a way out, so several are drawn and only
         * the best are pathed to.
         */
        private static List<Vec3> spots(ServerPlayer player, PathfinderMob mob) {
            Vec3 from = player.position();
            Vec3 off = mob.position().subtract(from);
            Vec3 away = off.normalize();
            List<Vec3> picks = Stream.generate(() -> DefaultRandomPos.getPosAway(mob, 16, 7, from))
                .limit(PICKS)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingDouble((Vec3 spot) -> spot.subtract(from).dot(away))
                    .reversed())
                .toList();
            List<Vec3> further = picks.stream()
                .filter(spot -> spot.subtract(from).dot(away) >= off.length() + CLEARLY_FURTHER)
                .limit(PATH_TRIES)
                .toList();
            // cornered: take what there is
            return further.isEmpty() ? picks.stream().limit(1).toList() : further;
        }

        @Override
        public void end(ServerPlayer player, boolean release) {
            fleeing.forEach((mob, flight) -> {
                MobTargets.release(mob);
                if (flight.path != null && mob.getNavigation().getPath() == flight.path) {
                    mob.getNavigation().stop();
                }
            });
            frights.forEach(LentEffect::takeBack);
        }
    }

    private static final class Flight {
        @Nullable
        private Path path;
        private int searched = -SEARCH_GAP;
        /** When the way was last looked at, and where the mob stood then. */
        private int checked;
        private Vec3 from = Vec3.ZERO;
    }
}
