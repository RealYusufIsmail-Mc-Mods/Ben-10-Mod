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

import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.entity.RiftPortalEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Opens a temporary portal into the Diagon rift, or out of it. The key is not used up. */
public class RiftKeyItem extends TooltipItem {
    public static final int COOLDOWN_TICKS = 300;
    private static final double[] DISTANCES = {2.5, 2.0, 3.0};
    private static final double[] RISES = {0.0, 1.0};

    public RiftKeyItem(Properties properties) {
        super(properties, "tooltip.bentenmod.rift_key", true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player,
            InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (!(player instanceof ServerPlayer serverPlayer)
                || serverPlayer.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (hasOpenPortal(serverPlayer)) {
            return refuse(serverPlayer, stack, "message.bentenmod.rift_portal_open");
        }
        ServerLevel serverLevel = serverPlayer.serverLevel();
        Vec3 spot = findPortalSpot(serverPlayer);
        RiftPortalEntity portal = EntityTypesInit.RIFT_PORTAL.get().create(serverLevel);
        if (spot == null || portal == null) {
            return refuse(serverPlayer, stack, "message.bentenmod.rift_key_no_room");
        }
        portal.open(serverPlayer.getUUID());
        portal.setPos(spot);
        portal.setYRot(serverPlayer.getYRot() + 180.0F);
        if (!serverLevel.addFreshEntity(portal)) {
            return InteractionResultHolder.fail(stack);
        }
        serverLevel.playSound(null, BlockPos.containing(spot), SoundEvents.PORTAL_TRAVEL,
                SoundSource.BLOCKS, 0.6F, 1.3F);
        serverPlayer.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.consume(stack);
    }

    private static InteractionResultHolder<ItemStack> refuse(ServerPlayer player, ItemStack stack,
            String message) {
        player.displayClientMessage(Component.translatable(message), true);
        return InteractionResultHolder.fail(stack);
    }

    /** The cooldown is reset by a death or a new login, so the portals themselves are asked. */
    private static boolean hasOpenPortal(ServerPlayer player) {
        for (ServerLevel level : player.server.getAllLevels()) {
            if (!level
                .getEntities(EntityTypesInit.RIFT_PORTAL.get(),
                        portal -> portal.isOpenFor(player.getUUID()))
                .isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** A clear spot a few blocks ahead that the player can see, or null when there is none. */
    private static Vec3 findPortalSpot(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        for (double rise : RISES) {
            for (double distance : DISTANCES) {
                Vec3 spot = player.position().add(ahead.x * distance, rise, ahead.z * distance);
                AABB room = new AABB(spot.x - 0.5, spot.y, spot.z - 0.5, spot.x + 0.5, spot.y + 2.0,
                        spot.z + 0.5);
                if (level.getWorldBorder().isWithinBounds(room) && level.noCollision(room)
                        && level.getBlockStates(room)
                            .noneMatch(state -> state.getFluidState().is(FluidTags.LAVA))
                        && level
                            .clip(new ClipContext(player.getEyePosition(), spot.add(0.0, 1.0, 0.0),
                                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                            .getType() == HitResult.Type.MISS) {
                    return spot;
                }
            }
        }
        return null;
    }
}
