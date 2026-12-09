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

import io.github.realyusufismail.bentenmod.ability.Ability;
import io.github.realyusufismail.bentenmod.alien.AlienDefinition;
import io.github.realyusufismail.bentenmod.alien.power.AlienPower;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * What the HUD panel shows about the current alien, carried in {@link OmnitrixSnapshot} because
 * {@code Aliens.DATA} is server data that a remote client never has. Powers are sent as ids (the
 * client turns them into {@code power.<namespace>.<path>} lang keys), passive abilities as lang
 * keys with arguments, and move hints as lang keys.
 *
 * @param power primary power type id, or null
 * @param secondaryPower secondary power type id, or null
 * @param abilities passive ability lines
 * @param hints move hint lang keys
 */
public record AlienHud(ResourceLocation power, ResourceLocation secondaryPower,
        List<Line> abilities, List<String> hints) {

    public static final AlienHud EMPTY = new AlienHud(null, null, List.of(), List.of());

    private static final int MAX_LINES = 8;
    private static final int MAX_ARGS = 4;
    private static final int MAX_STRING = 128;
    /** An argument starting with this prefix is a lang key to translate, not literal text. */
    public static final String TRANSLATE_PREFIX = "t:";

    /** One ability line: a lang key and its arguments. */
    public record Line(String key, List<String> args) {
        public Line {
            args = List.copyOf(args);
        }
    }

    public AlienHud {
        abilities = List.copyOf(abilities);
        hints = List.copyOf(hints);
    }

    public static AlienHud of(AlienDefinition definition) {
        if (definition == null) {
            return EMPTY;
        }
        List<Line> lines = new ArrayList<>();
        for (Ability ability : definition.abilities()) {
            ability.hudLine().ifPresent(lines::add);
        }
        return new AlienHud(definition.power().map(AlienPower::type).orElse(null),
                definition.secondaryPower().map(AlienPower::type).orElse(null), lines,
                definition.hints());
    }

    public void write(FriendlyByteBuf buffer) {
        writeOptionalId(buffer, power);
        writeOptionalId(buffer, secondaryPower);
        int lineCount = Math.min(abilities.size(), MAX_LINES);
        buffer.writeVarInt(lineCount);
        for (int i = 0; i < lineCount; i++) {
            Line line = abilities.get(i);
            buffer.writeUtf(line.key(), MAX_STRING);
            int argCount = Math.min(line.args().size(), MAX_ARGS);
            buffer.writeVarInt(argCount);
            for (int a = 0; a < argCount; a++) {
                buffer.writeUtf(line.args().get(a), MAX_STRING);
            }
        }
        int hintCount = Math.min(hints.size(), MAX_LINES);
        buffer.writeVarInt(hintCount);
        for (int i = 0; i < hintCount; i++) {
            buffer.writeUtf(hints.get(i), MAX_STRING);
        }
    }

    public static AlienHud read(FriendlyByteBuf buffer) {
        ResourceLocation power = readOptionalId(buffer);
        ResourceLocation secondary = readOptionalId(buffer);
        int lineCount = Math.min(buffer.readVarInt(), MAX_LINES);
        List<Line> lines = new ArrayList<>(lineCount);
        for (int i = 0; i < lineCount; i++) {
            String key = buffer.readUtf(MAX_STRING);
            int argCount = Math.min(buffer.readVarInt(), MAX_ARGS);
            List<String> args = new ArrayList<>(argCount);
            for (int a = 0; a < argCount; a++) {
                args.add(buffer.readUtf(MAX_STRING));
            }
            lines.add(new Line(key, args));
        }
        int hintCount = Math.min(buffer.readVarInt(), MAX_LINES);
        List<String> hints = new ArrayList<>(hintCount);
        for (int i = 0; i < hintCount; i++) {
            hints.add(buffer.readUtf(MAX_STRING));
        }
        return new AlienHud(power, secondary, lines, hints);
    }

    private static void writeOptionalId(FriendlyByteBuf buffer, ResourceLocation id) {
        buffer.writeBoolean(id != null);
        if (id != null) {
            buffer.writeResourceLocation(id);
        }
    }

    private static ResourceLocation readOptionalId(FriendlyByteBuf buffer) {
        return buffer.readBoolean() ? buffer.readResourceLocation() : null;
    }
}
