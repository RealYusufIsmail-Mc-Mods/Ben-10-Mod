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
package io.github.realyusufismail.bentenmod.worldgen;

import io.github.realyusufismail.bentenmod.core.item.NullVoidProjectorItem;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Safety net for the Null Void's thin islands: a player who falls under the lowest island is thrown
 * back to the last solid ground they stood on (#138).
 */
public final class NullVoidRescue {

    /**
     * The Null Void's noise settings start at y 0 ({@code worldgen/noise_settings/null_void.json}),
     * so nothing generates under this line.
     */
    public static final int RESCUE_Y = 0;
    /** Two hearts, taken only from a healthy survival or adventure player. */
    public static final float DAMAGE = 4.0F;
    public static final float MIN_HEALTH_FOR_DAMAGE = 4.0F;

    private static final Map<UUID, Vec3> LAST_GROUND = new ConcurrentHashMap<>();

    private NullVoidRescue() {}

    public static void forget(ServerPlayer player) {
        LAST_GROUND.remove(player.getUUID());
    }

    /** Runs every tick for every player on both loaders. */
    public static void tick(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (!level.dimension().equals(NullVoidWorldgen.DIMENSION) || player.isSpectator()) {
            LAST_GROUND.remove(player.getUUID());
            return;
        }
        if (player.getY() < RESCUE_Y) {
            rescue(player, level);
            return;
        }
        BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        if (player.onGround() && !player.isInWater() && !player.isInLava()
                && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
            LAST_GROUND.put(player.getUUID(),
                    new Vec3(below.getX() + 0.5, below.getY() + 1.0, below.getZ() + 0.5));
        }
    }

    /** Survival and adventure players are hurt, but never by enough to kill them. */
    public static boolean shouldHurt(ServerPlayer player) {
        return !player.isCreative() && !player.isSpectator()
                && player.getHealth() > MIN_HEALTH_FOR_DAMAGE;
    }

    private static void rescue(ServerPlayer player, ServerLevel level) {
        Vec3 target = LAST_GROUND.get(player.getUUID());
        if (target == null) {
            BlockPos origin = player.blockPosition();
            BlockPos landing = NullVoidProjectorItem.findSafeLanding(level, origin);
            if (landing == null) {
                landing = NullVoidProjectorItem.buildFallbackPad(level, origin).above();
            }
            target = new Vec3(landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5);
        }
        float yaw = NullVoidProjectorItem.yawOverGround(level, BlockPos.containing(target),
                player.getYRot());
        player.teleportTo(level, target.x, target.y, target.z, java.util.Set.of(), yaw,
                player.getXRot());
        // A player without a live connection (tests) is not moved by teleportTo alone.
        player.moveTo(target.x, target.y, target.z, yaw, player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1.0F, 0.8F);
        level.sendParticles(ParticleTypes.PORTAL, target.x, target.y + 1.0, target.z, 40, 0.4, 0.8,
                0.4, 0.2);
        player.displayClientMessage(Component.translatable("message.bentenmod.null_void_rescued"),
                true);
        if (shouldHurt(player)) {
            player.hurt(level.damageSources().magic(), DAMAGE);
        }
        player.fallDistance = 0.0F;
    }
}
