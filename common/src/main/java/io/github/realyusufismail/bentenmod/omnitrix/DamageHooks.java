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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;

/** What the aliens' moves do to damage. Both loaders call these. */
public final class DamageHooks {
    private DamageHooks() {}

    /** Asked before a hit is dealt. False when it must not happen at all. */
    public static boolean allowsDamage(LivingEntity victim, DamageSource source) {
        return TakeOver.allowsDamage(victim, source) && (!(victim instanceof ServerPlayer player)
                || BodyPowers.allowsDamage(player, source)
                        && AirPowers.allowsDamage(player, source));
    }

    /**
     * The same for a hit of a known size, which a vehicle may take for its rider. Asked last, as it
     * deals that hit to the vehicle.
     */
    public static boolean allowsDamage(LivingEntity victim, DamageSource source, float amount) {
        return allowsDamage(victim, source) && !RustbucketEntity.shields(victim, source, amount);
    }

    /** Whether a projectile flies on through this entity. Asked on both sides. */
    public static boolean passesThrough(Entity target) {
        return BodyPowers.passesThrough(target);
    }

    /** Called for every accepted hit before armour. Returns the amount to apply. */
    public static float onHurt(LivingEntity victim, DamageSource source, float amount) {
        // only what he deals by hand or power: not thorns, nor what was already in the air
        if (source.getDirectEntity() instanceof ServerPlayer attacker && attacker != victim
                && !source.is(DamageTypes.THORNS)) {
            BodyPowers.onHitDealt(attacker);
        }
        if (source.getDirectEntity() instanceof Projectile shot
                && source.getEntity() instanceof ServerPlayer shooter && shooter != victim) {
            BodyPowers.onShotHit(shooter, shot);
        }
        TakeOver.onHurt(victim, source);
        if (victim instanceof ServerPlayer player) {
            amount = BodyPowers.guard(player, source, amount);
        }
        return FourArmsMoves.onHurt(victim, source, amount);
    }
}
