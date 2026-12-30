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

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Set;

/**
 * One thing a mission asks for. Which fields are set depends on the type; see
 * docs/data-missions.md.
 */
public record Objective(Type type, int count, @Nullable Target entity, @Nullable Target item,
        @Nullable ResourceLocation alien, @Nullable ResourceLocation dimension, int radius,
        @Nullable String label) {

    private static final int DEFAULT_RADIUS = 16;
    private static final int MAX_RADIUS = 64;

    public enum Type {
        KILL("entity"),
        BANISH("entity"),
        COLLECT("item"),
        CLEAR_PRISON_BLOCK,
        VISIT("dimension", "near", "radius"),
        TRANSFORM_KILL("alien", "entity");

        private final Set<String> fields;

        Type(String... fields) {
            this.fields = Set.of(fields);
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** An id, or with a leading {@code #} a tag. */
    public record Target(ResourceLocation id, boolean tag) {
        /** As written in the file. */
        @Override
        public String toString() {
            return tag ? "#" + id : id.toString();
        }

        public boolean matches(EntityType<?> type) {
            return tag ? type.is(TagKey.create(Registries.ENTITY_TYPE, id))
                    : BuiltInRegistries.ENTITY_TYPE.getKey(type).equals(id);
        }

        public boolean matches(ItemStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            return tag ? stack.is(TagKey.create(Registries.ITEM, id))
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id);
        }

        private Component entityName() {
            return tag ? Component.translatable(id.toLanguageKey("entity_tag"))
                    : BuiltInRegistries.ENTITY_TYPE.get(id).getDescription();
        }

        private Component itemName() {
            return tag ? Component.translatable(id.toLanguageKey("item_tag"))
                    : BuiltInRegistries.ITEM.get(id).getDescription();
        }
    }

    static Objective parse(JsonObject json) {
        String name = GsonHelper.getAsString(json, "type");
        Type type = null;
        for (Type candidate : Type.values()) {
            if (candidate.key().equals(name)) {
                type = candidate;
            }
        }
        if (type == null) {
            throw new JsonParseException("unknown objective type '" + name + "'");
        }
        for (String key : json.keySet()) {
            if (!key.equals("type") && !key.equals("count") && !key.equals("label")
                    && !type.fields.contains(key)) {
                throw new JsonParseException("'" + name + "' has no field '" + key + "'");
            }
        }

        Target entity = null;
        Target item = null;
        ResourceLocation alien = null;
        ResourceLocation dimension = null;
        switch (type) {
            case KILL, BANISH -> entity = entity(GsonHelper.getAsString(json, "entity"));
            case COLLECT -> item = itemTarget(GsonHelper.getAsString(json, "item"));
            case TRANSFORM_KILL -> {
                if (json.has("entity")) {
                    entity = entity(GsonHelper.getAsString(json, "entity"));
                }
                if (json.has("alien")) {
                    alien = new ResourceLocation(GsonHelper.getAsString(json, "alien"));
                }
            }
            case VISIT -> {
                if (json.has("dimension") == json.has("near")) {
                    throw new JsonParseException("'visit' needs either 'dimension' or 'near'");
                }
                if (json.has("dimension")) {
                    dimension = new ResourceLocation(GsonHelper.getAsString(json, "dimension"));
                } else {
                    entity = entity(GsonHelper.getAsString(json, "near"));
                }
            }
            case CLEAR_PRISON_BLOCK -> {
            }
        }
        int radius = Mission.number(json, "radius", DEFAULT_RADIUS, 1);
        return new Objective(type, Mission.number(json, "count", 1, 1), entity, item, alien,
                dimension, Math.min(radius, MAX_RADIUS),
                json.has("label") ? GsonHelper.getAsString(json, "label") : null);
    }

    private static Target entity(String value) {
        Target target = target(value);
        if (!target.tag() && !BuiltInRegistries.ENTITY_TYPE.containsKey(target.id())) {
            throw new JsonParseException("unknown entity type " + value);
        }
        return target;
    }

    private static Target itemTarget(String value) {
        Target target = target(value);
        if (!target.tag()) {
            Mission.item(value);
        }
        return target;
    }

    private static Target target(String value) {
        boolean tag = value.startsWith("#");
        return new Target(new ResourceLocation(tag ? value.substring(1) : value), tag);
    }

    /** Kept in the save, so a count never carries over to a different objective. */
    String key() {
        String target = switch (type) {
            case KILL, BANISH -> entity.toString();
            case COLLECT -> item.toString();
            case CLEAR_PRISON_BLOCK -> "";
            case VISIT -> dimension != null ? "in " + dimension : "near " + entity;
            case TRANSFORM_KILL -> alien + " " + entity;
        };
        return type.key() + " " + target;
    }

    /** What the player reads beside the count: the file's label, or one made from the type. */
    public Component describe() {
        if (label != null) {
            return Component.translatable(label);
        }
        String key = "mission.bentenmod.objective." + type.key();
        return switch (type) {
            case KILL, BANISH -> Component.translatable(key, entity.entityName());
            case COLLECT -> Component.translatable(key, item.itemName());
            case CLEAR_PRISON_BLOCK -> Component.translatable(key);
            case VISIT -> Component.translatable(key,
                    dimension != null ? Component.translatable(dimension.toLanguageKey("dimension"))
                            : entity.entityName());
            case TRANSFORM_KILL -> Component.translatable(alien == null ? key + ".any" : key,
                    entity == null ? Component.translatable(key + ".enemies") : entity.entityName(),
                    alien == null ? Component.empty()
                            : Component.translatable(alien.toLanguageKey("alien")));
        };
    }
}
