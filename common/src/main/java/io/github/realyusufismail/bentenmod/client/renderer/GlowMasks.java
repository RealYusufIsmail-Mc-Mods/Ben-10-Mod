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
package io.github.realyusufismail.bentenmod.client.renderer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;

import java.util.Optional;

/**
 * Where a texture's glow mask is. Apart from {@link GlowLayer} so that a GameTest, on a server, can
 * ask it.
 */
public final class GlowMasks {
    private GlowMasks() {}

    /** The texture's {@code _glowmask.png}, or nothing when no pack has one. */
    public static Optional<ResourceLocation> find(ResourceProvider resources,
            ResourceLocation texture) {
        ResourceLocation mask = new ResourceLocation(texture.getNamespace(),
                texture.getPath().replace(".png", "_glowmask.png"));
        return resources.getResource(mask).map(resource -> mask);
    }
}
