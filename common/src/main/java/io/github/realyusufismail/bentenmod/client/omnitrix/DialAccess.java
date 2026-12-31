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
package io.github.realyusufismail.bentenmod.client.omnitrix;

import io.github.realyusufismail.bentenmod.omnitrix.ClientOmnitrixState;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixClientHooks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;

/** Opens the dial from its key, or from an empty-handed right-click on open air. */
public final class DialAccess {
    private static boolean useFired;
    private static boolean freeClick;
    private static boolean useWasDown;

    private DialAccess() {}

    /**
     * Whether a power key is held or was tapped since the last tick. Ask every tick, also as a
     * human, so an old tap can't go off later.
     */
    public static boolean pressed(KeyMapping key) {
        boolean tapped = false;
        while (key.consumeClick()) {
            tapped = true;
        }
        return tapped || key.isDown();
    }

    /**
     * The game is about to handle a press of the use key. The loaders report it from there because
     * a quick click in a slow frame is already released by the end of the tick, and because an item
     * the click uses up would leave the hand looking empty.
     */
    public static void useKeyFired() {
        if (!useFired) {
            useFired = true;
            freeClick = isFreeClick(Minecraft.getInstance());
        }
    }

    /** Call at the end of every client tick. */
    public static void tick(Minecraft client, KeyMapping openKey) {
        boolean keyPressed = false;
        // presses queue up in a slow frame, and each one would restart the opening animation
        while (openKey.consumeClick()) {
            keyPressed = true;
        }
        boolean clicked = useFired && freeClick && !useWasDown;
        useFired = false;
        useWasDown = client.options.keyUse.isDown();
        if (client.player != null && client.screen == null && (keyPressed || clicked)) {
            OmnitrixClientHooks.openDial();
        }
    }

    public static void reset() {
        useFired = false;
        useWasDown = false;
    }

    /** Both hands are empty and nothing is in reach, so the click has nothing else to do. */
    private static boolean isFreeClick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || player.isShiftKeyDown() || player.isSpectator()
                || !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) {
            return false;
        }
        var state = ClientOmnitrixState.get(player.getUUID());
        if (state == null || !state.equipped() || state.currentAlien() != null) {
            return false;
        }
        // Never on a block: the client can't tell that a bed or a bookshelf used the click.
        HitResult hit = client.hitResult;
        return hit != null && hit.getType() == HitResult.Type.MISS;
    }
}
