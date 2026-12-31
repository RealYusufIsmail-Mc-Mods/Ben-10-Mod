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

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.alien.AlienDefinition;
import io.github.realyusufismail.bentenmod.alien.power.AlienPower;
import io.github.realyusufismail.bentenmod.core.init.BlockInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * What the Field Guide holds: its tabs, their entries and each entry's facts. The screen only draws
 * it, so a server can check it.
 */
public final class FieldGuide {
    /** The width in GUI pixels that the right page wraps text to. */
    public static final int TEXT_WIDTH = 128;
    /** How many wrapped lines a lead or a fact may take with the default keys. */
    public static final int TEXT_LINES = 3;
    /** The room for an entry's name in the list, in GUI pixels. */
    public static final int ROW_TEXT_WIDTH = 103;
    public static final String UNLOCKED = "guide.bentenmod.unlocked";
    public static final String LOCKED = "guide.bentenmod.locked";
    /** The label above an entry's goals. */
    public static final String GOALS_LABEL = "guide.bentenmod.fact.goals";
    /** The room for a goal's title beside its box, in GUI pixels. */
    public static final int GOAL_TEXT_WIDTH = TEXT_WIDTH - 11;

    private static final String DIAL_KEY = "key.bentenmod.omnitrix";
    private static final String POWER_KEY = "key.bentenmod.use_alien_power";
    private static final String SECOND_KEY = "key.bentenmod.use_alien_secondary_power";
    private static final String REVERT_KEY = "key.bentenmod.revert_to_human";
    private static final String PREFIX = "guide." + BenTenMod.MOD_ID + ".";
    /** The aliens with a tip in the lang file, and the keys that tip names. */
    private static final Map<String, List<String>> TIPS =
            Map.ofEntries(Map.entry("cannonbolt", List.of(SECOND_KEY)),
                    Map.entry("wildvine", List.of()), Map.entry("ditto", List.of()),
                    Map.entry("eyeguy", List.of()), Map.entry("waybig", List.of()));

    /** The advancements each entry shows as its goals, by the entry's id. */
    private static final Map<String, List<String>> GOALS = Map.ofEntries(
            Map.entry("getting_started", List.of("story/get_omnitrix", "story/read_guide")),
            Map.entry("your_powers", List.of("story/second_power")),
            Map.entry("using_the_dial", List.of("story/first_transformation")),
            Map.entry("time_and_recharge", List.of("story/fail_safe")),
            Map.entry("dna", List.of("story/first_scan", "story/five_aliens", "story/all_aliens")),
            Map.entry("alien_fourarms", List.of("story/haymaker", "story/thunder_clap")),
            Map.entry("alien_cannonbolt", List.of("story/cannonbolt_roll")),
            Map.entry("alien_waybig", List.of("story/way_big")),
            Map.entry("master_control", List.of("story/master_control")),
            Map.entry("forever_knights", List.of("story/defeat_forever_knight")),
            Map.entry("techadon", List.of("story/defeat_techadon")),
            Map.entry("sixsix", List.of("story/defeat_sixsix")),
            Map.entry("mutant_frogs", List.of("story/animo_mutants")),
            Map.entry("mutant_bats", List.of("story/animo_mutants")),
            Map.entry("kraab", List.of("story/defeat_kraab")),
            Map.entry("vilgax", List.of("story/summon_vilgax", "story/defeat_vilgax")),
            Map.entry("null_void",
                    List.of("story/enter_null_void", "story/null_void_glider",
                            "story/return_home")),
            Map.entry("sky_prisons", List.of("story/prison_vault")),
            Map.entry("zs_skayr", List.of("story/defeat_zs_skayr")),
            Map.entry("diagons_rift", List.of("story/enter_diagon_rift")),
            Map.entry("diagon", List.of("story/defeat_diagon")),
            Map.entry("plumber_missions", List.of("story/first_mission", "story/all_missions")),
            Map.entry("the_rustbucket", List.of("story/road_trip")),
            Map.entry("at_the_wheel", List.of("story/missile_away")));

    private FieldGuide() {}

    public record Fact(Component label, Component text) {
    }

    /** An advancement an entry names, with the lang keys of its own title and description. */
    public record Goal(ResourceLocation id, Component title, Component description) {
    }

    /**
     * @param lead the sentence under the title, null for an alien
     * @param alien the alien the entry is about, null for every other entry
     */
    public record Entry(String id, Supplier<ItemStack> icon, Component title,
            @Nullable Component lead, List<Fact> facts, List<Goal> goals,
            @Nullable ResourceLocation alien) {
    }

    public record Category(String id, Supplier<ItemStack> icon, Component title,
            List<Entry> entries) {
    }

    public static List<Category> categories(Map<ResourceLocation, AlienDefinition> aliens) {
        return List.of(category("start", of(ItemInit.OMNITRIX_WATCH), List.of(
                entry("getting_started", of(ItemInit.OMNITRIX_WATCH), fact("how"), fact("tip")),
                entry("using_the_dial", of(Items.COMPASS), fact("keys", DIAL_KEY), fact("how"),
                        fact("tip")),
                entry("your_powers", of(Items.BLAZE_POWDER), fact("keys", POWER_KEY, SECOND_KEY),
                        fact("how", REVERT_KEY)),
                entry("time_and_recharge", of(Items.CLOCK), fact("how"), fact("tip")),
                entry("dna", of(Items.SLIME_BALL), fact("how", "key.sneak"), fact("where")))),
                category("aliens", of(ItemInit.CELESTIALSAPIEN_DNA), aliens(aliens)),
                category("items", of(BlockInit.OmnitrixCrafter), List.of(
                        entry("finding_the_omnitrix", of(BlockInit.OMNITRIX_POD), fact("where"),
                                fact("how")),
                        entry("crafting_the_omnitrix", of(ItemInit.OMNITRIX_CORE), fact("step1"),
                                fact("step2"), fact("step3")),
                        entry("ores", of(ItemInit.RUBY), fact("overworld"), fact("nether")),
                        entry("tools_and_armour", of(ItemInit.INFINITUM_PICKAXE), fact("craft")),
                        entry("omnitrix_cows", of(ItemInit.OMNITRIX_APPLE), fact("where"),
                                fact("drops"), fact("tip")),
                        entry("master_control", of(ItemInit.MASTER_CONTROL), fact("where"),
                                fact("how"), fact("tip")))),
                category("enemies", of(ItemInit.FOREVER_KNIGHT_SWORD),
                        List.of(entry("forever_knights", of(ItemInit.FOREVER_KNIGHT_SWORD),
                                fact("beat"), fact("tip"), fact("drops")),
                                entry("techadon", of(ItemInit.TECHADON_CORE), fact("beat"),
                                        fact("tip"), fact("drops")),
                                entry("mutant_frogs", of(ItemInit.ANIMO_MUTAGEN), fact("where"),
                                        fact("beat"), fact("drops")),
                                entry("mutant_bats", of(Items.PHANTOM_MEMBRANE), fact("where"),
                                        fact("beat"), fact("drops")),
                                entry("sixsix", of(ItemInit.SIXSIX_WRIST_BLADE), fact("beat"),
                                        fact("tip"), fact("drops")))),
                category("bosses", of(ItemInit.NULL_VOID_PROJECTOR), List.of(
                        entry("kraab", of(ItemInit.KRAAB_CLAW), fact("where"), fact("drops"),
                                fact("craft")),
                        entry("vilgax", of(ItemInit.VILGAX_CORE), fact("how"), fact("drops")),
                        entry("null_void", of(ItemInit.NULL_VOID_PROJECTOR), fact("craft"),
                                fact("how")),
                        entry("sky_prisons", of(ItemInit.CELL_KEY), fact("how")),
                        entry("zs_skayr", of(ItemInit.ECTONURITE_SHARD), fact("where"),
                                fact("drops")),
                        entry("diagons_rift", of(ItemInit.RIFT_KEY), fact("craft"),
                                fact("how", "key.sneak"), fact("tip")),
                        entry("diagon", of(ItemInit.CELESTIALSAPIEN_DNA), fact("beat"), fact("how"),
                                fact("drops")),
                        entry("diagons_servants", of(Items.ROTTEN_FLESH), fact("lucubra"),
                                fact("esoterica"), fact("tentacles")))),
                category("rustbucket", of(ItemInit.PLUMBER_BADGE),
                        List.of(entry("plumber_missions", of(ItemInit.PLUMBER_DATA_CORE),
                                fact("how"), fact("tip")),
                                entry("the_rustbucket", of(ItemInit.RUSTBUCKET), fact("craft"),
                                        fact("how"), fact("keys", "key.sneak")),
                                entry("at_the_wheel", of(ItemInit.MISSILE_POD), fact("keys", "key.sprint"),
                                        fact("how", POWER_KEY), fact("craft", SECOND_KEY)),
                                entry("locks_and_storage", of(Items.CHEST),
                                        fact("keys", "key.sneak", "key.inventory"), fact("how"),
                                        fact("tip")),
                                entry("repairs_and_packing", of(Items.IRON_INGOT), fact("repair"),
                                        fact("pack", "key.sneak")))));
    }

    /**
     * The aliens as the mod's own jar ships them. A client of another server has no
     * {@code Aliens.DATA}, so the guide shows these there.
     */
    public static Map<ResourceLocation, AlienDefinition> shippedAliens() {
        Map<ResourceLocation, AlienDefinition> aliens = new LinkedHashMap<>();
        for (String name : DialSections.ORDER) {
            String path = "/data/" + BenTenMod.MOD_ID + "/aliens/" + name + ".json";
            try (InputStream stream = FieldGuide.class.getResourceAsStream(path)) {
                if (stream == null) {
                    continue;
                }
                Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
                AlienDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .resultOrPartial(error -> BenTenMod.LOGGER.error("{}: {}", path, error))
                    .ifPresent(alien -> aliens.put(BenTenMod.getModIdAndName(name), alien));
            } catch (IOException e) {
                BenTenMod.LOGGER.error("Could not read {}", path, e);
            }
        }
        return aliens;
    }

    private static List<Entry> aliens(Map<ResourceLocation, AlienDefinition> aliens) {
        return DialSections.sort(List.copyOf(aliens.keySet()))
            .stream()
            .map(id -> alien(id, aliens.get(id)))
            .toList();
    }

    private static Entry alien(ResourceLocation id, AlienDefinition definition) {
        boolean own = id.getNamespace().equals(BenTenMod.MOD_ID);
        String entry = "alien_" + (own ? "" : id.getNamespace() + ".") + id.getPath();
        List<Fact> facts = new ArrayList<>();
        definition.power().ifPresent(power -> facts.add(power("power", power, POWER_KEY)));
        definition.secondaryPower()
            .ifPresent(power -> facts.add(power("second_power", power, SECOND_KEY)));
        facts.add(new Fact(label("dna"), dna(definition)));
        List<String> tipKeys = own ? TIPS.get(id.getPath()) : null;
        if (tipKeys != null) {
            facts.add(new Fact(label("tip"), Component
                .translatable(PREFIX + "entry." + entry + ".fact.tip", keys(tipKeys))));
        }
        return new Entry(entry, of(ItemInit.CELESTIALSAPIEN_DNA),
                Component.translatable(id.toLanguageKey("alien")), null, List.copyOf(facts),
                goals(entry), id);
    }

    private static Fact power(String fact, AlienPower power, String key) {
        return new Fact(label(fact),
                Component.translatable(PREFIX + "power_line",
                        Component.translatable(
                                "power." + BenTenMod.MOD_ID + "." + power.type().getPath()),
                        Component.keybind(key)));
    }

    private static Component dna(AlienDefinition definition) {
        if (definition.unlockedByDefault()) {
            return Component.translatable(PREFIX + "dna_start");
        }
        AlienDefinition.DnaSources sources = definition.dnaSources();
        return Stream
            .concat(sources.entities().stream().map(FieldGuide::entityName),
                    sources.blocks().stream().map(FieldGuide::blockName))
            .reduce((names, name) -> Component.translatable(PREFIX + "dna_or", names, name))
            .orElseGet(() -> Component.translatable(PREFIX + "dna_none"));
    }

    private static Component entityName(ResourceLocation id) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(id)
            .map(EntityType::getDescription)
            .orElseGet(() -> Component.literal(id.toString()));
    }

    private static Component blockName(ResourceLocation id) {
        return BuiltInRegistries.BLOCK.getOptional(id)
            .<Component>map(Block::getName)
            .orElseGet(() -> Component.literal(id.toString()));
    }

    private static Category category(String id, Supplier<ItemStack> icon, List<Entry> entries) {
        return new Category(id, icon, Component.translatable(PREFIX + "category." + id), entries);
    }

    /** Each fact's text is looked up under the entry's own id. */
    private static Entry entry(String id, Supplier<ItemStack> icon, Line... lines) {
        String key = PREFIX + "entry." + id;
        List<Fact> facts = Stream.of(lines)
            .map(line -> new Fact(label(line.fact()),
                    Component.translatable(key + ".fact." + line.fact(), keys(line.keys()))))
            .toList();
        return new Entry(id, icon, Component.translatable(key + ".title"),
                Component.translatable(key + ".lead"), facts, goals(id), null);
    }

    private static List<Goal> goals(String entry) {
        return GOALS.getOrDefault(entry, List.of()).stream().map(path -> {
            String key = "advancements." + BenTenMod.MOD_ID + "." + path.replace('/', '.');
            return new Goal(BenTenMod.getModIdAndName(path), Component.translatable(key + ".title"),
                    Component.translatable(key + ".description"));
        }).toList();
    }

    private static Line fact(String fact, String... keys) {
        return new Line(fact, List.of(keys));
    }

    private static Component label(String fact) {
        return Component.translatable(PREFIX + "fact." + fact);
    }

    private static Object[] keys(List<String> keys) {
        return keys.stream().map(Component::keybind).toArray();
    }

    private static Supplier<ItemStack> of(ItemLike item) {
        return () -> new ItemStack(item);
    }

    private static Supplier<ItemStack> of(Supplier<? extends ItemLike> item) {
        return () -> new ItemStack(item.get());
    }

    private record Line(String fact, List<String> keys) {
    }
}
