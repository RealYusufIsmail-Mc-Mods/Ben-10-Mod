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
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Second powers that throw the alien through the air: Blitzwolfer's leap and Stinkfly's dive. */
final class AirPowers {
    /** Ticks from the key to Blitzwolfer leaving the ground. */
    static final int LEAP_DELAY = 3;
    static final int LEAP_AIR_TICKS = 60;
    /** A jump that has gone nowhere by now was blocked; late enough for a slow connection. */
    private static final int LEAP_BLOCKED_TICKS = 30;
    /** How far from where he took off he has to be, and off the ground, to count as gone. */
    private static final double LEAP_GONE = 1.0;
    /** The longest a leap keeps falls from hurting him. */
    private static final int LEAP_FALL_TICKS = 200;
    private static final double LEAP_SPEED = 2.05;
    private static final double LEAP_LIFT = 0.62;
    private static final double LANDING_RANGE = 3.0;
    static final int DIVE_TICKS = 25;
    private static final double DIVE_SPEED = 1.1;
    private static final double BURST_RANGE = 2.5;

    private AirPowers() {}

    static boolean leap(ServerPlayer player) {
        if (!player.onGround()) {
            player.displayClientMessage(Component.translatable("message.bentenmod.leap_airborne"),
                    true);
            return false;
        }
        LastingPowers.start(player, PowerTypes.LEAP, LEAP_DELAY + LEAP_AIR_TICKS, new Leap());
        OmnitrixPowerService.protectLeap(player, LEAP_FALL_TICKS);
        StrikeMoves.sound(player, SoundEvents.WOLF_GROWL, 1.2F, 1.3F);
        return true;
    }

    static boolean dive(ServerPlayer player) {
        if (player.onGround() || inWater(player)) {
            player.displayClientMessage(Component.translatable("message.bentenmod.dive_grounded"),
                    true);
            return false;
        }
        LastingPowers.start(player, PowerTypes.DIVE, DIVE_TICKS, new Dive(player.getLookAngle()));
        StrikeMoves.sound(player, SoundEvents.PHANTOM_SWOOP, 1.2F, 1.4F);
        return true;
    }

    /** Neither a dive nor a leap still on its way down lets the ground hurt him. */
    static boolean allowsDamage(ServerPlayer player, DamageSource source) {
        return !source.is(DamageTypeTags.IS_FALL)
                || !(LastingPowers.isRunning(player, PowerTypes.DIVE)
                        || OmnitrixPowerService.isLeapFalling(player));
    }

    /** Whether there is nothing further for him to fall. */
    static boolean isDown(ServerPlayer player) {
        return standing(player) || inWater(player) || player.onClimbable() || player.isPassenger()
                || player.getAbilities().flying;
    }

    /**
     * Where the client last said he is. The server moves a player ahead of that by itself during
     * his own tick, which is when Forge steps the powers.
     */
    private static Vec3 reported(ServerPlayer player) {
        return new Vec3(player.xo, player.yo, player.zo);
    }

    private static AABB reportedBox(ServerPlayer player) {
        return player.getBoundingBox().move(reported(player).subtract(player.position()));
    }

    private static boolean standing(ServerPlayer player) {
        return !player.level().noCollision(player, reportedBox(player).move(0, -0.1, 0));
    }

    private static boolean inWater(ServerPlayer player) {
        return player.isInWater()
                || player.serverLevel().getFluidState(player.blockPosition()).is(FluidTags.WATER);
    }

    private static final class Leap implements LastingPowers.LastingPower {
        private Vec3 takeOff;
        private boolean gone;
        private boolean landed;

        @Override
        public boolean announced() {
            return true;
        }

        @Override
        public boolean step(ServerPlayer player, int age) {
            if (age < LEAP_DELAY) {
                return true;
            }
            player.resetFallDistance();
            if (age == LEAP_DELAY) {
                takeOff = reported(player);
                launch(player);
                return true;
            }
            if (inWater(player) || player.isPassenger()) {
                return false;
            }
            // the server's copy of the jump runs ahead of the client's: go by what he reports
            boolean standing = standing(player);
            Vec3 moved = reported(player).subtract(takeOff);
            gone |= !standing && (moved.horizontalDistanceSqr() > LEAP_GONE * LEAP_GONE
                    || Math.abs(moved.y) > LEAP_GONE);
            if (gone ? !standing : age < LEAP_DELAY + LEAP_BLOCKED_TICKS) {
                return true;
            }
            landed = true;
            land(player);
            return false;
        }

        @Override
        public void end(ServerPlayer player, boolean release) {
            if (!release) {
                return;
            }
            player.resetFallDistance();
            if (!landed) {
                OmnitrixPowerService.action(player, OmnitrixPowerService.ACTION_STOP);
            }
        }
    }

    private static void launch(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = Vec3.directionFromRotation(0, player.getYRot());
        // looking up trades distance for height, but he always gets some of both
        double forward = LEAP_SPEED * Math.max(0.35, Math.sqrt(1 - look.y * look.y));
        player.setDeltaMovement(flat.x * forward, LEAP_LIFT + 0.6 * Math.max(0, look.y),
                flat.z * forward);
        player.hurtMarked = true;
        StrikeMoves.sound(player, SoundEvents.GOAT_LONG_JUMP, 1.2F, 0.8F);
    }

    private static void land(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 feet = reported(player);
        AABB box = reportedBox(player);
        Vec3 centre = box.getCenter();
        AABB area = box.inflate(LANDING_RANGE, 1, LANDING_RANGE);
        var struck = PartSearch.living(level, area,
                entity -> entity.isAlive() && !OmnitrixPowerService.protects(player, entity),
                found -> PowerTargets.nearest(found.box(), feet).distanceTo(feet) <= LANDING_RANGE
                        && OmnitrixPowerService.sees(player, centre, found.centre()));
        LastingPowers.whileRunning(player, struck, reached -> {
            LivingEntity target = reached.target();
            if (PowerTargets.hit(player, target, 8.0F)) {
                Vec3 away = reached.centre().subtract(feet).multiply(1, 0, 1);
                if (away.lengthSqr() < 1.0e-4) {
                    away = Vec3.directionFromRotation(0, player.getYRot());
                }
                PowerTargets.shove(target, away.normalize().scale(1.0).add(0, 0.35, 0));
            }
        });
        level.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + 0.2, feet.z, 30, 1.2, 0.1, 1.2,
                0.05);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, feet.x, feet.y + 0.4, feet.z, 4, 1.0, 0.1,
                1.0, 0);
        StrikeMoves.sound(player, SoundEvents.PLAYER_BIG_FALL, 1.4F, 0.7F);
        OmnitrixPowerService.action(player, OmnitrixPowerService.ACTION_LEAP_LAND);
    }

    private static final class Dive implements LastingPowers.LastingPower {
        private final Vec3 direction;

        private Dive(Vec3 direction) {
            this.direction = direction;
        }

        @Override
        public boolean announced() {
            return true;
        }

        @Override
        public boolean step(ServerPlayer player, int age) {
            if (inWater(player) || player.isPassenger()) {
                return false;
            }
            player.resetFallDistance();
            // never on the key's own tick: the clip has not been sent yet
            if (age > 0 && met(player)) {
                burst(player);
                return false;
            }
            // sent again every tick, because flying damps it on the client
            player.setDeltaMovement(direction.scale(DIVE_SPEED));
            player.hurtMarked = true;
            Vec3 tail = player.getBoundingBox().getCenter().subtract(direction.scale(0.6));
            player.serverLevel()
                .sendParticles(ParticleTypes.ITEM_SLIME, tail.x, tail.y, tail.z, 2, 0.15, 0.15,
                        0.15, 0);
            return true;
        }

        /** Whether anything or any block is in the next tick's travel. */
        private boolean met(ServerPlayer player) {
            ServerLevel level = player.serverLevel();
            AABB box = player.getBoundingBox();
            if (player.onGround()) {
                return true;
            }
            for (double reach = 0.4; reach <= DIVE_SPEED + 0.1; reach += 0.4) {
                if (!level.noCollision(player, box.move(direction.scale(reach)))) {
                    return true;
                }
            }
            return !PartSearch.living(level,
                    box.expandTowards(direction.scale(DIVE_SPEED)).inflate(0.2),
                    entity -> entity.isAlive() && !OmnitrixPowerService.protects(player, entity))
                .isEmpty();
        }

        @Override
        public void end(ServerPlayer player, boolean release) {
            if (release) {
                comeOut(player);
            }
        }
    }

    private static void burst(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 centre = player.getBoundingBox().getCenter();
        AABB area = player.getBoundingBox().inflate(BURST_RANGE);
        var caught = PartSearch.living(level, area,
                entity -> entity.isAlive() && !OmnitrixPowerService.protects(player, entity),
                found -> {
                    Vec3 point = PowerTargets.nearest(found.box(), centre);
                    return point.distanceTo(centre) <= BURST_RANGE
                            && OmnitrixPowerService.sees(player, centre, point);
                });
        LastingPowers.whileRunning(player, caught, reached -> {
            LivingEntity target = reached.target();
            if (PowerTargets.hit(player, target, 12.0F) && !PowerTargets.unshakable(target)) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2),
                        player);
            }
        });
        level.sendParticles(
                new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SLIME_BALL)),
                centre.x, centre.y, centre.z, 40, 0.6, 0.5, 0.6, 0.2);
        StrikeMoves.sound(player, SoundEvents.SLIME_ATTACK, 1.5F, 0.7F);
        StrikeMoves.sound(player, SoundEvents.SLIME_BLOCK_BREAK, 1.5F, 0.8F);
    }

    /** Stops him where he is, in the air. */
    private static void comeOut(ServerPlayer player) {
        boolean low = player.onGround() || !player.serverLevel()
            .noCollision(player, player.getBoundingBox().move(0, -0.6, 0));
        // lifted off the floor, or the client would land and stop flying
        player.setDeltaMovement(0, low ? 0.25 : 0, 0);
        player.hurtMarked = true;
        var abilities = player.getAbilities();
        if (abilities.mayfly) {
            abilities.flying = true;
            player.onUpdateAbilities();
        }
        player.resetFallDistance();
        OmnitrixPowerService.protectFall(player, 20);
        OmnitrixPowerService.action(player, OmnitrixPowerService.ACTION_STOP);
    }
}
