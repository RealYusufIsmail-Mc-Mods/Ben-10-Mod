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
package io.github.realyusufismail.bentenmod.advancement;

import com.google.gson.JsonObject;
import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.alien.Aliens;
import io.github.realyusufismail.bentenmod.platform.Services;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * The Omnitrix story advancement triggers. They are registered from {@link BenTenMod#commonSetup()}
 * on both loaders, which runs before any server loads advancement data.
 *
 * <ul>
 * <li>{@code bentenmod:transformed}, optional {@code alien}: the player transformed.</li>
 * <li>{@code bentenmod:dna_scanned}, optional {@code alien}: the player sampled DNA.</li>
 * <li>{@code bentenmod:aliens_unlocked}, {@code count} or {@code all}: the Omnitrix roster
 * size.</li>
 * <li>{@code bentenmod:power_used}, optional {@code power}: an alien power or move landed.</li>
 * <li>{@code bentenmod:event}, optional {@code event}: a one-off story moment.</li>
 * </ul>
 */
public final class OmnitrixTriggers {
    /** Power id for a move that is not an alien power in the JSON definition. */
    public static final String POWER_HAYMAKER = "haymaker";

    /** Event ids fired through {@link #EVENT}. */
    public static final String EVENT_FAIL_SAFE = "fail_safe";
    public static final String EVENT_MASTER_CONTROL = "master_control";
    public static final String EVENT_VILGAX_SUMMONED = "vilgax_summoned";
    public static final String EVENT_GLIDE = "null_void_glide";
    public static final String EVENT_NULL_VOID_RETURN = "null_void_return";
    public static final String EVENT_DIAGON_DEFEATED = "diagon_defeated";
    public static final String EVENT_MISSION_COMPLETE = "mission_complete";
    public static final String EVENT_ALL_MISSIONS = "all_missions";
    public static final String EVENT_ROAD_TRIP = "road_trip";
    public static final String EVENT_READ_GUIDE = "read_guide";
    public static final String EVENT_SECOND_POWER = "second_power";
    public static final String EVENT_PRISON_VAULT = "prison_vault";
    public static final String EVENT_MISSILE_AWAY = "missile_away";

    public static final IdTrigger TRANSFORMED =
            new IdTrigger(BenTenMod.getModIdAndName("transformed"), "alien");
    public static final IdTrigger DNA_SCANNED =
            new IdTrigger(BenTenMod.getModIdAndName("dna_scanned"), "alien");
    public static final IdTrigger POWER_USED =
            new IdTrigger(BenTenMod.getModIdAndName("power_used"), "power");
    public static final IdTrigger EVENT =
            new IdTrigger(BenTenMod.getModIdAndName("event"), "event");
    public static final CountTrigger ALIENS_UNLOCKED =
            new CountTrigger(BenTenMod.getModIdAndName("aliens_unlocked"));

    private static boolean registered;

    private OmnitrixTriggers() {}

    /** Registers every trigger once. Safe to call from both loaders' setup. */
    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        Services.PLATFORM.registerCriterion(TRANSFORMED);
        Services.PLATFORM.registerCriterion(DNA_SCANNED);
        Services.PLATFORM.registerCriterion(POWER_USED);
        Services.PLATFORM.registerCriterion(EVENT);
        Services.PLATFORM.registerCriterion(ALIENS_UNLOCKED);
    }

    /** A trigger whose only condition is one optional id string. */
    public static final class IdTrigger extends SimpleCriterionTrigger<IdTrigger.Instance> {
        private final ResourceLocation id;
        private final String field;

        private IdTrigger(ResourceLocation id, String field) {
            this.id = id;
            this.field = field;
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        protected Instance createInstance(JsonObject json, ContextAwarePredicate player,
                DeserializationContext context) {
            String value = json.has(field) ? GsonHelper.getAsString(json, field) : null;
            return new Instance(id, field, player, value);
        }

        /** Criterion that matches any value. */
        public Instance any() {
            return new Instance(id, field, ContextAwarePredicate.ANY, null);
        }

        /** Criterion that matches one value. */
        public Instance of(String value) {
            return new Instance(id, field, ContextAwarePredicate.ANY, value);
        }

        public Instance of(ResourceLocation value) {
            return of(value.toString());
        }

        public void trigger(ServerPlayer player, String value) {
            trigger(player, instance -> instance.matches(value));
        }

        public void trigger(ServerPlayer player, ResourceLocation value) {
            trigger(player, value.toString());
        }

        public static final class Instance extends AbstractCriterionTriggerInstance {
            private final String field;
            private final @Nullable String value;

            private Instance(ResourceLocation id, String field, ContextAwarePredicate player,
                    @Nullable String value) {
                super(id, player);
                this.field = field;
                this.value = value;
            }

            boolean matches(String actual) {
                return value == null || value.equals(actual);
            }

            @Override
            public JsonObject serializeToJson(SerializationContext context) {
                JsonObject json = super.serializeToJson(context);
                if (value != null) {
                    json.addProperty(field, value);
                }
                return json;
            }
        }
    }

    /** A trigger on the number of unlocked aliens: a minimum count, or "every alien loaded". */
    public static final class CountTrigger extends SimpleCriterionTrigger<CountTrigger.Instance> {
        private final ResourceLocation id;

        private CountTrigger(ResourceLocation id) {
            this.id = id;
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        protected Instance createInstance(JsonObject json, ContextAwarePredicate player,
                DeserializationContext context) {
            return new Instance(id, player, GsonHelper.getAsInt(json, "count", 0),
                    GsonHelper.getAsBoolean(json, "all", false));
        }

        public Instance atLeast(int count) {
            return new Instance(id, ContextAwarePredicate.ANY, count, false);
        }

        /** Matches once the player holds every alien the data packs define. */
        public Instance all() {
            return new Instance(id, ContextAwarePredicate.ANY, 0, true);
        }

        public void trigger(ServerPlayer player, int unlocked) {
            trigger(player, instance -> instance.matches(unlocked));
        }

        public static final class Instance extends AbstractCriterionTriggerInstance {
            private final int count;
            private final boolean all;

            private Instance(ResourceLocation id, ContextAwarePredicate player, int count,
                    boolean all) {
                super(id, player);
                this.count = count;
                this.all = all;
            }

            boolean matches(int unlocked) {
                return all ? unlocked >= Aliens.DATA.all().size() : unlocked >= count;
            }

            @Override
            public JsonObject serializeToJson(SerializationContext context) {
                JsonObject json = super.serializeToJson(context);
                if (all) {
                    json.addProperty("all", true);
                } else {
                    json.addProperty("count", count);
                }
                return json;
            }
        }
    }
}
