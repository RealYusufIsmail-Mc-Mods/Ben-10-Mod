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

import io.github.realyusufismail.bentenmod.core.init.TagsInit;
import io.github.realyusufismail.bentenmod.entity.part.PartSearch;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Frankenstrike's pulse: loose things and anything metal come to him. */
final class MagneticPull {
    static final double RANGE = 12.0;

    private MagneticPull() {}

    /** False, and no cooldown, when there is nothing in reach to move. */
    static boolean pulse(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 centre = player.getBoundingBox().getCenter();
        AABB area = player.getBoundingBox().inflate(RANGE);
        List<Entity> loose = level.getEntities(player, area,
                entity -> isLoose(player, entity) && reaches(player, centre, entity));
        var metal = PartSearch.living(level, area,
                entity -> entity.isAlive() && pulls(player, entity), found -> {
                    Vec3 point = PowerTargets.nearest(found.box(), centre);
                    return point.distanceTo(centre) <= RANGE
                            && OmnitrixPowerService.sees(player, centre, point);
                });
        if (loose.isEmpty() && metal.isEmpty()) {
            return false;
        }
        for (Entity entity : loose) {
            if (entity instanceof AbstractArrow arrow) {
                arrow.setDeltaMovement(0, -0.1, 0);
            } else {
                entity.setDeltaMovement(
                        centre.subtract(entity.position()).scale(0.11).add(0, 0.2, 0));
            }
            entity.hasImpulse = true;
            entity.hurtMarked = true;
            spark(level, entity);
        }
        metal.forEach(reached -> {
            drag(player, reached.target());
            spark(level, reached.target());
        });
        StrikeMoves.sound(player, SoundEvents.LODESTONE_COMPASS_LOCK, 2.0F, 0.5F);
        StrikeMoves.sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6F, 1.6F);
        return true;
    }

    /** Drops, experience, and somebody else's arrow or trident that is still in the air. */
    private static boolean isLoose(ServerPlayer player, Entity entity) {
        if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
            return entity.isAlive();
        }
        return entity instanceof AbstractArrow arrow && arrow.getOwner() != player
                && inFlight(arrow);
    }

    private static boolean inFlight(AbstractArrow arrow) {
        CompoundTag saved = new CompoundTag();
        arrow.addAdditionalSaveData(saved);
        return !saved.getBoolean("inGround");
    }

    private static boolean reaches(ServerPlayer player, Vec3 centre, Entity entity) {
        Vec3 at = entity.getBoundingBox().getCenter();
        return at.distanceTo(centre) <= RANGE && OmnitrixPowerService.sees(player, centre, at);
    }

    private static boolean pulls(ServerPlayer player, LivingEntity target) {
        if (isMachine(target)) {
            // an iron golem resists knockback, but it is nothing but metal
            return !OmnitrixPowerService.protects(player, target)
                    && !target.getType().is(TagsInit.EntityTypes.UNSHAKABLE);
        }
        return target instanceof Mob && wearsMetal(target)
                && OmnitrixPowerService.canPull(player, target);
    }

    private static boolean isMachine(LivingEntity target) {
        return target.getType() == EntityType.IRON_GOLEM
                || target.getType().is(TagsInit.EntityTypes.WAR_MACHINES);
    }

    private static boolean wearsMetal(LivingEntity target) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (target.getItemBySlot(slot).is(TagsInit.Items.MAGNETIC)) {
                return true;
            }
        }
        return false;
    }

    private static void drag(ServerPlayer player, LivingEntity target) {
        Vec3 toward = player.position().subtract(target.position());
        double speed = Math.min(2.2, 0.6 + toward.length() * 0.12);
        target.setDeltaMovement(toward.normalize().scale(speed).add(0, 0.25, 0));
        target.hasImpulse = true;
        target.hurtMarked = true;
        target.fallDistance = 0;
    }

    private static void spark(ServerLevel level, Entity entity) {
        Vec3 at = entity.getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 6, 0.2, 0.2, 0.2, 0.05);
    }
}
