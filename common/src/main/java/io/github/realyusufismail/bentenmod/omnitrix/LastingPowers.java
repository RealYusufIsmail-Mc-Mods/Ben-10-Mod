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

import io.github.realyusufismail.bentenmod.alien.power.PowerType;
import io.github.realyusufismail.bentenmod.platform.Services;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Second powers that take longer than the tick they are used in. A player runs one at most. It is
 * stepped by {@link OmnitrixPowerService#tick} and ends exactly once, whether it finishes or is cut
 * short by {@link OmnitrixPowerService#cancelOngoing} or {@link OmnitrixPowerService#forget}.
 */
final class LastingPowers {
    interface LastingPower {
        /** Tick {@code age} of the power, 0 as the key is pressed. False ends it early. */
        boolean step(ServerPlayer player, int age);

        /**
         * @param release false when there is nothing left to act on: death, logout or another level
         */
        default void end(ServerPlayer player, boolean release) {}

        /** Whether clients are told it is running, and until when. */
        default boolean announced() {
            return false;
        }
    }

    private static final class Running {
        private final PowerType type;
        private final LastingPower power;
        private final int ticks;
        private final ServerPlayer player;
        private final ServerLevel level;
        private final long until;
        private int age;

        private Running(PowerType type, LastingPower power, int ticks, ServerPlayer player) {
            this.type = type;
            this.power = power;
            this.ticks = ticks;
            this.player = player;
            this.level = player.serverLevel();
            this.until = level.getServer().overworld().getGameTime() + ticks;
        }
    }

    private static final Map<UUID, Running> RUNNING = new HashMap<>();

    private LastingPowers() {}

    /** Takes the first step at once; the power has ended after {@code ticks} ticks. */
    static void start(ServerPlayer player, PowerType type, int ticks, LastingPower power) {
        stop(player, true);
        Running running = new Running(type, power, ticks, player);
        RUNNING.put(player.getUUID(), running);
        if (!power.step(player, 0)) {
            stop(player, true);
        } else if (power.announced() && RUNNING.get(player.getUUID()) == running) {
            Services.PLATFORM.syncOmnitrixState(player);
        }
    }

    /** A single blow that lands {@code delay} ticks after the key, so the clip can wind up. */
    static void after(ServerPlayer player, PowerType type, int delay, Consumer<ServerPlayer> blow) {
        start(player, type, delay + 1, (who, age) -> {
            if (age == delay) {
                blow.accept(who);
            }
            return true;
        });
    }

    /**
     * Goes through what a power's step reaches, for as long as that power is still the running one:
     * a hit can hurt back at once and end it. Every loop over several targets in a step uses this.
     */
    static <T> void whileRunning(ServerPlayer player, Iterable<T> targets,
            Consumer<? super T> act) {
        Running running = RUNNING.get(player.getUUID());
        for (T target : targets) {
            if (running == null || RUNNING.get(player.getUUID()) != running || !player.isAlive()) {
                return;
            }
            act.accept(target);
        }
    }

    static void tick(ServerPlayer player) {
        Running running = RUNNING.get(player.getUUID());
        if (running == null) {
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.serverLevel() != running.level
                || !OmnitrixPowerService.hasPower(player, running.type)
                || ++running.age >= running.ticks || !running.power.step(player, running.age)) {
            stop(player, true);
        }
    }

    static void stop(ServerPlayer player, boolean release) {
        Running running = RUNNING.remove(player.getUUID());
        if (running == null) {
            return;
        }
        boolean here = release && player == running.player && player.isAlive()
                && player.serverLevel() == running.level;
        running.power.end(player, here);
        // a power that ran its time out is over on the client too
        if (here && running.power.announced() && running.age < running.ticks) {
            Services.PLATFORM.syncOmnitrixState(player);
        }
    }

    static boolean isRunning(ServerPlayer player) {
        return RUNNING.containsKey(player.getUUID());
    }

    static boolean isRunning(ServerPlayer player, PowerType type) {
        Running running = RUNNING.get(player.getUUID());
        return running != null && running.type == type;
    }

    @Nullable
    static LastingPower running(ServerPlayer player) {
        Running running = RUNNING.get(player.getUUID());
        return running == null ? null : running.power;
    }

    /** How many ticks the running power has been stepped. */
    static int age(ServerPlayer player) {
        Running running = RUNNING.get(player.getUUID());
        return running == null ? 0 : running.age;
    }

    /** The overworld time an announced power ends at, or 0. */
    static long until(ServerPlayer player) {
        Running running = RUNNING.get(player.getUUID());
        return running != null && running.power.announced() ? running.until : 0;
    }
}
