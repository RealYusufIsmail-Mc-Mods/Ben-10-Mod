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
package io.github.realyusufismail.bentenmod.util;

import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.omnitrix.GiantForm;
import net.minecraft.world.entity.player.Player;

/** How much further back than vanilla's the third-person camera sits, for both loaders. */
public final class CameraDistance {
    private CameraDistance() {}

    public static double extraBehind(Player player) {
        if (player.getVehicle() instanceof RustbucketEntity) {
            return RustbucketEntity.CAMERA_EXTRA;
        }
        return GiantForm.isGiant(player) ? GiantForm.CAMERA_EXTRA : 0.0;
    }
}
