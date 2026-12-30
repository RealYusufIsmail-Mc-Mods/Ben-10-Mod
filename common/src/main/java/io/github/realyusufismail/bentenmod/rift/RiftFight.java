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
package io.github.realyusufismail.bentenmod.rift;

import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.core.item.NullVoidProjectorItem;
import io.github.realyusufismail.bentenmod.entity.RiftPortalEntity;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSavedData.ReturnPoint;
import io.github.realyusufismail.bentenmod.platform.Services;
import io.github.realyusufismail.bentenmod.worldgen.RiftWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.Set;

/**
 * Travel to and from the Diagon rift and the rules of the fight. This is the only place that
 * changes {@link RiftSavedData}.
 */
public final class RiftFight {
    /** A player this far under the arena's centre has fallen out of it. */
    private static final int FALL_DEPTH = 24;
    private static final int LEASH_RADIUS = 80;
    /** Facing north, from the arrival platform towards the centre. */
    private static final float ARRIVAL_YAW = 180.0F;

    private RiftFight() {}

    public static boolean isRift(Level level) {
        return level.dimension().equals(RiftWorldgen.DIMENSION);
    }

    public static boolean enter(ServerPlayer player) {
        ServerLevel rift = player.server.getLevel(RiftWorldgen.DIMENSION);
        return rift != null && enter(player, rift, RiftArena.CENTRE);
    }

    /**
     * Sends a player to the arrival platform. The first one into an empty arena starts a fresh
     * fight; anyone after that joins it.
     */
    public static boolean enter(ServerPlayer player, ServerLevel level, BlockPos centre) {
        player.stopRiding();
        RiftSavedData data = RiftSavedData.get(level);
        if (player.serverLevel() != level) {
            data.setReturnPoint(player.getUUID(),
                    new ReturnPoint(player.serverLevel().dimension().location(), player.getX(),
                            player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
        }
        if (level.players()
            .stream()
            .noneMatch(other -> other != player && other.isAlive() && !other.isSpectator())) {
            startFight(level, centre);
        }
        BlockPos arrival = RiftArena.arrival(centre);
        ensureFloor(level, arrival);
        boolean entered = travel(player, level, Vec3.atBottomCenterOf(arrival), ARRIVAL_YAW, 0.0F);
        if (entered) {
            data.setKeyCarrier(player.getUUID(), carriesKey(player));
        }
        return entered;
    }

    /**
     * Puts the arena back together under a new fight id and pays out any loot the last fight still
     * owes.
     */
    public static void startFight(ServerLevel level, BlockPos centre) {
        RiftSavedData data = RiftSavedData.get(level);
        data.setFightId(data.fightId() + 1);
        RiftArena.build(level, centre);
        data.setState(RiftSavedData.State.ACTIVE);
        dropUnpaidLoot(level, centre, data);
        spawnFight(level, centre, data.fightId());
    }

    /** Everything a new fight puts into the arena: for now, only the exit gate. */
    public static void spawnFight(ServerLevel level, BlockPos centre, int fightId) {
        Vec3 spot = exitGateSpot(centre);
        level
            .getEntitiesOfClass(RiftPortalEntity.class, new AABB(spot, spot).inflate(8.0),
                    RiftPortalEntity::isExitGate)
            .forEach(RiftPortalEntity::discard);
        RiftPortalEntity gate = EntityTypesInit.RIFT_PORTAL.get().create(level);
        if (gate != null) {
            gate.makeExitGate(fightId);
            gate.setPos(spot);
            level.addFreshEntity(gate);
        }
    }

    /** The back of the arrival platform, clear of the spot players land on. */
    public static Vec3 exitGateSpot(BlockPos centre) {
        return Vec3.atBottomCenterOf(RiftArena.arrival(centre).south(2));
    }

    /**
     * Sends a player back where they came from, or to their respawn point or the world spawn when
     * that place is gone.
     */
    public static boolean leave(ServerPlayer player) {
        player.stopRiding();
        RiftSavedData data = RiftSavedData.get(player.serverLevel());
        ReturnPoint point = data.returnPoint(player.getUUID());
        boolean left = returnTo(player, point) || returnToRespawn(player) || returnToSpawn(player);
        if (left) {
            data.removeReturnPoint(player.getUUID());
            data.setKeyCarrier(player.getUUID(), false);
        }
        return left;
    }

    private static boolean returnTo(ServerPlayer player, ReturnPoint point) {
        if (point == null) {
            return false;
        }
        ServerLevel target =
                player.server.getLevel(ResourceKey.create(Registries.DIMENSION, point.dimension()));
        if (target == null || isRift(target)) {
            return false;
        }
        return land(player, target, new Vec3(point.x(), point.y(), point.z()), point.yaw(),
                point.pitch());
    }

    private static boolean returnToRespawn(ServerPlayer player) {
        BlockPos respawn = player.getRespawnPosition();
        ServerLevel target = player.server.getLevel(player.getRespawnDimension());
        if (respawn == null || target == null || isRift(target)) {
            return false;
        }
        // true: leaving the rift must not use up a respawn anchor charge
        Optional<Vec3> spot = Player.findRespawnPositionAndUseSpawnBlock(target, respawn,
                player.getRespawnAngle(), player.isRespawnForced(), true);
        return spot.isPresent() && land(player, target, spot.get(), player.getRespawnAngle(), 0.0F);
    }

    private static boolean returnToSpawn(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        Vec3 spawn = Vec3.atBottomCenterOf(overworld.getSharedSpawnPos());
        Vec3 spot =
                NullVoidProjectorItem.safeReturnSpot(overworld, player, spawn.x, spawn.y, spawn.z);
        return travel(player, overworld, spot, overworld.getSharedSpawnAngle(), 0.0F);
    }

    private static boolean land(ServerPlayer player, ServerLevel target, Vec3 wanted, float yaw,
            float pitch) {
        Vec3 spot =
                NullVoidProjectorItem.safeReturnSpot(target, player, wanted.x, wanted.y, wanted.z);
        // an empty column has nothing to land on
        return spot.y > target.getMinBuildHeight() && travel(player, target, spot, yaw, pitch);
    }

    public static void tick(ServerPlayer player) {
        if (isRift(player.serverLevel())) {
            tick(player, player.serverLevel(), RiftArena.CENTRE);
        }
    }

    /** Puts a player who has left the arena back on the arrival platform, unhurt. */
    public static void tick(ServerPlayer player, ServerLevel level, BlockPos centre) {
        if (player.serverLevel() != level || player.isSpectator() || !player.isAlive()) {
            return;
        }
        RiftSavedData.get(level).setKeyCarrier(player.getUUID(), carriesKey(player));
        double dx = player.getX() - (centre.getX() + 0.5);
        double dz = player.getZ() - (centre.getZ() + 0.5);
        if (player.getY() >= centre.getY() - FALL_DEPTH
                && dx * dx + dz * dz <= LEASH_RADIUS * LEASH_RADIUS) {
            return;
        }
        BlockPos arrival = RiftArena.arrival(centre);
        ensureFloor(level, arrival);
        player.stopFallFlying();
        travel(player, level, Vec3.atBottomCenterOf(arrival), ARRIVAL_YAW, 0.0F);
        player.displayClientMessage(Component.translatable("message.bentenmod.rift_rescued"), true);
    }

    /**
     * A death in the rift leaves the key somewhere only that key can reach, so a player who was
     * carrying one and respawns without it gets another.
     */
    public static void onRespawn(ServerPlayer player) {
        boolean diedInRift = player.getLastDeathLocation()
            .map(GlobalPos::dimension)
            .filter(RiftWorldgen.DIMENSION::equals)
            .isPresent();
        RiftSavedData data = RiftSavedData.get(player.serverLevel());
        if (!diedInRift || !data.isKeyCarrier(player.getUUID())) {
            return;
        }
        data.setKeyCarrier(player.getUUID(), false);
        if (carriesKey(player)) {
            return;
        }
        ItemStack key = new ItemStack(ItemInit.RIFT_KEY.get());
        if (!player.getInventory().add(key)) {
            player.drop(key, false);
        }
        player.sendSystemMessage(Component.translatable("message.bentenmod.rift_key_returned"));
    }

    /** Fight id 0 means an entity that is not part of a fight, which is never stale. */
    public static boolean isStale(ServerLevel level, int fightId) {
        return fightId != 0 && fightId != RiftSavedData.get(level).fightId();
    }

    public static void onBossDeath(ServerLevel level) {
        RiftSavedData.get(level).setState(RiftSavedData.State.WON);
    }

    public static void lootPaid(ServerLevel level) {
        RiftSavedData.get(level).setUnpaidLoot(0);
    }

    private static void dropUnpaidLoot(ServerLevel level, BlockPos centre, RiftSavedData data) {
        int owed = data.unpaidLoot();
        if (owed <= 0) {
            return;
        }
        Vec3 spot = Vec3.atBottomCenterOf(RiftArena.arrival(centre));
        int stackSize = ItemInit.CELESTIALSAPIEN_DNA.get().getMaxStackSize();
        while (owed > 0) {
            int count = Math.min(owed, stackSize);
            ItemEntity loot = new ItemEntity(level, spot.x, spot.y, spot.z,
                    new ItemStack(ItemInit.CELESTIALSAPIEN_DNA.get(), count), 0.0, 0.0, 0.0);
            loot.setUnlimitedLifetime();
            level.addFreshEntity(loot);
            owed -= count;
        }
        lootPaid(level);
    }

    private static boolean carriesKey(ServerPlayer player) {
        return player.containerMenu.getCarried().is(ItemInit.RIFT_KEY.get())
                || player.getInventory().contains(new ItemStack(ItemInit.RIFT_KEY.get()));
    }

    /** The platform can be mined; without this a rescued player would fall for ever. */
    private static void ensureFloor(ServerLevel level, BlockPos feet) {
        BlockPos floor = feet.below();
        if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) {
            level.setBlockAndUpdate(floor, Blocks.PRISMARINE_BRICKS.defaultBlockState());
        }
    }

    private static boolean travel(ServerPlayer player, ServerLevel level, Vec3 spot, float yaw,
            float pitch) {
        Services.PLATFORM.sendPortalTravelEffect(player);
        if (!player.teleportTo(level, spot.x, spot.y, spot.z, Set.of(), yaw, pitch)) {
            return false;
        }
        // A player without a live connection (tests) is not moved by teleportTo alone.
        player.moveTo(spot.x, spot.y, spot.z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        return true;
    }
}
