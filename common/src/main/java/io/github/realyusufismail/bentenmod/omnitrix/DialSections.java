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

import java.util.Comparator;
import java.util.List;

/**
 * Splits the dial into sections of ten aliens. The order is fixed, with the original ten first, so
 * an alien stays where the player learned it however they unlocked it.
 */
public final class DialSections {
    public static final int SIZE = 10;
    /** Also the order of the icons in {@code textures/gui/omnitrix.png}. */
    public static final List<String> ORDER = List.of("heatblast", "wildmutt", "diamondhead", "xlr8",
            "greymatter", "fourarms", "stinkfly", "ripjaws", "upgrade", "ghostfreak", "cannonbolt",
            "wildvine", "ditto", "eyeguy", "waybig", "blitzwolfer", "snareoh", "frankenstrike");

    private DialSections() {}

    /** Aliens the order doesn't name (from data packs) go last, by id. */
    public static List<ResourceLocation> sort(List<ResourceLocation> aliens) {
        return aliens.stream()
            .sorted(Comparator.comparingInt(DialSections::rank)
                .thenComparing(Comparator.naturalOrder()))
            .toList();
    }

    private static int rank(ResourceLocation alien) {
        int index = ORDER.indexOf(alien.getPath());
        return index < 0 ? ORDER.size() : index;
    }

    public static int count(int aliens) {
        return (aliens + SIZE - 1) / SIZE;
    }

    public static int of(int index) {
        return index / SIZE;
    }

    /** How many aliens the section holds: ten, or what is left over in the last one. */
    public static int size(int section, int aliens) {
        return Math.max(0, Math.min(SIZE, aliens - section * SIZE));
    }
}
