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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * One mission from {@code data/<namespace>/missions/<id>.json}. The format is in
 * docs/data-missions.md. {@code title} and {@code description} are translation keys or plain text.
 *
 * <p>
 * The file is read by hand rather than by a record codec: in 1.20.1 an optional codec field that
 * fails to parse is silently left out, which would load a mission without its rewards.
 */
public record Mission(String title, String description, Item icon, int order, boolean repeatable,
        int cooldown, List<ResourceLocation> requires, List<Objective> objectives,
        List<Reward> rewards, int experience) {

    public record Reward(Item item, int count) {
    }

    private static final Set<String> FIELDS = Set.of("title", "description", "icon", "order",
            "repeatable", "cooldown", "requires", "objectives", "rewards");

    public static final Codec<Mission> CODEC =
            Codec.PASSTHROUGH.comapFlatMap(Mission::read, mission -> {
                throw new UnsupportedOperationException("Missions are only read");
            });

    private static DataResult<Mission> read(Dynamic<?> dynamic) {
        try {
            JsonElement json = dynamic.convert(JsonOps.INSTANCE).getValue();
            return DataResult.success(parse(GsonHelper.convertToJsonObject(json, "mission")));
        } catch (RuntimeException e) {
            return DataResult.error(e::getMessage);
        }
    }

    private static Mission parse(JsonObject json) {
        requireKnown(json, FIELDS);
        List<Objective> objectives = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "objectives")) {
            objectives
                .add(Objective.parse(GsonHelper.convertToJsonObject(element, "an objective")));
        }
        if (objectives.isEmpty()) {
            throw new JsonParseException("a mission needs at least one objective");
        }
        List<ResourceLocation> requires = new ArrayList<>();
        if (json.has("requires")) {
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "requires")) {
                requires.add(new ResourceLocation(GsonHelper.convertToString(element, "requires")));
            }
        }
        List<Reward> rewards = new ArrayList<>();
        int experience = 0;
        if (json.has("rewards")) {
            JsonObject reward = GsonHelper.getAsJsonObject(json, "rewards");
            requireKnown(reward, Set.of("items", "experience"));
            experience = number(reward, "experience", 0, 0);
            if (reward.has("items")) {
                for (JsonElement element : GsonHelper.getAsJsonArray(reward, "items")) {
                    JsonObject entry = GsonHelper.convertToJsonObject(element, "a reward");
                    requireKnown(entry, Set.of("item", "count"));
                    rewards.add(new Reward(item(GsonHelper.getAsString(entry, "item")),
                            number(entry, "count", 1, 1)));
                }
            }
        }
        return new Mission(GsonHelper.getAsString(json, "title"),
                GsonHelper.getAsString(json, "description", ""),
                json.has("icon") ? item(GsonHelper.getAsString(json, "icon")) : Items.PAPER,
                GsonHelper.getAsInt(json, "order", 0),
                GsonHelper.getAsBoolean(json, "repeatable", false), number(json, "cooldown", 0, 0),
                List.copyOf(requires), List.copyOf(objectives), List.copyOf(rewards), experience);
    }

    static void requireKnown(JsonObject json, Set<String> fields) {
        for (String key : json.keySet()) {
            if (!fields.contains(key)) {
                throw new JsonParseException("unknown field '" + key + "'");
            }
        }
    }

    static int number(JsonObject json, String key, int fallback, int min) {
        int value = GsonHelper.getAsInt(json, key, fallback);
        if (value < min) {
            throw new JsonParseException("'" + key + "' must be at least " + min);
        }
        return value;
    }

    static Item item(String id) {
        ResourceLocation key = new ResourceLocation(id);
        Item item = BuiltInRegistries.ITEM.getOptional(key)
            .orElseThrow(() -> new JsonParseException("unknown item " + id));
        if (item == Items.AIR) {
            throw new JsonParseException(id + " is not an item that can be held");
        }
        return item;
    }
}
