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
package io.github.realyusufismail.bentenmod.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.alien.AlienDefinition;
import io.github.realyusufismail.bentenmod.alien.Aliens;
import io.github.realyusufismail.bentenmod.omnitrix.DialSections;
import io.github.realyusufismail.bentenmod.omnitrix.FieldGuide;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.KeybindContents;
import net.minecraft.network.chat.contents.LiteralContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The Field Guide's entries and their text, checked on a server. */
public final class FieldGuideTestChecks {
    private static final Map<String, String> DEFAULT_KEYS = Map.of("key.bentenmod.omnitrix", "G",
            "key.bentenmod.use_alien_power", "V", "key.bentenmod.use_alien_secondary_power", "B",
            "key.bentenmod.revert_to_human", "H", "key.sneak", "Left Shift", "key.sprint",
            "Left Control", "key.inventory", "E");
    /** An alien as another data pack might add it: no tip, no name and nothing to scan. */
    private static final ResourceLocation STRANGER = new ResourceLocation("otherpack", "stranger");

    private FieldGuideTestChecks() {}

    public static void guideEntriesHaveTheirText(GameTestHelper helper) {
        JsonObject lang = english(helper);
        Set<String> used = new HashSet<>(
                List.of(FieldGuide.UNLOCKED, FieldGuide.LOCKED, FieldGuide.GOALS_LABEL));
        Set<String> ids = new HashSet<>();
        List<FieldGuide.Category> categories = FieldGuide.categories(withStranger());
        for (FieldGuide.Category category : categories) {
            helper.assertTrue(ids.add("category " + category.id()),
                    category.id() + " is there twice");
            helper.assertTrue(!category.icon().get().isEmpty(), category.id() + " has no icon");
            helper.assertTrue(!category.entries().isEmpty(), category.id() + " has no entries");
            collect(helper, lang, used, category.title());
            for (FieldGuide.Entry entry : category.entries()) {
                helper.assertTrue(ids.add(entry.id()), entry.id() + " is there twice");
                helper.assertTrue(!entry.icon().get().isEmpty(), entry.id() + " has no icon");
                helper.assertTrue(!entry.facts().isEmpty(), entry.id() + " has no facts");
                helper.assertTrue(entry.lead() != null || entry.alien() != null,
                        entry.id() + " has no lead");
                if (!STRANGER.equals(entry.alien())) {
                    collect(helper, lang, used, entry.title());
                }
                if (entry.lead() != null) {
                    collect(helper, lang, used, entry.lead());
                }
                for (FieldGuide.Fact fact : entry.facts()) {
                    collect(helper, lang, used, fact.label());
                    collect(helper, lang, used, fact.text());
                }
            }
        }
        for (String key : lang.keySet()) {
            helper.assertTrue(!key.startsWith("guide." + BenTenMod.MOD_ID) || used.contains(key),
                    key + " is in the lang file but the guide never shows it");
        }
        helper.succeed();
    }

    public static void guideAliensComeFromTheData(GameTestHelper helper) {
        Map<ResourceLocation, AlienDefinition> data = Aliens.DATA.all();
        for (String name : DialSections.ORDER) {
            helper.assertTrue(data.containsKey(BenTenMod.getModIdAndName(name)),
                    name + " is not loaded");
        }
        List<FieldGuide.Entry> entries = aliens(withStranger());
        helper.assertTrue(
                entries.stream()
                    .map(FieldGuide.Entry::alien)
                    .toList()
                    .equals(DialSections.sort(List.copyOf(withStranger().keySet()))),
                "the aliens are not the data's, in the dial's order");
        for (FieldGuide.Entry entry : entries) {
            Set<String> facts = new HashSet<>();
            entry.facts().forEach(fact -> facts.add(key(fact.label())));
            helper.assertTrue(facts.contains("guide.bentenmod.fact.dna"),
                    entry.id() + " has no DNA line");
            if (!STRANGER.equals(entry.alien())) {
                helper.assertTrue(
                        facts.contains("guide.bentenmod.fact.power")
                                && facts.contains("guide.bentenmod.fact.second_power"),
                        entry.id() + " does not show both powers");
            } else {
                helper.assertTrue(!facts.contains("guide.bentenmod.fact.tip"),
                        "an alien of another pack has a tip");
            }
        }
        // what a client of another server is shown
        Map<ResourceLocation, AlienDefinition> shipped = FieldGuide.shippedAliens();
        for (String name : DialSections.ORDER) {
            ResourceLocation id = BenTenMod.getModIdAndName(name);
            helper.assertTrue(
                    shipped.containsKey(id)
                            && shipped.get(id).dnaSources().equals(data.get(id).dnaSources()),
                    name + " is missing from, or differs in, the jar's own aliens");
        }
        helper.succeed();
    }

    public static void guideGoalsAreTheAdvancements(GameTestHelper helper) {
        var advancements = helper.getLevel().getServer().getAdvancements();
        Set<ResourceLocation> named = new HashSet<>();
        for (FieldGuide.Category category : FieldGuide.categories(Aliens.DATA.all())) {
            for (FieldGuide.Entry entry : category.entries()) {
                for (FieldGuide.Goal goal : entry.goals()) {
                    var advancement = advancements.getAdvancement(goal.id());
                    helper.assertTrue(advancement != null,
                            entry.id() + " names " + goal.id() + ", which is no advancement");
                    helper.assertTrue(
                            key(advancement.getDisplay().getTitle()).equals(key(goal.title())),
                            goal.id() + " is shown under another title");
                    named.add(goal.id());
                }
            }
        }
        for (var advancement : advancements.getAllAdvancements()) {
            ResourceLocation id = advancement.getId();
            if (id.getNamespace().equals(BenTenMod.MOD_ID) && id.getPath().startsWith("story/")
                    && !id.getPath().equals("story/root")) {
                helper.assertTrue(named.contains(id), "no entry has " + id + " as a goal");
            }
        }
        helper.succeed();
    }

    public static void guideTextFitsThePages(GameTestHelper helper) {
        JsonObject lang = english(helper);
        for (FieldGuide.Category category : FieldGuide.categories(Aliens.DATA.all())) {
            fits(helper, lang, category.title(), FieldGuide.TEXT_WIDTH, 1);
            for (FieldGuide.Entry entry : category.entries()) {
                fits(helper, lang, entry.title(), FieldGuide.ROW_TEXT_WIDTH, 1);
                if (entry.lead() != null) {
                    fits(helper, lang, entry.lead(), FieldGuide.TEXT_WIDTH, FieldGuide.TEXT_LINES);
                }
                for (FieldGuide.Fact fact : entry.facts()) {
                    fits(helper, lang, fact.label(), FieldGuide.TEXT_WIDTH, 1);
                    fits(helper, lang, fact.text(), FieldGuide.TEXT_WIDTH, FieldGuide.TEXT_LINES);
                }
                for (FieldGuide.Goal goal : entry.goals()) {
                    fits(helper, lang, goal.title(), FieldGuide.GOAL_TEXT_WIDTH, 1);
                }
            }
        }
        helper.succeed();
    }

    private static Map<ResourceLocation, AlienDefinition> withStranger() {
        Map<ResourceLocation, AlienDefinition> aliens = new LinkedHashMap<>(Aliens.DATA.all());
        aliens.put(STRANGER, new AlienDefinition(0.6F, 1.8F, List.of(), false, 6000,
                AlienDefinition.DnaSources.EMPTY, 1200, Optional.empty()));
        return aliens;
    }

    private static List<FieldGuide.Entry> aliens(Map<ResourceLocation, AlienDefinition> data) {
        return FieldGuide.categories(data)
            .stream()
            .filter(category -> category.id().equals("aliens"))
            .flatMap(category -> category.entries().stream())
            .toList();
    }

    private static String key(Component component) {
        return component.getContents() instanceof TranslatableContents text ? text.getKey() : "";
    }

    /** Every key a component and its arguments name must have English text. */
    private static void collect(GameTestHelper helper, JsonObject lang, Set<String> used,
            Component component) {
        if (component.getContents() instanceof TranslatableContents text) {
            used.add(text.getKey());
            helper.assertTrue(lang.has(text.getKey()) || Language.getInstance().has(text.getKey()),
                    text.getKey() + " has no text");
            for (Object arg : text.getArgs()) {
                if (arg instanceof Component inner) {
                    collect(helper, lang, used, inner);
                }
            }
        }
    }

    private static String inEnglish(JsonObject lang, Component component) {
        if (component.getContents() instanceof KeybindContents key) {
            return DEFAULT_KEYS.getOrDefault(key.getName(), key.getName());
        }
        if (component.getContents() instanceof LiteralContents literal) {
            return literal.text();
        }
        TranslatableContents text = (TranslatableContents) component.getContents();
        String pattern = lang.has(text.getKey()) ? lang.get(text.getKey()).getAsString()
                : Language.getInstance().getOrDefault(text.getKey());
        Object[] args = new Object[text.getArgs().length];
        for (int i = 0; i < args.length; i++) {
            args[i] = inEnglish(lang, (Component) text.getArgs()[i]);
        }
        return String.format(pattern, args);
    }

    private static void fits(GameTestHelper helper, JsonObject lang, Component component, int width,
            int lines) {
        String text = inEnglish(lang, component);
        List<String> wrapped = wrap(text, width);
        helper.assertTrue(
                wrapped.size() <= lines
                        && wrapped.stream().allMatch(line -> widthOf(line) <= width),
                "too long for " + lines + " lines of " + width + " pixels: " + text);
    }

    private static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (line.isEmpty() || widthOf(longer) <= width) {
                line = longer;
            } else {
                lines.add(line);
                line = word;
            }
        }
        lines.add(line);
        return lines;
    }

    /** The width in vanilla's default font, which a server has no copy of. */
    private static int widthOf(String text) {
        return text.chars().map(c -> {
            if ("!',.:;i|".indexOf(c) >= 0) {
                return 2;
            }
            if ("l`".indexOf(c) >= 0) {
                return 3;
            }
            if (" It[](){}*\"".indexOf(c) >= 0) {
                return 4;
            }
            if ("fk<>".indexOf(c) >= 0) {
                return 5;
            }
            return "@~".indexOf(c) >= 0 ? 7 : 6;
        }).sum();
    }

    private static JsonObject english(GameTestHelper helper) {
        try (InputStream in = FieldGuideTestChecks.class
            .getResourceAsStream("/assets/bentenmod/lang/en_us.json")) {
            helper.assertTrue(in != null, "en_us.json is missing");
            Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8);
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
