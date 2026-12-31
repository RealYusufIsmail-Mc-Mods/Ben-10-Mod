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
package io.github.realyusufismail.bentenmod.client.rustbucket;

import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;

/**
 * The inventory key in a Rustbucket the player may not look into. Vanilla asks the vehicle whenever
 * it has a screen of its own, and the server then refuses, so the key is taken before vanilla sees
 * it. Run by both loaders at the start of the client tick.
 */
public final class RustbucketInventoryKey {
    private RustbucketInventoryKey() {}

    public static void beforeKeys(Minecraft client) {
        LocalPlayer player = client.player;
        // only when vanilla would read its keys later in this tick
        if (player == null || client.screen != null || client.getOverlay() != null
                || !RustbucketEntity.keepsOwnInventory(player)) {
            return;
        }
        while (client.options.keyInventory.consumeClick()) {
            client.getTutorial().onOpenInventory();
            client.setScreen(new InventoryScreen(player));
        }
    }
}
