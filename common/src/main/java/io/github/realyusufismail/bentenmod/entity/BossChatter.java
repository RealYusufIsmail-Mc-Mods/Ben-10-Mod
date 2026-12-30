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

import io.github.realyusufismail.bentenmod.rift.RiftFight;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/** Sends one coloured boss line nearby while enforcing a per-boss chat cooldown. */
public final class BossChatter {
    private static final long COOLDOWN_TICKS = 6 * 20L;
    private static final double HEARING_RANGE = 64.0;
    private static final Map<LivingEntity, Long> NEXT_LINE_AT = new WeakHashMap<>();

    private BossChatter() {}

    public static boolean sayVariant(LivingEntity boss, ChatFormatting nameColor, String dialogueId,
            int variants, Object... arguments) {
        if (variants < 1) {
            return false;
        }
        int variant = boss.getRandom().nextInt(variants) + 1;
        String key = "dialogue.bentenmod." + dialogueId + "." + variant;
        return say(boss, nameColor, key, arguments);
    }

    public static boolean say(LivingEntity boss, ChatFormatting nameColor, String dialogueKey,
            Object... arguments) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return false;
        }
        long now = level.getGameTime();
        synchronized (NEXT_LINE_AT) {
            if (NEXT_LINE_AT.getOrDefault(boss, 0L) > now) {
                return false;
            }
            NEXT_LINE_AT.put(boss, now + COOLDOWN_TICKS);
        }
        Component message = message(boss, nameColor, dialogueKey, arguments);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(boss) <= HEARING_RANGE * HEARING_RANGE) {
                player.sendSystemMessage(message);
            }
        }
        return true;
    }

    /**
     * A dying line, never held back by the cooldown. Everyone in the rift hears it; elsewhere,
     * whoever is near.
     */
    public static void sayLast(LivingEntity boss, ChatFormatting nameColor, String dialogueId,
            int variants) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }
        int variant = boss.getRandom().nextInt(variants) + 1;
        Component message =
                message(boss, nameColor, "dialogue.bentenmod." + dialogueId + "." + variant);
        for (ServerPlayer player : level.players()) {
            if (RiftFight.isRift(level)
                    || player.distanceToSqr(boss) <= HEARING_RANGE * HEARING_RANGE) {
                player.sendSystemMessage(message);
            }
        }
    }

    private static Component message(LivingEntity boss, ChatFormatting nameColor,
            String dialogueKey, Object... arguments) {
        Component name = boss.getDisplayName().copy().withStyle(nameColor);
        Component line =
                Component.translatable(dialogueKey, arguments).withStyle(ChatFormatting.WHITE);
        return Component.empty().append(name).append(Component.literal(": ")).append(line);
    }
}
