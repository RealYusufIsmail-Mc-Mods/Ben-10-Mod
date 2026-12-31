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
package io.github.realyusufismail.bentenmod.data.client;


import io.github.realyusufismail.bentenmod.BenTenMod;
import net.minecraft.data.DataGenerator;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.common.data.ExistingFileHelper;
import io.github.realyusufismail.bentenmod.platform.registry.RegistryObject;

import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.CRAB_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.FOREVER_KNIGHT_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.DIAGON_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.ESOTERICA_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.LUCUBRA_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.MUTANT_BAT_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.MUTANT_FROG_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.OMNITRIX_COW_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.PLUMBER_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.SIXSIX_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.TECHADON_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.VILGAX_DRONE_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.EntityTypesInit.VILGAX_SPAWN_EGG;
import static io.github.realyusufismail.bentenmod.core.init.ItemInit.*;

public class ModItemModelProvider extends ItemModelProvider {

    public ModItemModelProvider(DataGenerator generator, ExistingFileHelper existingFileHelper) {
        super(generator.getPackOutput(), BenTenMod.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        // items
        ITEMS.getEntries().stream().map(RegistryObject::get).forEach(this::registerItems);
    }

    public void registerItems(Item item) {
        String itemAsAsString = item.toString();

        // items
        if (itemAsAsString.equals(BLACK_DIAMOND.get().toString()))
            item(BLACK_DIAMOND.get().toString());
        else if (itemAsAsString.equals(BLACK_DIAMOND_SCRAP.get().toString()))
            item(BLACK_DIAMOND_SCRAP.get().toString());
        else if (itemAsAsString.equals(INFINITUM.get().toString()))
            item(INFINITUM.get().toString());
        else if (itemAsAsString.equals(INFINITUM_SCRAP.get().toString()))
            item(INFINITUM_SCRAP.get().toString());
        else if (itemAsAsString.equals(LEGENDARY.get().toString()))
            item(LEGENDARY.get().toString());
        else if (itemAsAsString.equals(OMNITRIX.get().toString()))
            item(OMNITRIX.get().toString());
        else if (itemAsAsString.equals(OMNITRIX_CORE.get().toString()))
            item(OMNITRIX_CORE.get().toString());
        else if (itemAsAsString.equals(LEGENDARY_CASING.get().toString()))
            item(LEGENDARY_CASING.get().toString());
        else if (itemAsAsString.equals(BLACK_DIAMOND_LENS.get().toString()))
            item(BLACK_DIAMOND_LENS.get().toString());
        else if (itemAsAsString.equals(KRAAB_CLAW.get().toString()))
            item(KRAAB_CLAW.get().toString());
        else if (itemAsAsString.equals(VILGAX_CORE.get().toString()))
            item(VILGAX_CORE.get().toString());
        else if (itemAsAsString.equals(VILGAX_BEACON.get().toString()))
            item(VILGAX_BEACON.get().toString());
        else if (itemAsAsString.equals(NULL_CRYSTAL.get().toString()))
            item(NULL_CRYSTAL.get().toString());
        else if (itemAsAsString.equals(NULL_VOID_PROJECTOR.get().toString()))
            item(NULL_VOID_PROJECTOR.get().toString());
        else if (itemAsAsString.equals(MASTER_CONTROL.get().toString()))
            item(MASTER_CONTROL.get().toString());
        else if (itemAsAsString.equals(OMNITRIX_GUIDE.get().toString()))
            item(OMNITRIX_GUIDE.get().toString());
        else if (itemAsAsString.equals(TAYDENITE.get().toString()))
            item(TAYDENITE.get().toString());
        else if (itemAsAsString.equals(NULL_GUARDIAN_MEMBRANE.get().toString()))
            item(NULL_GUARDIAN_MEMBRANE.get().toString());
        else if (itemAsAsString.equals(PRISONER_CUFFS.get().toString()))
            item(PRISONER_CUFFS.get().toString());
        else if (itemAsAsString.equals(CELL_KEY.get().toString()))
            item(CELL_KEY.get().toString());
        else if (itemAsAsString.equals(RIFT_KEY.get().toString()))
            item(RIFT_KEY.get().toString());
        else if (itemAsAsString.equals(ECTONURITE_SHARD.get().toString()))
            item(ECTONURITE_SHARD.get().toString());
        else if (itemAsAsString.equals(CELESTIALSAPIEN_DNA.get().toString()))
            item(CELESTIALSAPIEN_DNA.get().toString());
        else if (itemAsAsString.equals(PLUMBER_BADGE.get().toString()))
            item(PLUMBER_BADGE.get().toString());
        else if (itemAsAsString.equals(PLUMBER_DATA_CORE.get().toString()))
            item(PLUMBER_DATA_CORE.get().toString());
        else if (itemAsAsString.equals(PLUMBER_SPAWN_EGG.get().toString()))
            spawnEgg(PLUMBER_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(PLUMBER_BLASTER.get().toString()))
            tool(PLUMBER_BLASTER.get().toString());
        else if (itemAsAsString.equals(NULL_VOID_GLIDER.get().toString()))
            item(NULL_VOID_GLIDER.get().toString());
        else if (itemAsAsString.equals(PLUMBER_HELMET.get().toString()))
            item(PLUMBER_HELMET.get().toString());
        else if (itemAsAsString.equals(PLUMBER_CHESTPLATE.get().toString()))
            item(PLUMBER_CHESTPLATE.get().toString());
        else if (itemAsAsString.equals(PLUMBER_LEGGINGS.get().toString()))
            item(PLUMBER_LEGGINGS.get().toString());
        else if (itemAsAsString.equals(PLUMBER_BOOTS.get().toString()))
            item(PLUMBER_BOOTS.get().toString());
        else if (itemAsAsString.equals(OMNITRIX_WATCH.get().toString()))
            // at its own size the 3D watch would hide a quarter of the screen
            getBuilder(OMNITRIX_WATCH.get().toString())
                .parent(new ModelFile.UncheckedModelFile(mcLoc("builtin/entity")))
                .transforms()
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
                .translation(0, 1, 0)
                .scale(0.5F)
                .end()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                .translation(0, 1, 1)
                .scale(0.5F)
                .end();
        else if (itemAsAsString.equals(FIRE.get().toString()))
            item(FIRE.get().toString());
        else if (itemAsAsString.equals(RUBY.get().toString()))
            item(RUBY.get().toString());
        else if (itemAsAsString.equals(SPEED.get().toString()))
            item(SPEED.get().toString());
        else if (itemAsAsString.equals(IMPERIUM.get().toString()))
            item(IMPERIUM.get().toString());
        else if (itemAsAsString.equals(OMNITRIX_APPLE.get().toString()))
            item(OMNITRIX_APPLE.get().toString());
        else if (itemAsAsString.equals(ENCHANTED_OMNITRIX_APPLE.get().toString()))
            item(ENCHANTED_OMNITRIX_APPLE.get().toString());
        else if (itemAsAsString.equals(FIRE_APPLE.get().toString()))
            item(FIRE_APPLE.get().toString());
        else if (itemAsAsString.equals(RUBY_APPLE.get().toString()))
            item(RUBY_APPLE.get().toString());
        else if (itemAsAsString.equals(CRAB_SPAWN_EGG.get().toString()))
            item(CRAB_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(VILGAX_SPAWN_EGG.get().toString()))
            spawnEgg(VILGAX_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(VILGAX_DRONE_SPAWN_EGG.get().toString()))
            spawnEgg(VILGAX_DRONE_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(OMNITRIX_COW_SPAWN_EGG.get().toString()))
            spawnEgg(OMNITRIX_COW_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(FOREVER_KNIGHT_SPAWN_EGG.get().toString()))
            spawnEgg(FOREVER_KNIGHT_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(SIXSIX_SPAWN_EGG.get().toString()))
            spawnEgg(SIXSIX_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(TECHADON_SPAWN_EGG.get().toString()))
            spawnEgg(TECHADON_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(MUTANT_FROG_SPAWN_EGG.get().toString()))
            spawnEgg(MUTANT_FROG_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(MUTANT_BAT_SPAWN_EGG.get().toString()))
            spawnEgg(MUTANT_BAT_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(LUCUBRA_SPAWN_EGG.get().toString()))
            spawnEgg(LUCUBRA_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(ESOTERICA_SPAWN_EGG.get().toString()))
            spawnEgg(ESOTERICA_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(DIAGON_SPAWN_EGG.get().toString()))
            spawnEgg(DIAGON_SPAWN_EGG.get().toString());
        else if (itemAsAsString.equals(ANIMO_MUTAGEN.get().toString()))
            item(ANIMO_MUTAGEN.get().toString());
        else if (itemAsAsString.equals(TECHADON_CORE.get().toString()))
            item(TECHADON_CORE.get().toString());
        else if (itemAsAsString.equals(SIXSIX_WRIST_BLADE.get().toString()))
            tool(SIXSIX_WRIST_BLADE.get().toString());
        else if (itemAsAsString.equals(FOREVER_KNIGHT_SWORD.get().toString()))
            tool(FOREVER_KNIGHT_SWORD.get().toString());
        else if (itemAsAsString.equals(RUSTBUCKET.get().toString()))
            item(RUSTBUCKET.get().toString());
        else if (itemAsAsString.equals(MISSILE_POD.get().toString()))
            item(MISSILE_POD.get().toString());
        else if (itemAsAsString.equals(RAW_LEGENDARY.get().toString()))
            item(RAW_LEGENDARY.get().toString());
        else if (itemAsAsString.equals(RAW_IMPERIUM.get().toString()))
            item(RAW_IMPERIUM.get().toString());
        else if (itemAsAsString.equals(RAW_OMNITRIX.get().toString()))
            item(RAW_OMNITRIX.get().toString());

        // tools
        else if (itemAsAsString.equals(BLACK_DIAMOND_AXE.get().toString()))
            tool(BLACK_DIAMOND_AXE.get().toString());
        else if (itemAsAsString.equals(BLACK_DIAMOND_HOE.get().toString()))
            tool(BLACK_DIAMOND_HOE.get().toString());
        else if (itemAsAsString.equals(BLACK_DIAMOND_PICKAXE.get().toString()))
            tool(BLACK_DIAMOND_PICKAXE.get().toString());
        else if (itemAsAsString.equals(BLACK_DIAMOND_SHOVEL.get().toString()))
            tool(BLACK_DIAMOND_SHOVEL.get().toString());
        else if (itemAsAsString.equals(BLACK_DIAMOND_SWORD.get().toString()))
            tool(BLACK_DIAMOND_SWORD.get().toString());
        else if (itemAsAsString.equals(INFINITUM_AXE.get().toString()))
            tool(INFINITUM_AXE.get().toString());
        else if (itemAsAsString.equals(INFINITUM_HOE.get().toString()))
            tool(INFINITUM_HOE.get().toString());
        else if (itemAsAsString.equals(INFINITUM_PICKAXE.get().toString()))
            tool(INFINITUM_PICKAXE.get().toString());
        else if (itemAsAsString.equals(INFINITUM_SHOVEL.get().toString()))
            tool(INFINITUM_SHOVEL.get().toString());
        else if (itemAsAsString.equals(INFINITUM_SWORD.get().toString()))
            tool(INFINITUM_SWORD.get().toString());
        else if (itemAsAsString.equals(AXE.get().toString()))
            tool(AXE.get().toString());
        else if (itemAsAsString.equals(SWORD.get().toString()))
            bigTool(SWORD.get().toString());
        else if (itemAsAsString.equals(HEATBLAST_SWORD.get().toString()))
            bigTool(HEATBLAST_SWORD.get().toString());
        else if (itemAsAsString.equals(IMPERIUM_AXE.get().toString()))
            tool(IMPERIUM_AXE.get().toString());
        else if (itemAsAsString.equals(IMPERIUM_PICKAXE.get().toString()))
            tool(IMPERIUM_PICKAXE.get().toString());
        else if (itemAsAsString.equals(IMPERIUM_PICKAXE_UPGRADED.get().toString()))
            tool(IMPERIUM_PICKAXE_UPGRADED.get().toString());
        else if (itemAsAsString.equals(IMPERIUM_AXE.get().toString()))
            tool(IMPERIUM_AXE.get().toString());
        else if (itemAsAsString.equals(IMPERIUM_SWORD.get().toString()))
            tool(IMPERIUM_SWORD.get().toString());

        // xlr8 armour
        else if (itemAsAsString.equals(XLR8_HELMET.get().toString()))
            item(XLR8_HELMET.get().toString());
        else if (itemAsAsString.equals(XLR8_CHESTPLATE.get().toString()))
            item(XLR8_CHESTPLATE.get().toString());
        else if (itemAsAsString.equals(XLR8_LEGGINGS.get().toString()))
            item(XLR8_LEGGINGS.get().toString());
        else if (itemAsAsString.equals(XLR8_BOOTS.get().toString()))
            item(XLR8_BOOTS.get().toString());

        // black diamond armour
        else if (itemAsAsString.equals(BLACK_DIAMOND_HELMET.get().toString()))
            item(BLACK_DIAMOND_HELMET.get().toString());
        else if (itemAsAsString.equals(BLACK_DIAMOND_CHESTPLATE.get().toString()))
            item(BLACK_DIAMOND_CHESTPLATE.get().toString());
        else if (itemAsAsString.equals(BLACK_DIAMOND_LEGGINGS.get().toString()))
            item(BLACK_DIAMOND_LEGGINGS.get().toString());
        else if (itemAsAsString.equals(BLACK_DIAMOND_BOOTS.get().toString()))
            item(BLACK_DIAMOND_BOOTS.get().toString());

        // infinitum armour
        else if (itemAsAsString.equals(INFINITUM_HELMET.get().toString()))
            item(INFINITUM_HELMET.get().toString());
        else if (itemAsAsString.equals(INFINITUM_CHESTPLATE.get().toString()))
            item(INFINITUM_CHESTPLATE.get().toString());
        else if (itemAsAsString.equals(INFINITUM_LEGGINGS.get().toString()))
            item(INFINITUM_LEGGINGS.get().toString());
        else if (itemAsAsString.equals(INFINITUM_BOOTS.get().toString()))
            item(INFINITUM_BOOTS.get().toString());

        // 4 arms
        else if (itemAsAsString.equals(FOURARMS_HELMET.get().toString()))
            item(FOURARMS_HELMET.get().toString());
        else if (itemAsAsString.equals("fourarms_chestplate"))
            item("fourarms_chestplate");
        else if (itemAsAsString.equals(FOURARMS_LEGGINGS.get().toString()))
            item(FOURARMS_LEGGINGS.get().toString());
        else if (itemAsAsString.equals(FOURARMS_BOOT.get().toString()))
            item(FOURARMS_BOOT.get().toString());

        // legendary armour
        else if (itemAsAsString.equals(HELMET.get().toString()))
            item(HELMET.get().toString());
        else if (itemAsAsString.equals(CHESTPLATE.get().toString()))
            item(CHESTPLATE.get().toString());
        else if (itemAsAsString.equals(LEGGINGS.get().toString()))
            item(LEGGINGS.get().toString());
        else if (itemAsAsString.equals(BOOTS.get().toString()))
            item(BOOTS.get().toString());

        // heat blast
        else if (itemAsAsString.equals(HEATBLAST_HELMET.get().toString()))
            item(HEATBLAST_HELMET.get().toString());
        else if (itemAsAsString.equals(HEATBLAST_CHESTPLATE.get().toString()))
            item(HEATBLAST_CHESTPLATE.get().toString());
        else if (itemAsAsString.equals(HEATBLAST_LEGGINGS.get().toString()))
            item(HEATBLAST_LEGGINGS.get().toString());
        else if (itemAsAsString.equals(HEATBLAST_BOOTS.get().toString()))
            item(HEATBLAST_BOOTS.get().toString());

        else if (itemAsAsString.equals(JACKET.get().toString()))
            item(JACKET.get().toString());
    }

    private void tool(String name) {
        getBuilder(name).parent(getExistingFile(mcLoc("item/handheld")))
            .texture("layer0", "item/" + name);
    }

    /**
     * A handheld tool drawn at 32x32 and held about 1.4x larger than vanilla (#140). The scale is
     * the vanilla handheld scale times 1.4, and the translation is shifted so the hilt stays in the
     * hand instead of sliding outwards with the bigger blade. GUI, ground and fixed transforms are
     * inherited from item/handheld, so the icon still reads at 1x.
     */
    private void bigTool(String name) {
        ItemModelBuilder.TransformsBuilder t =
                getBuilder(name).parent(getExistingFile(mcLoc("item/handheld")))
                    .texture("layer0", "item/" + name)
                    .transforms();
        held(t, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, 0, -90, 55, -1.39f, 4.98f, 2.2f, 1.19f);
        held(t, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, 0, 90, -55, 1.39f, 4.98f, -1.2f, 1.19f);
        held(t, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, 0, -90, 25, 0.56f, 4.43f, 2.49f, 0.95f);
        held(t, ItemDisplayContext.FIRST_PERSON_LEFT_HAND, 0, 90, -25, 1.7f, 4.43f, -0.23f, 0.95f);
    }

    private static void held(ItemModelBuilder.TransformsBuilder t, ItemDisplayContext ctx, float rx,
            float ry, float rz, float tx, float ty, float tz, float scale) {
        t.transform(ctx).rotation(rx, ry, rz).translation(tx, ty, tz).scale(scale).end();
    }

    private void item(String name) {
        getBuilder(name).parent(getExistingFile(mcLoc("item/generated")))
            .texture("layer0", "item/" + name);
    }

    private void spawnEgg(String name) {
        getBuilder(name).parent(getExistingFile(mcLoc("item/template_spawn_egg")));
    }
}


