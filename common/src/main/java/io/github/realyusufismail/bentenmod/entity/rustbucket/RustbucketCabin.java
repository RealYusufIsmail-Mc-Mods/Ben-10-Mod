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
package io.github.realyusufismail.bentenmod.entity.rustbucket;

import io.github.realyusufismail.bentenmod.core.init.TagsInit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

/** What of the outside world reaches those riding a {@link RustbucketEntity}. */
final class RustbucketCabin {
    /** As long as a player is safe from a second blow no stronger than the last. */
    private static final int BLOW_PAUSE = 10;

    private final RustbucketEntity vehicle;
    /** By attacker, what last landed here in place of on a rider. */
    private final Map<UUID, Blow> riderBlows = new HashMap<>();
    /** By rider, his fire ticks after his own last tick. */
    final Map<UUID, Integer> riderFire = new HashMap<>();

    private record Blow(DamageSource source, long tick, float amount) {
    }

    RustbucketCabin(RustbucketEntity vehicle) {
        this.vehicle = vehicle;
    }

    /** @see RustbucketEntity#shields */
    static boolean shields(LivingEntity victim, DamageSource source, float amount) {
        if (victim.level().isClientSide || !(victim instanceof Player rider) || !rider.isAlive()
                || !(rider.getVehicle() instanceof RustbucketEntity vehicle)) {
            return false;
        }
        // the cabin keeps out what it drives through, which never hurts the vehicle this way.
        // Asked of an invulnerable rider too, or lava would still show him alight
        if (!vehicle.isWreck() && source.is(TagsInit.DamageTypes.RUSTBUCKET_CABIN_KEEPS_OUT)) {
            vehicle.cabin.putOutNewFire(rider);
            return true;
        }
        if (rider.getAbilities().invulnerable || rider.isInvulnerableTo(source)) {
            return false;
        }
        if (vehicle.isWreck() && !vehicle.isThisTicksBlow(source)
                || !vehicle.cabin.isFromOutside(rider, source)) {
            return false;
        }
        vehicle.cabin.takeForRider(source, amount);
        vehicle.cabin.putOutNewFire(rider);
        return true;
    }

    /**
     * What he is carried through lights him again each tick, on both sides, and freezes him on the
     * server. A fire he brought aboard stays: the server's flag shows it whatever a client clears.
     * The server needs this where a hit never reaches {@link #shields}, as with fire damage off.
     */
    void keepOutOfCabin(Entity rider) {
        if (this.vehicle.level().isClientSide) {
            rider.clearFire();
            return;
        }
        if (rider.isInPowderSnow) {
            rider.setTicksFrozen(0);
        }
        if (this.vehicle.level()
            .getBlockStates(rider.getBoundingBox().deflate(RustbucketEntity.FACE))
            .anyMatch(state -> state.is(BlockTags.FIRE)
                    || state.getFluidState().is(FluidTags.LAVA))) {
            putOutNewFire(rider);
        }
    }

    /**
     * What touches a rider every tick, as a slime does, counts on the invulnerability a hit gives
     * him, which a shielded rider never gets. A shot already counts once.
     */
    private void takeForRider(DamageSource source, float amount) {
        Entity attacker = source.getDirectEntity();
        if (attacker == null || attacker instanceof Projectile) {
            this.vehicle.hurt(source, amount);
            return;
        }
        long now = this.vehicle.level().getGameTime();
        this.riderBlows.values().removeIf(blow -> now - blow.tick() >= BLOW_PAUSE);
        Blow last = this.riderBlows.get(attacker.getUUID());
        // one blast that reaches several riders is left to hurt, which counts it once
        if (last == null || last.source() == source && last.tick() == now) {
            if (this.vehicle.hurt(source, amount)) {
                this.riderBlows.put(attacker.getUUID(), new Blow(source, now, amount));
            }
        } else if (amount > last.amount() && this.vehicle.hurt(source, amount - last.amount())) {
            this.riderBlows.put(attacker.getUUID(), new Blow(last.source(), last.tick(), amount));
        }
    }

    /**
     * Lava, fire, lightning and Fire Aspect light their target before the hit that is then turned
     * away. A fire he had already stays.
     */
    private void putOutNewFire(Entity rider) {
        int now = rider.getRemainingFireTicks();
        rider.setRemainingFireTicks(
                Math.min(now, this.riderFire.getOrDefault(rider.getUUID(), now)));
    }

    /** Blows, shots and blasts. Not what is already inside him, nor what another rider does. */
    private boolean isFromOutside(Player rider, DamageSource source) {
        Entity cause = source.getEntity();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || cause != null && cause != rider && cause.getVehicle() == this.vehicle) {
            return false;
        }
        Entity direct = source.getDirectEntity();
        return source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_PROJECTILE)
                || source.is(DamageTypeTags.IS_LIGHTNING) || direct != null && direct != rider;
    }
}
