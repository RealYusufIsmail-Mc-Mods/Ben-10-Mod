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

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * A mob of the Diagon fight. Its fight id (0: not part of a fight) is saved with it, and the mod's
 * rift mobs never hurt one another.
 */
public interface RiftMob {
    String FIGHT_ID_TAG = "FightId";

    void setFightId(int fightId);

    int getFightId();

    default void saveFightId(CompoundTag tag) {
        tag.putInt(FIGHT_ID_TAG, getFightId());
    }

    default void loadFightId(CompoundTag tag) {
        setFightId(tag.getInt(FIGHT_ID_TAG));
    }

    /**
     * On its first server tick a mob left over from an earlier fight, or from one that has been
     * won, removes itself without drops.
     */
    static <T extends Entity & RiftMob> boolean removeIfStale(T mob) {
        if (mob.tickCount % 20 == 1 && mob.getFightId() != 0
                && mob.level() instanceof ServerLevel level
                && RiftFight.isOver(level, mob.getFightId())) {
            mob.discard();
            return true;
        }
        return false;
    }
}
