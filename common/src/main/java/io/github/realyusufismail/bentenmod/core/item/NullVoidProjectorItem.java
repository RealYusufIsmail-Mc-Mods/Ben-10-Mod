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
package io.github.realyusufismail.bentenmod.core.item;

import io.github.realyusufismail.bentenmod.advancement.OmnitrixTriggers;
import io.github.realyusufismail.bentenmod.core.init.BlockInit;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.entity.NullVoidPortalEntity;
import io.github.realyusufismail.bentenmod.entity.PlumberEntity;
import io.github.realyusufismail.bentenmod.entity.part.HitboxPartEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketPartEntity;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSavedData;
import io.github.realyusufismail.bentenmod.platform.Services;
import io.github.realyusufismail.bentenmod.rift.RiftFight;
import io.github.realyusufismail.bentenmod.rift.RiftMob;
import io.github.realyusufismail.bentenmod.worldgen.NullVoidWorldgen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public class NullVoidProjectorItem extends Item {
    public static final int COOLDOWN_TICKS = 100;
    private static final int LANDING_SEARCH_RADIUS = 96;
    private static final int ISLAND_HINT_RADIUS = 256;
    private static final int FALLBACK_Y = 100;
    private static final int LANDING_MARGIN = 2;
    private static final int WALK_OUT = 12;

    public NullVoidProjectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player,
            InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }
        if (serverPlayer.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (RiftFight.isRift(serverPlayer.level())) {
            serverPlayer.displayClientMessage(
                    Component.translatable("message.bentenmod.rift_projector_refused"), true);
            return InteractionResultHolder.fail(stack);
        }
        Vec3 look = serverPlayer.getLookAngle();
        double x = serverPlayer.getX() + look.x * 3.0;
        double y = serverPlayer.getEyeY() - 1.5;
        double z = serverPlayer.getZ() + look.z * 3.0;
        NullVoidPortalEntity portal =
                EntityTypesInit.NULL_VOID_PORTAL.get().create(serverPlayer.serverLevel());
        if (portal == null) {
            return InteractionResultHolder.fail(stack);
        }
        portal.setOwner(serverPlayer.getUUID());
        portal.setPos(x, y, z);
        portal.setYRot(serverPlayer.getYRot() + 180.0F);
        if (!serverPlayer.serverLevel().addFreshEntity(portal)) {
            return InteractionResultHolder.fail(stack);
        }

        serverPlayer.serverLevel()
            .playSound(null, BlockPos.containing(x, y, z), SoundEvents.PORTAL_TRAVEL,
                    SoundSource.BLOCKS, 0.85F, 0.88F);
        stack.hurtAndBreak(1, serverPlayer, broken -> broken.broadcastBreakEvent(hand));
        serverPlayer.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(ItemInit.NULL_CRYSTAL.get());
    }

    public static boolean transferPlayer(ServerPlayer player) {
        OmnitrixSavedData data = OmnitrixSavedData.get(player.serverLevel());
        boolean returning = player.serverLevel().dimension().equals(NullVoidWorldgen.DIMENSION);
        return returning ? returnPlayer(player, data) : enterNullVoid(player, data);
    }

    public static boolean enterNullVoid(ServerPlayer player, OmnitrixSavedData data) {
        ServerLevel target = player.serverLevel().getServer().getLevel(NullVoidWorldgen.DIMENSION);
        // there is only one return point, and a trip from the rift would overwrite it
        if (target == null || RiftFight.isRift(player.level())) {
            return false;
        }

        BlockPos origin = player.blockPosition();
        BlockPos landing = findSafeLanding(target, origin);
        boolean fallback = landing == null;
        BlockPos nearestIsland = null;
        BlockPos fallbackPad = null;
        double x;
        double y;
        double z;
        if (fallback) {
            if (FALLBACK_Y <= target.getMinBuildHeight()
                    || FALLBACK_Y + 8 >= target.getMaxBuildHeight()) {
                return false;
            }
            nearestIsland = findNearestIsland(target, origin, ISLAND_HINT_RADIUS);
            fallbackPad = buildFallbackPad(target, origin);
            x = fallbackPad.getX() + 0.5;
            y = fallbackPad.getY() + 1.0;
            z = fallbackPad.getZ() + 0.5;
        } else {
            x = landing.getX() + 0.5;
            y = landing.getY();
            z = landing.getZ() + 0.5;
        }

        var from = new OmnitrixSavedData.ReturnPoint(player.serverLevel().dimension().location(),
                player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        Services.PLATFORM.sendPortalTravelEffect(player);
        float yaw = yawOverGround(target, BlockPos.containing(x, y, z), player.getYRot());
        // Forge reports success even when another mod cancelled the trip
        boolean transferred = player.teleportTo(target, x, y, z, Set.of(), yaw, player.getXRot())
                && player.serverLevel() == target;
        if (transferred) {
            data.setReturnPoint(player.getUUID(), from);
            if (fallbackPad != null && nearestIsland != null) {
                sendIslandTrail(target, fallbackPad, nearestIsland);
            }
            announceArrival(player, data, fallback, origin, nearestIsland);
        }
        return transferred;
    }

    private static void announceArrival(ServerPlayer player, OmnitrixSavedData data,
            boolean fallback, BlockPos origin, BlockPos nearestIsland) {
        if (data.getOrCreate(player).markNullVoidArrivalHintShown()) {
            data.setDirty();
            player.sendSystemMessage(
                    Component.translatable("message.bentenmod.null_void_first_arrival"));
        }
        player.displayClientMessage(Component.translatable("message.bentenmod.null_void_way_home"),
                true);
        if (data.getOrCreate(player).markNullVoidGliderGiven()) {
            data.setDirty();
            giveStarterGlider(player);
        }
        if (!fallback) {
            return;
        }
        if (nearestIsland == null) {
            player.sendSystemMessage(
                    Component.translatable("message.bentenmod.null_void_no_island_nearby"));
            return;
        }
        int dx = nearestIsland.getX() - origin.getX();
        int dz = nearestIsland.getZ() - origin.getZ();
        int distance = (int) Math.round(Math.sqrt((double) dx * dx + (double) dz * dz));
        String direction = direction(dx, dz);
        String vertical = nearestIsland.getY() >= FALLBACK_Y ? "above" : "below";
        player
            .sendSystemMessage(Component.translatable("message.bentenmod.null_void_nearest_island",
                    Component.translatable("direction.bentenmod." + direction), distance,
                    Component.translatable("direction.bentenmod." + vertical)));
    }

    /**
     * Hands over a glider, or leaves it in a chest beside the player when the inventory is full.
     */
    public static void giveStarterGlider(ServerPlayer player) {
        ItemStack glider = new ItemStack(ItemInit.NULL_VOID_GLIDER.get());
        if (player.getInventory().add(glider)) {
            player.sendSystemMessage(
                    Component.translatable("message.bentenmod.null_void_glider_given"));
            return;
        }
        ServerLevel level = player.serverLevel();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos chestPos = player.blockPosition().relative(side);
            BlockPos below = chestPos.below();
            if (level.isEmptyBlock(chestPos)
                    && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 3);
                if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
                    chest.setItem(0, glider);
                    player.sendSystemMessage(
                            Component.translatable("message.bentenmod.null_void_glider_chest"));
                    return;
                }
            }
        }
        player.drop(glider, false);
        player
            .sendSystemMessage(Component.translatable("message.bentenmod.null_void_glider_given"));
    }

    private static String direction(int dx, int dz) {
        if (Math.abs(dx) > Math.abs(dz)) {
            return dx < 0 ? "west" : "east";
        }
        return dz < 0 ? "north" : "south";
    }

    public static BlockPos buildFallbackPad(ServerLevel level, BlockPos origin) {
        BlockPos center = new BlockPos(origin.getX(), FALLBACK_Y, origin.getZ());
        for (int xOffset = -2; xOffset <= 2; xOffset++) {
            for (int zOffset = -2; zOffset <= 2; zOffset++) {
                BlockPos platform = center.offset(xOffset, 0, zOffset);
                level.setBlock(platform, BlockInit.NULL_VOID_STONE_BRICKS.get().defaultBlockState(),
                        3);
            }
        }
        level.setBlock(center, Blocks.SEA_LANTERN.defaultBlockState(), 3);
        for (int xOffset = -2; xOffset <= 2; xOffset += 4) {
            for (int zOffset = -2; zOffset <= 2; zOffset += 4) {
                level.setBlock(center.offset(xOffset, 0, zOffset),
                        Blocks.SEA_LANTERN.defaultBlockState(), 3);
            }
        }
        return center;
    }

    private static void sendIslandTrail(ServerLevel level, BlockPos pad, BlockPos island) {
        double dx = island.getX() + 0.5 - (pad.getX() + 0.5);
        double dy = island.getY() + 1.0 - (pad.getY() + 1.0);
        double dz = island.getZ() + 0.5 - (pad.getZ() + 0.5);
        for (int i = 1; i <= 20; i++) {
            double fraction = i / 21.0;
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    pad.getX() + 0.5 + dx * fraction, pad.getY() + 1.0 + dy * fraction,
                    pad.getZ() + 0.5 + dz * fraction, 1, 0.03, 0.03, 0.03, 0.005);
        }
    }

    public static boolean returnPlayer(ServerPlayer player, OmnitrixSavedData data) {
        boolean returned = teleportHome(player, data);
        if (returned) {
            OmnitrixTriggers.EVENT.trigger(player, OmnitrixTriggers.EVENT_NULL_VOID_RETURN);
        }
        return returned;
    }

    private static boolean teleportHome(ServerPlayer player, OmnitrixSavedData data) {
        OmnitrixSavedData.ReturnPoint point = data.returnPoint(player.getUUID());
        ServerLevel target = null;
        if (point != null) {
            ResourceKey<Level> dimension =
                    ResourceKey.create(Registries.DIMENSION, point.dimension());
            target = player.serverLevel().getServer().getLevel(dimension);
        }
        if (target == null) {
            target = player.serverLevel().getServer().overworld();
            BlockPos spawn = target.getSharedSpawnPos();
            Services.PLATFORM.sendPortalTravelEffect(player);
            return player.teleportTo(target, spawn.getX() + 0.5, spawn.getY() + 1.0,
                    spawn.getZ() + 0.5, Set.of(), target.getSharedSpawnAngle(), 0.0F)
                    && player.serverLevel() == target;
        }
        Vec3 spot = safeReturnSpot(target, player, point.x(), point.y(), point.z());
        Services.PLATFORM.sendPortalTravelEffect(player);
        return player.teleportTo(target, spot.x, spot.y, spot.z, Set.of(), point.yaw(),
                point.pitch()) && player.serverLevel() == target;
    }

    /**
     * The given spot if the player can stand there, else the first spot above it, else the top of
     * the column (the bottom of the world when the column is empty).
     */
    public static Vec3 safeReturnSpot(ServerLevel level, ServerPlayer player, double x, double y,
            double z) {
        if (isSafeReturn(level, player, x, y, z)) {
            return new Vec3(x, y, z);
        }
        BlockPos upward = findUpwardReturn(level, player, x, y, z);
        return new Vec3(x,
                upward != null ? upward.getY()
                        : level
                            .getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                                    BlockPos.containing(x, 0.0, z))
                            .getY(),
                z);
    }

    public static boolean banishEntity(ServerLevel source, Entity entity) {
        ServerLevel target = source.getServer().getLevel(NullVoidWorldgen.DIMENSION);
        // the Diagon fight stays where it is
        if (target == null || entity instanceof RiftMob || entity instanceof HitboxPartEntity
                || entity instanceof PlumberEntity || entity instanceof RustbucketEntity
                || entity instanceof RustbucketPartEntity) {
            return false;
        }
        BlockPos origin = BlockPos.containing(entity.getX() + source.random.nextInt(65) - 32, 0,
                entity.getZ() + source.random.nextInt(65) - 32);
        BlockPos landing = findSafeLanding(target, origin);
        if (landing == null) {
            landing = buildFallbackPad(target, origin);
            landing = landing.above();
        }
        if (source == target) {
            entity.teleportTo(landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5);
            return true;
        }
        Entity moved = entity.changeDimension(target);
        if (moved == null) {
            return false;
        }
        moved.teleportTo(landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5);
        return true;
    }

    /**
     * Finds the nearest standing spot, preferring one with solid footing all round so a new arrival
     * is not left a step from the void. Falls back to any safe spot when no island is wide enough.
     */
    public static BlockPos findSafeLanding(ServerLevel level, BlockPos origin) {
        BlockPos roomy = searchLanding(level, origin, LANDING_MARGIN);
        return roomy != null ? roomy : searchLanding(level, origin, 0);
    }

    private static BlockPos searchLanding(ServerLevel level, BlockPos origin, int margin) {
        for (int radius = 0; radius <= 16; radius++) {
            BlockPos result = checkRing(level, origin, radius, 1, margin);
            if (result != null) {
                return result;
            }
        }
        for (int radius = 20; radius <= LANDING_SEARCH_RADIUS; radius += 4) {
            BlockPos result = checkRing(level, origin, radius, 4, margin);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    private static BlockPos findNearestIsland(ServerLevel level, BlockPos origin, int radiusLimit) {
        for (int radius = 0; radius <= radiusLimit; radius += 16) {
            BlockPos result = checkRing(level, origin, radius, 16, 0);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    private static BlockPos checkRing(ServerLevel level, BlockPos origin, int radius, int step,
            int margin) {
        if (radius == 0) {
            return safeFeet(level, origin.getX(), origin.getZ(), margin);
        }
        for (int offset = -radius; offset <= radius; offset += step) {
            BlockPos candidate =
                    safeFeet(level, origin.getX() - radius, origin.getZ() + offset, margin);
            if (candidate != null) {
                return candidate;
            }
            candidate = safeFeet(level, origin.getX() + radius, origin.getZ() + offset, margin);
            if (candidate != null) {
                return candidate;
            }
            candidate = safeFeet(level, origin.getX() + offset, origin.getZ() - radius, margin);
            if (candidate != null) {
                return candidate;
            }
            candidate = safeFeet(level, origin.getX() + offset, origin.getZ() + radius, margin);
            if (candidate != null) {
                return candidate;
            }
        }
        return null;
    }

    private static BlockPos safeFeet(ServerLevel level, int x, int z, int margin) {
        // Level#getHeightmapPos treats unloaded chunks as empty, and the destination's chunks are
        // rarely loaded before the first trip, so generate the column's chunk first.
        int top = level.getChunk(x >> 4, z >> 4)
            .getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
        BlockPos feet = new BlockPos(x, top, z);
        BlockPos ground = feet.below();
        if (feet.getY() <= level.getMinBuildHeight() || feet.getY() + 1 >= level.getMaxBuildHeight()
                || !level.getWorldBorder().isWithinBounds(feet)
                || !level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                || !level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()
                || !level.getFluidState(feet).isEmpty()
                || !level.getFluidState(feet.above()).isEmpty()) {
            return null;
        }
        return margin > 0 && !hasFooting(level, feet, margin) ? null : feet;
    }

    /**
     * The direction nearest to {@code yaw} with the most ground ahead. Players walk into a portal
     * and are still walking when they come out, so they must not come out facing a drop.
     */
    public static float yawOverGround(ServerLevel level, BlockPos feet, float yaw) {
        float best = yaw;
        int most = groundAhead(level, feet, yaw);
        for (int turn = 45; turn <= 180 && most < WALK_OUT; turn += 45) {
            for (int side = 1; side >= -1; side -= 2) {
                float turned = Mth.wrapDegrees(yaw + turn * side);
                int ground = groundAhead(level, feet, turned);
                if (ground > most) {
                    most = ground;
                    best = turned;
                }
            }
        }
        return best;
    }

    /** How many blocks can be walked in this direction before a drop of two or more. */
    private static int groundAhead(ServerLevel level, BlockPos feet, float yaw) {
        Vec3 step = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 at = Vec3.atBottomCenterOf(feet);
        for (int walked = 0; walked < WALK_OUT; walked++) {
            at = at.add(step);
            BlockPos ground = BlockPos.containing(at).below();
            if (isSturdy(level, ground.above())) {
                at = at.add(0.0, 1.0, 0.0);
            } else if (!isSturdy(level, ground)) {
                if (!isSturdy(level, ground.below())) {
                    return walked;
                }
                at = at.add(0.0, -1.0, 0.0);
            }
        }
        return WALK_OUT;
    }

    private static boolean isSturdy(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
    }

    /**
     * Whether every column within {@code margin} blocks of {@code feet} has a solid block at most
     * one step below the player's feet, so there is ground to walk on in every direction.
     */
    public static boolean hasFooting(ServerLevel level, BlockPos feet, int margin) {
        for (int dx = -margin; dx <= margin; dx++) {
            for (int dz = -margin; dz <= margin; dz++) {
                BlockPos ground = feet.offset(dx, -1, dz);
                BlockPos lower = ground.below();
                if (!level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                        && !level.getBlockState(lower).isFaceSturdy(level, lower, Direction.UP)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isSafeReturn(ServerLevel level, ServerPlayer player, double x, double y,
            double z) {
        BlockPos feet = BlockPos.containing(x, y, z);
        BlockPos ground = feet.below();
        return level.isInWorldBounds(feet)
                && level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP) && level
                    .noCollision(player, player.getType().getDimensions().makeBoundingBox(x, y, z));
    }

    private static BlockPos findUpwardReturn(ServerLevel level, ServerPlayer player, double x,
            double y, double z) {
        for (int feetY = (int) Math.floor(y); feetY < level.getMaxBuildHeight(); feetY++) {
            if (isSafeReturn(level, player, x, feetY, z)) {
                return BlockPos.containing(x, feetY, z);
            }
        }
        return null;
    }
}
