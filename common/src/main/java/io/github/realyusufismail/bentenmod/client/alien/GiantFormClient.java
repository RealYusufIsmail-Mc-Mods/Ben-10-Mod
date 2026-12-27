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
package io.github.realyusufismail.bentenmod.client.alien;

import io.github.realyusufismail.bentenmod.omnitrix.ClientOmnitrixState;
import io.github.realyusufismail.bentenmod.omnitrix.GiantForm;
import io.github.realyusufismail.bentenmod.omnitrix.OmnitrixSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * Movement is decided on the client, so a giant's step height is set here too. The size is also
 * refreshed here because the client makes a new player entity on respawn and dimension change
 * without any change of form to react to.
 */
public final class GiantFormClient {
    private GiantFormClient() {}

    public static void tick(Minecraft client) {
        if (client.level == null) {
            return;
        }
        for (Player player : client.level.players()) {
            boolean giant = GiantForm.isGiant(player);
            GiantForm.applyStepHeight(player, giant);
            OmnitrixSnapshot snapshot = ClientOmnitrixState.get(player.getUUID());
            // a respawn or dimension change makes a new player, which starts at human size
            if (snapshot != null && snapshot.currentAlien() != null && snapshot.width() > 0
                    && snapshot.height() > 0
                    && (Math.abs(player.getBbHeight() - snapshot.height()) > 0.01F
                            || Math.abs(player.getBbWidth() - snapshot.width()) > 0.01F)) {
                player.refreshDimensions();
            }
        }
    }
}
