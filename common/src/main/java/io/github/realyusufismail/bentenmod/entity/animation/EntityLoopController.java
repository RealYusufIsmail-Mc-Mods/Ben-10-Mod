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
package io.github.realyusufismail.bentenmod.entity.animation;

import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

/**
 * Plays the clip that fits the entity's state, on its own time, for something that never walks. It
 * stops while the supplier has no clip.
 */
public class EntityLoopController<T extends Entity & GeoEntity> extends EntityClockController<T> {
    public EntityLoopController(T entity, String name, int transitionTicks,
            Supplier<RawAnimation> clip) {
        super(entity, name, transitionTicks, state -> {
            RawAnimation next = clip.get();
            return next == null ? PlayState.STOP : state.setAndContinue(next);
        });
    }
}
