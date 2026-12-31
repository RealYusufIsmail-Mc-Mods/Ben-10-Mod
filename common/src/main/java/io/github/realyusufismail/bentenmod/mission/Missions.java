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
package io.github.realyusufismail.bentenmod.mission;

import io.github.realyusufismail.bentenmod.data.CodecJsonReloadListener;
import net.minecraft.resources.ResourceLocation;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Every mission the server's data packs define. */
public final class Missions {
    public static final CodecJsonReloadListener<Mission> DATA =
            new CodecJsonReloadListener<>("missions", Mission.CODEC);

    private Missions() {}

    public static Optional<Mission> get(ResourceLocation id) {
        return DATA.get(id);
    }

    /** In the order they are listed to players. */
    public static List<Map.Entry<ResourceLocation, Mission>> ordered() {
        return DATA.all()
            .entrySet()
            .stream()
            .sorted(Comparator.<Map.Entry<ResourceLocation, Mission>>comparingInt(
                    entry -> entry.getValue().order())
                .thenComparing(Map.Entry::getKey))
            .toList();
    }
}
