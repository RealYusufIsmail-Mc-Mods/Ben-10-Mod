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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a power may do to the things it reaches. */
public final class PowerTargets {
    private PowerTargets() {}

    /** Bosses and fixed things take damage but are never moved, stunned, frozen or thrown. */
    public static boolean unshakable(LivingEntity target) {
        return target.getType().is(TagsInit.EntityTypes.UNSHAKABLE)
                || target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0;
    }

    /**
     * Player damage, without the knockback vanilla adds on an unshakable target.
     *
     * @return false when the hit was refused, and then nothing else should happen to the target
     */
    static boolean hit(ServerPlayer player, LivingEntity target, float damage) {
        return hit(target, player.damageSources().playerAttack(player), damage);
    }

    /** The same for damage of another kind, such as a vehicle's. */
    public static boolean hit(LivingEntity target, DamageSource source, float damage) {
        Vec3 before = target.getDeltaMovement();
        boolean hurt = target.hurt(source, damage);
        if (unshakable(target)) {
            target.setDeltaMovement(before);
        }
        return hurt;
    }

    /** Sets a target moving. The more it resists knockback, the more it keeps its own motion. */
    public static void shove(LivingEntity target, Vec3 velocity) {
        if (unshakable(target)) {
            return;
        }
        double resistance = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        target.setDeltaMovement(
                target.getDeltaMovement().scale(resistance).add(velocity.scale(1.0 - resistance)));
        target.hurtMarked = true;
    }

    /** The point of a box closest to {@code from}. */
    public static Vec3 nearest(AABB box, Vec3 from) {
        return new Vec3(Mth.clamp(from.x, box.minX, box.maxX),
                Mth.clamp(from.y, box.minY, box.maxY), Mth.clamp(from.z, box.minZ, box.maxZ));
    }
}
