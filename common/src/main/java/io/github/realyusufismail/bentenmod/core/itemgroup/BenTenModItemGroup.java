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
package io.github.realyusufismail.bentenmod.core.itemgroup;

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.core.init.BlockInit;
import io.github.realyusufismail.bentenmod.core.init.EntityTypesInit;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.core.registries.Registries;
import io.github.realyusufismail.bentenmod.platform.Services;
import io.github.realyusufismail.bentenmod.platform.registry.RegistrationProvider;
import io.github.realyusufismail.bentenmod.platform.registry.RegistryObject;

public class BenTenModItemGroup {

    public static final RegistrationProvider<CreativeModeTab> TABS =
            RegistrationProvider.get(Registries.CREATIVE_MODE_TAB, BenTenMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> BENTEN_TAB = TABS.register("creativetab",
            () -> createCreativeTab(Services.PLATFORM.creativeTabBuilder()));

    private static CreativeModeTab createCreativeTab(CreativeModeTab.Builder builder) {
        builder.displayItems((itemDisplayParameters, out) -> displayOrder().forEach(out::accept));
        builder.icon(() -> new ItemStack(ItemInit.OMNITRIX_WATCH.get()));
        builder.title(Component.translatable("creativetab.bentenmod"));
        return builder.build();
    }

    /**
     * The order of the creative tab. A new item goes next to the things it belongs with; the
     * creativeTabListsEveryItemOnce GameTest fails until it has a place here.
     */
    public static List<Item> sortedItems() {
        return Stream.<Supplier<? extends ItemLike>>of(
                // The watch and what goes with it
                ItemInit.OMNITRIX_WATCH, ItemInit.OMNITRIX_GUIDE, ItemInit.MASTER_CONTROL,
                BlockInit.OMNITRIX_POD, BlockInit.OmnitrixCrafter, ItemInit.OMNITRIX_CORE,
                ItemInit.LEGENDARY_CASING, ItemInit.BLACK_DIAMOND_LENS,
                // Food
                ItemInit.OMNITRIX_APPLE, ItemInit.ENCHANTED_OMNITRIX_APPLE, ItemInit.FIRE_APPLE,
                ItemInit.RUBY_APPLE,
                // Plumber and Null Void gear
                ItemInit.PLUMBER_BADGE, ItemInit.PLUMBER_DATA_CORE, ItemInit.PLUMBER_BLASTER,
                ItemInit.PLUMBER_HELMET, ItemInit.PLUMBER_CHESTPLATE, ItemInit.PLUMBER_LEGGINGS,
                ItemInit.PLUMBER_BOOTS, ItemInit.NULL_VOID_PROJECTOR, ItemInit.NULL_VOID_GLIDER,
                ItemInit.CELL_KEY,
                // Bosses: the summoning item, then what mobs drop
                ItemInit.VILGAX_BEACON, ItemInit.VILGAX_CORE, ItemInit.KRAAB_CLAW,
                ItemInit.TECHADON_CORE, ItemInit.ANIMO_MUTAGEN, ItemInit.NULL_GUARDIAN_MEMBRANE,
                ItemInit.PRISONER_CUFFS, ItemInit.ECTONURITE_SHARD, ItemInit.RIFT_KEY,
                ItemInit.CELESTIALSAPIEN_DNA,
                // Weapons with a story, then each tool set
                ItemInit.SWORD, ItemInit.AXE, ItemInit.HEATBLAST_SWORD,
                ItemInit.FOREVER_KNIGHT_SWORD, ItemInit.SIXSIX_WRIST_BLADE, ItemInit.IMPERIUM_SWORD,
                ItemInit.IMPERIUM_AXE, ItemInit.IMPERIUM_PICKAXE,
                ItemInit.IMPERIUM_PICKAXE_UPGRADED, ItemInit.INFINITUM_SWORD,
                ItemInit.INFINITUM_AXE, ItemInit.INFINITUM_PICKAXE, ItemInit.INFINITUM_SHOVEL,
                ItemInit.INFINITUM_HOE, ItemInit.BLACK_DIAMOND_SWORD, ItemInit.BLACK_DIAMOND_AXE,
                ItemInit.BLACK_DIAMOND_PICKAXE, ItemInit.BLACK_DIAMOND_SHOVEL,
                ItemInit.BLACK_DIAMOND_HOE,
                // Armour sets
                ItemInit.HELMET, ItemInit.CHESTPLATE, ItemInit.LEGGINGS, ItemInit.BOOTS,
                ItemInit.JACKET, ItemInit.HEATBLAST_HELMET, ItemInit.HEATBLAST_CHESTPLATE,
                ItemInit.HEATBLAST_LEGGINGS, ItemInit.HEATBLAST_BOOTS, ItemInit.XLR8_HELMET,
                ItemInit.XLR8_CHESTPLATE, ItemInit.XLR8_LEGGINGS, ItemInit.XLR8_BOOTS,
                ItemInit.FOURARMS_HELMET, ItemInit.FOURARMS_CHESTPLATE, ItemInit.FOURARMS_LEGGINGS,
                ItemInit.FOURARMS_BOOT, ItemInit.INFINITUM_HELMET, ItemInit.INFINITUM_CHESTPLATE,
                ItemInit.INFINITUM_LEGGINGS, ItemInit.INFINITUM_BOOTS,
                ItemInit.BLACK_DIAMOND_HELMET, ItemInit.BLACK_DIAMOND_CHESTPLATE,
                ItemInit.BLACK_DIAMOND_LEGGINGS, ItemInit.BLACK_DIAMOND_BOOTS,
                // Materials: raw, then refined
                ItemInit.RAW_OMNITRIX, ItemInit.OMNITRIX, ItemInit.RAW_LEGENDARY,
                ItemInit.LEGENDARY, ItemInit.RAW_IMPERIUM, ItemInit.IMPERIUM,
                ItemInit.INFINITUM_SCRAP, ItemInit.INFINITUM, ItemInit.BLACK_DIAMOND_SCRAP,
                ItemInit.BLACK_DIAMOND, ItemInit.RUBY, ItemInit.FIRE, ItemInit.SPEED,
                ItemInit.TAYDENITE, ItemInit.NULL_CRYSTAL,
                // Each ore next to its storage block
                BlockInit.OMNITRIX_ORE, BlockInit.DEEPSLATE_OMNITRIX_ORE, BlockInit.OMNITRIX_BLOCK,
                BlockInit.LEGENDARY_ORE, BlockInit.DEEPSLATE_LEGENDARY_ORE,
                BlockInit.LEGENDARY_BLOCK, BlockInit.IMPERIUM_ORE, BlockInit.DEEPSLATE_IMPERIUM_ORE,
                BlockInit.IMPERIUM_BLOCK, BlockInit.INFINITUM_ORE, BlockInit.INFINITUM_BLOCK,
                BlockInit.BLACK_DIAMOND_ORE, BlockInit.DEEPSLATE_BLACK_DIAMOND_ORE,
                BlockInit.BLACK_DIAMOND_BLOCK, BlockInit.RUBY_ORE, BlockInit.DEEPSLATE_RUBY_ORE,
                BlockInit.RUBY_BLOCK, BlockInit.FIRE_ORE, BlockInit.FIRE_BLOCK, BlockInit.SPEED_ORE,
                BlockInit.DEEPSLATE_SPEED_ORE, BlockInit.SPEED_BLOCK, BlockInit.TAYDENITE_ORE,
                BlockInit.TAYDENITE_BLOCK, BlockInit.NULL_CRYSTAL_ORE,
                // Null Void and Plumber building blocks
                BlockInit.NULL_VOID_STONE, BlockInit.NULL_VOID_STONE_BRICKS, BlockInit.PLUMBER_HULL,
                BlockInit.PRISON_WALL, BlockInit.PRISON_VAULT,
                // Spawn eggs
                EntityTypesInit.OMNITRIX_COW_SPAWN_EGG, EntityTypesInit.FOREVER_KNIGHT_SPAWN_EGG,
                EntityTypesInit.MUTANT_FROG_SPAWN_EGG, EntityTypesInit.MUTANT_BAT_SPAWN_EGG,
                EntityTypesInit.LUCUBRA_SPAWN_EGG, EntityTypesInit.ESOTERICA_SPAWN_EGG,
                EntityTypesInit.DIAGON_SPAWN_EGG, EntityTypesInit.TECHADON_SPAWN_EGG,
                EntityTypesInit.PLUMBER_SPAWN_EGG, EntityTypesInit.SIXSIX_SPAWN_EGG,
                EntityTypesInit.CRAB_SPAWN_EGG, EntityTypesInit.VILGAX_DRONE_SPAWN_EGG,
                EntityTypesInit.VILGAX_SPAWN_EGG)
            .map(item -> item.get().asItem())
            .toList();
    }

    /** Not ready to be had yet, so kept out of the tab. */
    public static Set<Item> hiddenItems() {
        // until it can be driven and seen (#124)
        return Set.of(ItemInit.RUSTBUCKET.get(), ItemInit.MISSILE_POD.get());
    }

    /** The sorted items, then any that were left out, so nothing is ever missing from the tab. */
    public static Set<Item> displayOrder() {
        Set<Item> items = new LinkedHashSet<>(sortedItems());
        // Block items and spawn eggs are registered in ItemInit.ITEMS too, so this covers them.
        ItemInit.ITEMS.getEntries().forEach(item -> items.add(item.get().asItem()));
        items.removeAll(hiddenItems());
        return items;
    }

    /** Loads this class so its entries are registered. */
    public static void init() {}
}
