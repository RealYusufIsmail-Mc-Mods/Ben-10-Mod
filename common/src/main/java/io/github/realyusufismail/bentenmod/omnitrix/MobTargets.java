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

import io.github.realyusufismail.bentenmod.platform.Services;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;

/**
 * Stops a mob choosing its own targets. Setting the target to null is not enough: a running target
 * goal remembers who it was after and puts them back.
 */
final class MobTargets {
    private MobTargets() {}

    /** Call every tick the hold lasts. Clears the target if a goal of its own had set one. */
    static void hold(Mob mob) {
        GoalSelector goals = Services.PLATFORM.targetSelector(mob);
        // no target goal can start again while this is off
        goals.disableControlFlag(Goal.Flag.TARGET);
        stop(goals);
    }

    static void release(Mob mob) {
        GoalSelector goals = Services.PLATFORM.targetSelector(mob);
        stop(goals);
        goals.enableControlFlag(Goal.Flag.TARGET);
    }

    private static void stop(GoalSelector goals) {
        goals.getRunningGoals().toList().forEach(WrappedGoal::stop);
    }
}
