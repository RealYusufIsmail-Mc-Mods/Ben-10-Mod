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

import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.entity.BossChatter;
import io.github.realyusufismail.bentenmod.entity.SixSixEntity;
import io.github.realyusufismail.bentenmod.rift.RiftFight;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * Sends SixSix after players who wear the Omnitrix: first after one or two days, then every few
 * days. He flies in from the open sky, so he waits while the player is underground or indoors.
 */
public final class BountyHunt {
    private static final int DAY = 24_000;
    public static final int FIRST_HUNT_MIN = DAY;
    public static final int FIRST_HUNT_MAX = 2 * DAY;
    public static final int NEXT_HUNT_MIN = 4 * DAY;
    public static final int NEXT_HUNT_MAX = 7 * DAY;
    /** How long he waits when the time has come but he can't fly in. */
    private static final int RETRY_TICKS = 1_200;
    private static final int LOGIN_GRACE_TICKS = 6_000;
    private static final double ALREADY_HUNTED_RANGE = 96.0;

    private BountyHunt() {}

    /** Runs every tick for every player, on the server. */
    public static void tick(ServerPlayer player) {
        if (!OmnitrixService.isEquipped(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        OmnitrixSavedData data = OmnitrixSavedData.get(level);
        long now = level.getServer().overworld().getGameTime();
        long huntAt = data.bountyHuntAt(player.getUUID());
        RandomSource random = level.getRandom();
        if (huntAt < 0) {
            data.scheduleBountyHunt(player.getUUID(),
                    now + random.nextIntBetweenInclusive(FIRST_HUNT_MIN, FIRST_HUNT_MAX));
        } else if (now > huntAt + 2 * RETRY_TICKS) {
            // the date passed while the player was offline: let them settle in first
            data.scheduleBountyHunt(player.getUUID(), now + LOGIN_GRACE_TICKS);
        } else if (now >= huntAt) {
            boolean arrived = canHunt(player, level) && spawnNear(player, level) != null;
            data.scheduleBountyHunt(player.getUUID(),
                    now + (arrived ? random.nextIntBetweenInclusive(NEXT_HUNT_MIN, NEXT_HUNT_MAX)
                            : RETRY_TICKS));
        }
    }

    /** Rules every hunter follows, whoever sends them. */
    public static boolean isFairGame(ServerPlayer player, ServerLevel level) {
        return level.getDifficulty() != Difficulty.PEACEFUL
                && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) && player.isAlive()
                && player.gameMode.isSurvival() && !RiftFight.isRift(level);
    }

    private static boolean canHunt(ServerPlayer player, ServerLevel level) {
        return isFairGame(player, level) && level.dimensionType().hasSkyLight()
                && level.canSeeSky(player.blockPosition())
                && level
                    .getEntitiesOfClass(SixSixEntity.class,
                            player.getBoundingBox().inflate(ALREADY_HUNTED_RANGE))
                    .isEmpty();
    }

    /** Puts him in clear air 24 to 36 blocks out and well above the ground, facing his mark. */
    @Nullable
    public static SixSixEntity spawnNear(ServerPlayer player, ServerLevel level) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = 24.0 + random.nextDouble() * 12.0;
            double x = player.getX() + Math.cos(angle) * distance;
            double z = player.getZ() + Math.sin(angle) * distance;
            BlockPos column = BlockPos.containing(x, player.getY(), z);
            if (!level.isPositionEntityTicking(column)
                    || !level.getWorldBorder().isWithinBounds(column)) {
                continue;
            }
            int ground =
                    level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
            double y = Math.max(ground, player.getY()) + 10.0;
            SixSixEntity hunter = EntityTypesInit.SIXSIX.get().create(level);
            if (hunter == null || y + 3.0 >= level.getMaxBuildHeight()) {
                return null;
            }
            float yaw = (float) Math.toDegrees(Math.atan2(player.getZ() - z, player.getX() - x))
                    - 90.0F;
            hunter.moveTo(x, y, z, yaw, 0.0F);
            hunter.setYBodyRot(yaw);
            hunter.setYHeadRot(yaw);
            if (level.noCollision(hunter) && level.addFreshEntity(hunter)) {
                hunter.setTarget(player);
                BossChatter.sayVariant(hunter, ChatFormatting.LIGHT_PURPLE, "sixsix.arrival", 2,
                        player.getName());
                return hunter;
            }
            hunter.discard();
        }
        return null;
    }
}
