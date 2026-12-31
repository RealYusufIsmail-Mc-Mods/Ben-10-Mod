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
package io.github.realyusufismail.bentenmod.entity.part;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * A mob hit through several boxes instead of only its own. Only a {@link LivingEntity} may
 * implement it. It keeps a {@link MobParts}, ticks it and passes its {@code hurt} through it.
 */
public interface PartedMob {
    MobParts parts();

    int partCount();

    /**
     * Where a part is this tick. The server and each client call this for themselves, so it must
     * depend only on things both of them know: position, rotation and synced data.
     */
    PartBox partBox(int index);

    /** Damage that arrived through a part. Override to make a part weaker or tougher. */
    default boolean hurtPart(int index, DamageSource source, float amount) {
        return ((LivingEntity) this).hurt(source, amount);
    }
}
