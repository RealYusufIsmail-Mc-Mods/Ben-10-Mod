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
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketBoxes;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A packed Rustbucket. Used on the ground it parks one there, facing away from the player. */
public class RustbucketItem extends Item {
    private static final double SLIDE = 0.25;

    public RustbucketItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        float yRot = player.getYRot();
        Vec3 position = clearOf(player, spot(context), yRot);
        RustbucketEntity vehicle = EntityTypesInit.RUSTBUCKET.get().create(level);
        if (vehicle == null || !fits(level, position, yRot)) {
            player.displayClientMessage(
                    Component.translatable("message.bentenmod.rustbucket_no_room"), true);
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        vehicle.moveTo(position.x, position.y, position.z, yRot, 0.0F);
        vehicle.setOwner(player.getUUID());
        CompoundTag state = stack.getTagElement(RustbucketEntity.ITEM_STATE);
        vehicle.readState(state != null ? state : new CompoundTag());
        if (stack.hasCustomHoverName()) {
            vehicle.setCustomName(stack.getHoverName());
        }
        vehicle.rememberGround(position);
        if (!level.addFreshEntity(vehicle)) {
            return InteractionResult.FAIL;
        }
        level.gameEvent(player, GameEvent.ENTITY_PLACE, position);
        stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    /** On top of what was clicked, or in the space beside it. */
    private static Vec3 spot(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        Vec3 hit = context.getClickLocation();
        double y;
        if (level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty()) {
            y = clicked.getY();
        } else if (context.getClickedFace() == Direction.UP) {
            y = hit.y;
        } else {
            y = clicked.relative(context.getClickedFace()).getY();
        }
        return new Vec3(hit.x, y, hit.z);
    }

    /** Slides the vehicle away along his view until none of it lands on him. */
    private static Vec3 clearOf(Player player, Vec3 position, float yRot) {
        AABB him = player.getBoundingBox().inflate(SLIDE);
        Vec3 step = RustbucketBoxes.heading(yRot).scale(SLIDE);
        Vec3 slid = position;
        while (RustbucketBoxes.all(slid, yRot).stream().anyMatch(him::intersects)) {
            slid = slid.add(step);
        }
        return slid;
    }

    /** Room for all three boxes, and ground under each. */
    private static boolean fits(Level level, Vec3 position, float yRot) {
        return RustbucketBoxes.all(position, yRot)
            .stream()
            .allMatch(box -> !level.isOutsideBuildHeight(BlockPos.containing(box.getCenter()))
                    && level.getWorldBorder().isWithinBounds(box) && level.noCollision(box)
                    && level
                        .getBlockCollisions(null,
                                new AABB(box.minX, box.minY - 0.5, box.minZ, box.maxX, box.minY,
                                        box.maxZ))
                        .iterator()
                        .hasNext());
    }
}
