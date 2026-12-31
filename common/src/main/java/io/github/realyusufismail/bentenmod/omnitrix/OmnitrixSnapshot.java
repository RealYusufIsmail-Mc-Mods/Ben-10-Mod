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

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.UUID;

/**
 * Immutable player state sent to clients and used by the dial screen.
 *
 * @param hud display data for the HUD panel, empty on tracking snapshots
 * @param secondPowerUntil when the running second power ends, 0 when none is running
 */
public record OmnitrixSnapshot(UUID playerId, ResourceLocation currentAlien, long expiresAt,
        boolean equipped, List<ResourceLocation> unlockedAlienIds, float width, float height,
        boolean timeoutDisabled, long rechargeUntil, long powerCooldownUntil, long transitionId,
        int transitionKind, long secondaryCooldownUntil, int powerCooldownTicks,
        int secondaryCooldownTicks, AlienHud hud, long secondPowerUntil) {

    public static final int TRANSITION_NONE = 0;
    public static final int TRANSITION_FORM = 1;
    public static final int TRANSITION_REVERT = 2;
    public static final int TRANSITION_TIMEOUT = 3;

    public OmnitrixSnapshot(UUID playerId, ResourceLocation currentAlien, long expiresAt,
            boolean equipped, List<ResourceLocation> unlockedAlienIds, float width, float height,
            boolean timeoutDisabled, long rechargeUntil, long powerCooldownUntil, long transitionId,
            int transitionKind, long secondaryCooldownUntil, int powerCooldownTicks,
            int secondaryCooldownTicks) {
        this(playerId, currentAlien, expiresAt, equipped, unlockedAlienIds, width, height,
                timeoutDisabled, rechargeUntil, powerCooldownUntil, transitionId, transitionKind,
                secondaryCooldownUntil, powerCooldownTicks, secondaryCooldownTicks, AlienHud.EMPTY,
                0);
    }

    public OmnitrixSnapshot(UUID playerId, ResourceLocation currentAlien, long expiresAt,
            List<ResourceLocation> unlockedAlienIds) {
        this(playerId, currentAlien, expiresAt, false, unlockedAlienIds, 0, 0, false, 0, 0, 0,
                TRANSITION_NONE);
    }

    public OmnitrixSnapshot(UUID playerId, ResourceLocation currentAlien, long expiresAt,
            boolean equipped, List<ResourceLocation> unlockedAlienIds) {
        this(playerId, currentAlien, expiresAt, equipped, unlockedAlienIds, 0, 0, false, 0, 0, 0,
                TRANSITION_NONE);
    }

    public OmnitrixSnapshot(UUID playerId, ResourceLocation currentAlien, long expiresAt,
            List<ResourceLocation> unlockedAlienIds, float width, float height) {
        this(playerId, currentAlien, expiresAt, false, unlockedAlienIds, width, height, false, 0, 0,
                0, TRANSITION_NONE);
    }

    public OmnitrixSnapshot(UUID playerId, ResourceLocation currentAlien, long expiresAt,
            boolean equipped, List<ResourceLocation> unlockedAlienIds, float width, float height) {
        this(playerId, currentAlien, expiresAt, equipped, unlockedAlienIds, width, height, false, 0,
                0, 0, TRANSITION_NONE);
    }

    public OmnitrixSnapshot(UUID playerId, ResourceLocation currentAlien, long expiresAt,
            boolean equipped, List<ResourceLocation> unlockedAlienIds, float width, float height,
            boolean timeoutDisabled) {
        this(playerId, currentAlien, expiresAt, equipped, unlockedAlienIds, width, height,
                timeoutDisabled, 0, 0, 0, TRANSITION_NONE);
    }

    public OmnitrixSnapshot(UUID playerId, ResourceLocation currentAlien, long expiresAt,
            boolean equipped, List<ResourceLocation> unlockedAlienIds, float width, float height,
            boolean timeoutDisabled, long rechargeUntil) {
        this(playerId, currentAlien, expiresAt, equipped, unlockedAlienIds, width, height,
                timeoutDisabled, rechargeUntil, 0, 0, TRANSITION_NONE);
    }

    public OmnitrixSnapshot(UUID playerId, ResourceLocation currentAlien, long expiresAt,
            boolean equipped, List<ResourceLocation> unlockedAlienIds, float width, float height,
            boolean timeoutDisabled, long rechargeUntil, long powerCooldownUntil, long transitionId,
            int transitionKind, long secondaryCooldownUntil) {
        this(playerId, currentAlien, expiresAt, equipped, unlockedAlienIds, width, height,
                timeoutDisabled, rechargeUntil, powerCooldownUntil, transitionId, transitionKind,
                secondaryCooldownUntil, 0, 0);
    }

    public OmnitrixSnapshot(UUID playerId, ResourceLocation currentAlien, long expiresAt,
            boolean equipped, List<ResourceLocation> unlockedAlienIds, float width, float height,
            boolean timeoutDisabled, long rechargeUntil, long powerCooldownUntil, long transitionId,
            int transitionKind) {
        this(playerId, currentAlien, expiresAt, equipped, unlockedAlienIds, width, height,
                timeoutDisabled, rechargeUntil, powerCooldownUntil, transitionId, transitionKind,
                0);
    }

    public OmnitrixSnapshot {
        unlockedAlienIds = List.copyOf(unlockedAlienIds);
        hud = hud == null ? AlienHud.EMPTY : hud;
    }
}
