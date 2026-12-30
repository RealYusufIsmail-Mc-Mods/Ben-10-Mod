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
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Second powers that change what the body can do for a while: Cannonbolt's shell, Snare-oh's loose
 * bandages and Grey Matter's clinging, with what each does to damage.
 */
public final class BodyPowers {
    static final int SHELL_TICKS = 60;
    static final int SLIP_TICKS = 60;
    static final int CLIMB_TICKS = 200;
    /** Transient, so it is never saved with the player. */
    public static final UUID SHELL_SPEED_ID =
            UUID.fromString("6f0c2a52-3b4e-4f55-9d0b-1c6a1c9e7a41");
    private static final float SHELL_KEEPS = 0.2F;
    /** How close whoever hit the shell has to be for the blow to count as melee. */
    private static final double SHELL_REACH = 5.0;
    private static final int HIDE_TICKS = 6;

    private BodyPowers() {}

    static void shellGuard(ServerPlayer player) {
        LastingPowers.start(player, PowerTypes.SHELL_GUARD, SHELL_TICKS, new Shell());
        StrikeMoves.sound(player, SoundEvents.SHULKER_CLOSE, 1.3F, 0.7F);
    }

    static void slipPast(ServerPlayer player) {
        LastingPowers.start(player, PowerTypes.SLIP_PAST, SLIP_TICKS, new Slip());
        StrikeMoves.sound(player, SoundEvents.WOOL_BREAK, 1.5F, 0.6F);
    }

    static void climbAndHide(ServerPlayer player) {
        LastingPowers.start(player, PowerTypes.CLIMB_AND_HIDE, CLIMB_TICKS, new Cling());
        StrikeMoves.sound(player, SoundEvents.SPIDER_STEP, 1.5F, 1.6F);
    }

    /** False when the hit goes straight through him, or is a fall he is clinging against. */
    static boolean allowsDamage(ServerPlayer player, DamageSource source) {
        if (source.is(DamageTypeTags.IS_FALL)) {
            return !LastingPowers.isRunning(player, PowerTypes.CLIMB_AND_HIDE);
        }
        if (!LastingPowers.isRunning(player, PowerTypes.SLIP_PAST)) {
            return true;
        }
        return source.is(DamageTypeTags.IS_EXPLOSION)
                || !(source.is(DamageTypeTags.IS_PROJECTILE) || isMelee(source));
    }

    static boolean passesThrough(Entity target) {
        if (target instanceof ServerPlayer player) {
            return LastingPowers.isRunning(player, PowerTypes.SLIP_PAST);
        }
        if (!(target instanceof Player player) || !player.level().isClientSide) {
            return false;
        }
        OmnitrixSnapshot state = ClientOmnitrixState.get(player.getUUID());
        return state != null && state.currentAlien() != null
                && state.currentAlien().getPath().equals("snareoh")
                && state.secondPowerUntil() > player.level().getGameTime();
    }

    /** What is left of an accepted hit, throwing back whoever struck the shell by hand. */
    static float guard(ServerPlayer player, DamageSource source, float amount) {
        if (!LastingPowers.isRunning(player, PowerTypes.SHELL_GUARD)
                || source.is(DamageTypeTags.BYPASSES_ARMOR)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return amount;
        }
        if (isMelee(source) && source.getEntity() instanceof LivingEntity attacker
                && attacker == source.getDirectEntity()) {
            throwBack(player, attacker);
        }
        return amount * SHELL_KEEPS;
    }

    /** A hit of his own gives him away. */
    static void onHitDealt(ServerPlayer player) {
        if (LastingPowers.isRunning(player, PowerTypes.CLIMB_AND_HIDE)
                || LastingPowers.isRunning(player, PowerTypes.SLIP_PAST)) {
            LastingPowers.stop(player, true);
        }
    }

    /** As a hit by hand does, for a shot loosed while the power ran but not one already flying. */
    static void onShotHit(ServerPlayer player, Projectile shot) {
        // one more for a shot loosed between the key and the power's next tick
        if (shot.tickCount <= LastingPowers.age(player) + 1) {
            onHitDealt(player);
        }
    }

    private static boolean isMelee(DamageSource source) {
        return source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)
                || source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.STING);
    }

    /** A push and nothing else, so two shells can't keep hitting each other. */
    private static void throwBack(ServerPlayer player, LivingEntity attacker) {
        Vec3 centre = player.getBoundingBox().getCenter();
        if (OmnitrixPowerService.protects(player, attacker)
                || PowerTargets.nearest(attacker.getBoundingBox(), centre)
                    .distanceTo(centre) > SHELL_REACH) {
            return;
        }
        Vec3 away = attacker.position().subtract(player.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0e-4) {
            away = Vec3.directionFromRotation(0, player.getYRot());
        }
        PowerTargets.shove(attacker, away.normalize().scale(1.4).add(0, 0.4, 0));
        StrikeMoves.sound(player, SoundEvents.SHIELD_BLOCK, 1.2F, 0.6F);
    }

    /** Cannonbolt: shut tight and unable to walk; the client holds the player still. */
    private static final class Shell implements LastingPowers.LastingPower {
        @Override
        public boolean announced() {
            return true;
        }

        @Override
        public boolean step(ServerPlayer player, int age) {
            AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (age == 0 && speed != null && speed.getModifier(SHELL_SPEED_ID) == null) {
                speed.addTransientModifier(new AttributeModifier(SHELL_SPEED_ID, "Shell guard",
                        -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
            return true;
        }

        @Override
        public void end(ServerPlayer player, boolean release) {
            AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.removeModifier(SHELL_SPEED_ID);
            }
            if (release) {
                StrikeMoves.sound(player, SoundEvents.SHULKER_OPEN, 1.3F, 0.7F);
                OmnitrixPowerService.action(player, OmnitrixPowerService.ACTION_STOP);
            }
        }
    }

    private static final class Slip implements LastingPowers.LastingPower {
        private static final ItemParticleOption BANDAGE =
                new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.PAPER));

        @Override
        public boolean announced() {
            return true;
        }

        @Override
        public boolean step(ServerPlayer player, int age) {
            if (age % 3 == 0) {
                double half = player.getBbHeight() / 2;
                player.serverLevel()
                    .sendParticles(BANDAGE, player.getX(), player.getY() + half, player.getZ(), 4,
                            0.35, half * 0.6, 0.35, 0.02);
            }
            return true;
        }

        @Override
        public void end(ServerPlayer player, boolean release) {
            if (release) {
                OmnitrixPowerService.action(player, OmnitrixPowerService.ACTION_STOP);
            }
        }
    }

    /** Grey Matter: the climbing is the client's (WallClimbing); hiding is the server's. */
    private static final class Cling implements LastingPowers.LastingPower {
        @Override
        public boolean announced() {
            return true;
        }

        @Override
        public boolean step(ServerPlayer player, int age) {
            player.resetFallDistance();
            if (player.isShiftKeyDown()) {
                hide(player);
            } else {
                unhide(player);
            }
            return true;
        }

        @Override
        public void end(ServerPlayer player, boolean release) {
            unhide(player);
        }
    }

    private static void hide(ServerPlayer player) {
        MobEffectInstance current = player.getEffect(MobEffects.INVISIBILITY);
        // a potion of his own is left to run; ours is short, so none of it is left over
        if (current == null || isHiding(current)) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, HIDE_TICKS, 0, true,
                    false, false));
        }
        player.serverLevel()
            .getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48),
                    mob -> mob.getTarget() == player)
            .forEach(mob -> mob.setTarget(null));
    }

    private static void unhide(ServerPlayer player) {
        MobEffectInstance current = player.getEffect(MobEffects.INVISIBILITY);
        if (current != null && isHiding(current)) {
            player.removeEffect(MobEffects.INVISIBILITY);
        }
    }

    private static boolean isHiding(MobEffectInstance effect) {
        return effect.isAmbient() && !effect.isVisible() && !effect.showIcon()
                && !effect.isInfiniteDuration() && effect.getDuration() <= HIDE_TICKS;
    }
}
