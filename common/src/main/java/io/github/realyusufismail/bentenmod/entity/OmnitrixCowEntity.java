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
package io.github.realyusufismail.bentenmod.entity;

import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.entity.animation.LocomotionController;
import io.github.realyusufismail.bentenmod.entity.animation.LocomotionController.Gait;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A passive, cow-like animal with a green and black hide. It extends the vanilla cow, so it can be
 * milked with a bucket and bred with wheat, and it drops Omnitrix apples (see the entity loot
 * table).
 */
public class OmnitrixCowEntity extends Cow implements GeoEntity {
    /** Ground speed the walk clip is made for, in blocks per tick. */
    private static final double WALK_CLIP_SPEED = 0.088;
    /** Blocks per tick when it panics, at twice its walking pace attribute. */
    private static final double GALLOP_CLIP_SPEED = 0.345;
    private static final RawAnimation GALLOP =
            RawAnimation.begin().thenLoop("animation.omnitrix_cow.gallop");
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.omnitrix_cow.idle");
    private static final RawAnimation WALK =
            RawAnimation.begin().thenLoop("animation.omnitrix_cow.walk");
    private static final RawAnimation GRAZE =
            RawAnimation.begin().thenPlay("animation.omnitrix_cow.graze");
    /** Length of the graze animation in ticks (3 seconds). */
    private static final int GRAZE_TICKS = 60;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public OmnitrixCowEntity(EntityType<? extends Cow> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder registerAttributes() {
        return Cow.createAttributes();
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(6, new GrazeGoal(this));
    }

    @Override
    public OmnitrixCowEntity getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return EntityTypesInit.OMNITRIX_COW.get().create(level);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new LocomotionController<>(this, "controller", 5, IDLE,
                Gait.onFoot(WALK, WALK_CLIP_SPEED), Gait.onFoot(GALLOP, GALLOP_CLIP_SPEED))
                    .triggerableAnim("graze", GRAZE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /** Stands still on dirt or grass for a few seconds with its head down, like a grazing sheep. */
    private static final class GrazeGoal extends Goal {
        private final OmnitrixCowEntity cow;
        private int ticks;

        private GrazeGoal(OmnitrixCowEntity cow) {
            this.cow = cow;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (cow.getRandom().nextInt(cow.isBaby() ? 50 : 1000) != 0) {
                return false;
            }
            BlockPos below = cow.blockPosition().below();
            return cow.onGround() && cow.level().getBlockState(below).is(BlockTags.DIRT);
        }

        @Override
        public void start() {
            ticks = GRAZE_TICKS;
            cow.getNavigation().stop();
            cow.triggerAnim("controller", "graze");
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0;
        }

        @Override
        public void tick() {
            ticks--;
        }
    }
}
