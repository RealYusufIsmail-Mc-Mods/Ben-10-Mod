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

import io.github.realyusufismail.bentenmod.alien.power.PowerTypes;
import io.github.realyusufismail.bentenmod.core.init.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DirtPathBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.GlowLichenBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.List;

/** Diamondhead's second power: a short-lived wall of crystal in front of him. */
public final class CrystalWall {
    /** Ticks from the key to his fist reaching the ground. */
    static final int DELAY = 7;
    private static final int DISTANCE = 3;
    private static final int HALF_WIDTH = 2;
    private static final int HEIGHT = 3;
    /** Where a column may start, from his feet, nearest first. */
    private static final int[] FLOORS = {0, 1, -1, 2, -2};

    private CrystalWall() {}

    /** False when there is no room for a single block. */
    static boolean raise(ServerPlayer player) {
        BlockPos middle = player.blockPosition().relative(player.getDirection(), DISTANCE);
        Direction along = player.getDirection().getClockWise();
        if (plan(player, middle, along).isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("message.bentenmod.crystal_wall_no_room"), true);
            return false;
        }
        // where it goes is settled at the key; what may stand there is asked again as it rises
        LastingPowers.after(player, PowerTypes.CRYSTAL_WALL, DELAY, who -> {
            ServerLevel level = who.serverLevel();
            BlockState wall = BlockInit.CRYSTAL_WALL.get().defaultBlockState();
            for (BlockPos pos : plan(who, middle, along)) {
                level.setBlockAndUpdate(pos, wall);
            }
            StrikeMoves.sound(who, SoundEvents.AMETHYST_BLOCK_PLACE, 2.0F, 0.6F);
        });
        StrikeMoves.sound(player, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.0F, 0.5F);
        return true;
    }

    /**
     * Every place the wall can fill now, each column from the floor up until something stops it.
     */
    private static List<BlockPos> plan(ServerPlayer player, BlockPos middle, Direction along) {
        List<BlockPos> places = new ArrayList<>();
        for (int side = -HALF_WIDTH; side <= HALF_WIDTH; side++) {
            BlockPos column = middle.relative(along, side);
            for (int dy : FLOORS) {
                BlockPos foot = column.above(dy);
                if (hasFloor(player.serverLevel(), foot) && canFill(player, foot)) {
                    for (int y = 0; y < HEIGHT && canFill(player, foot.above(y)); y++) {
                        places.add(foot.above(y));
                    }
                    break;
                }
            }
        }
        return places;
    }

    private static boolean hasFloor(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState floor = level.getBlockState(below);
        // a block on top of either turns it to dirt for good
        return !floor.getCollisionShape(level, below).isEmpty()
                && !(floor.getBlock() instanceof FarmBlock)
                && !(floor.getBlock() instanceof DirtPathBlock);
    }

    private static boolean canFill(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        if (level.isOutsideBuildHeight(pos) || !player.mayBuild() || !level.mayInteract(player, pos)
                || besideCactus(level, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        boolean open = state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty()
                && !state.hasBlockEntity() && (isPlant(state) || isThinSnow(state));
        return open && level.isUnobstructed(BlockInit.CRYSTAL_WALL.get().defaultBlockState(), pos,
                CollisionContext.empty());
    }

    /** A cactus breaks when anything solid stands beside it. */
    private static boolean besideCactus(ServerLevel level, BlockPos pos) {
        return Direction.Plane.HORIZONTAL.stream()
            .anyMatch(side -> level.getBlockState(pos.relative(side)).is(Blocks.CACTUS));
    }

    private static boolean isThinSnow(BlockState state) {
        return state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) == 1;
    }

    private static boolean isPlant(BlockState state) {
        return state.getBlock() instanceof BushBlock || state.getBlock() instanceof VineBlock
                || state.getBlock() instanceof GlowLichenBlock;
    }
}
