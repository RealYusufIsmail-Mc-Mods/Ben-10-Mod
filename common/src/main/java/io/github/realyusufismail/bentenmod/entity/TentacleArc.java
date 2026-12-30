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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

/**
 * The shape of Diagon's tentacle over time, read from the file tools/alien-gen builds its clips
 * from, so that its hit boxes move as it is drawn.
 */
final class TentacleArc {
    private static final String FILE = "/data/bentenmod/diagon_tentacle/arc.json";
    private static final int SEGMENTS = 8;
    private static final float SEGMENT;
    private static final float BASE;
    private static final float CLAW;
    private static final Map<String, List<Key>> STATES;

    static {
        JsonObject arc = read();
        SEGMENT = GsonHelper.getAsFloat(arc, "segment_px") / 16.0F;
        BASE = GsonHelper.getAsFloat(arc, "base_px") / 16.0F;
        CLAW = GsonHelper.getAsFloat(arc, "claw_px") / 16.0F;
        JsonObject states = GsonHelper.getAsJsonObject(arc, "states");
        STATES = states.keySet()
            .stream()
            .collect(Collectors.toMap(name -> name, name -> keys(states, name)));
    }

    private record Key(float tick, float sink, float[] bend) {
    }

    private TentacleArc() {}

    /**
     * The nine joints from the base to the root of the claw, then the claw's point, as blocks
     * forward (x) and up (y) from the tentacle's feet.
     */
    static Vec2[] joints(String state, float tick) {
        List<Key> keys = STATES.get(state);
        Key from = keys.get(0);
        Key to = from;
        for (Key key : keys) {
            to = key;
            if (key.tick() >= tick) {
                break;
            }
            from = key;
        }
        float span = to.tick() - from.tick();
        float blend = span > 0 ? Mth.clamp((tick - from.tick()) / span, 0.0F, 1.0F) : 0.0F;

        Vec2[] joints = new Vec2[SEGMENTS + 2];
        float forward = 0.0F;
        float up = BASE - Mth.lerp(blend, from.sink(), to.sink()) / 16.0F;
        joints[0] = new Vec2(forward, up);
        float bend = 0.0F;
        for (int i = 0; i < SEGMENTS; i++) {
            bend = Mth.lerp(blend, from.bend()[i], to.bend()[i]) * Mth.DEG_TO_RAD;
            forward += SEGMENT * Mth.sin(bend);
            up += SEGMENT * Mth.cos(bend);
            joints[i + 1] = new Vec2(forward, up);
        }
        joints[SEGMENTS + 1] = new Vec2(forward + CLAW * Mth.sin(bend), up + CLAW * Mth.cos(bend));
        return joints;
    }

    private static List<Key> keys(JsonObject states, String name) {
        List<Key> keys = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(states, name)) {
            JsonObject key = element.getAsJsonObject();
            float[] bend = new float[SEGMENTS];
            for (int i = 0; i < SEGMENTS; i++) {
                bend[i] = GsonHelper.getAsJsonArray(key, "bend").get(i).getAsFloat();
            }
            keys.add(new Key(GsonHelper.getAsFloat(key, "tick"), GsonHelper.getAsFloat(key, "sink"),
                    bend));
        }
        return keys;
    }

    // from the jar rather than a data pack: clients need it to place the boxes they aim at
    private static JsonObject read() {
        try (InputStream in =
                Objects.requireNonNull(TentacleArc.class.getResourceAsStream(FILE), FILE);
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return GsonHelper.parse(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
