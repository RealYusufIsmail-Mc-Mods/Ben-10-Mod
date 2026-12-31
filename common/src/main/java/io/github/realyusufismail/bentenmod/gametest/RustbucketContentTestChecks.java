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

import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.arena;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.done;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.park;
import static io.github.realyusufismail.bentenmod.gametest.RustbucketTestChecks.seatedOwner;

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import io.github.realyusufismail.bentenmod.core.init.RecipeTypeInit;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;

/** GameTests for how a player comes by the Rustbucket (#124): its recipes and its advancement. */
public final class RustbucketContentTestChecks {
    private static final String ROAD_TRIP = "story/road_trip";

    private RustbucketContentTestChecks() {}

    public static void rustbucketRecipesResolve(GameTestHelper helper) {
        assertRecipe(helper, "rustbucket", ItemInit.RUSTBUCKET.get(), Blocks.IRON_BLOCK,
                Blocks.IRON_BLOCK, Blocks.IRON_BLOCK, Blocks.GLASS, ItemInit.LEGENDARY_CASING.get(),
                Blocks.GLASS, Blocks.COAL_BLOCK, Blocks.BLAST_FURNACE, Blocks.COAL_BLOCK);
        assertRecipe(helper, "missile_pod", ItemInit.MISSILE_POD.get(), Blocks.TNT,
                ItemInit.TECHADON_CORE.get(), Blocks.TNT, Blocks.IRON_BLOCK, Blocks.DISPENSER,
                Blocks.IRON_BLOCK);
        helper.succeed();
    }

    /** It loads, and driving is what grants it: not sitting at the wheel or turning on the spot. */
    public static void rustbucketAdvancementLoads(GameTestHelper helper) {
        BlockPos feet = arena(helper);
        RustbucketEntity vehicle = park(helper, feet);
        ServerPlayer driver = seatedOwner(helper, vehicle, feet);
        vehicle.tick();
        vehicle.tick();
        helper.assertFalse(GameTestChecks.advancementDone(driver, ROAD_TRIP),
                "granted for sitting at the wheel");
        vehicle.setYRot(vehicle.getYRot() + 30.0F);
        vehicle.tick();
        helper.assertFalse(GameTestChecks.advancementDone(driver, ROAD_TRIP),
                "granted for turning on the spot");
        vehicle.setPos(vehicle.position().add(0.0, 0.0, 0.5));
        vehicle.tick();
        GameTestChecks.assertAdvancement(helper, driver, ROAD_TRIP);
        done(helper, feet);
    }

    /** The Crafter recipe of that name makes the item from these, read left to right and down. */
    private static void assertRecipe(GameTestHelper helper, String name, ItemLike result,
            ItemLike... grid) {
        var recipe = helper.getLevel()
            .getRecipeManager()
            .byKey(BenTenMod.getModIdAndName(name))
            .orElse(null);
        helper.assertTrue(recipe != null, "no " + name + " recipe");
        helper.assertTrue(recipe.getType() == RecipeTypeInit.OMNITRIX_CRAFTER_TYPE.get(),
                name + " isn't made in the Omnitrix Crafter");
        helper.assertTrue(
                recipe.getResultItem(helper.getLevel().registryAccess()).is(result.asItem()),
                name + " makes the wrong thing");
        var ingredients = recipe.getIngredients();
        helper.assertTrue(ingredients.size() == grid.length, name + " takes " + ingredients.size());
        for (int slot = 0; slot < grid.length; slot++) {
            helper.assertTrue(ingredients.get(slot).test(new ItemStack(grid[slot])),
                    name + " slot " + slot + " doesn't take " + grid[slot]);
        }
    }
}
