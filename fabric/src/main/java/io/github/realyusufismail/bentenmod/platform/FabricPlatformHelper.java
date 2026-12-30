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
package io.github.realyusufismail.bentenmod.platform;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import io.github.realyusufismail.bentenmod.mixin.MobAccessor;
import com.google.gson.JsonObject;
import io.github.realyusufismail.bentenmod.core.blocks.bententable.OmnitrixCrafterCraftingBookCategory;
import io.github.realyusufismail.bentenmod.core.blocks.bententable.OmnitrixCrafterShapedRecipe;
import io.github.realyusufismail.bentenmod.platform.services.IPlatformHelper;
import io.github.realyusufismail.bentenmod.core.item.FabricOmnitrixWatchItem;
import io.github.realyusufismail.bentenmod.OmnitrixNetwork;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.function.BiFunction;

public class FabricPlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public net.minecraft.world.item.Item createOmnitrixWatchItem() {
        return new FabricOmnitrixWatchItem(new net.minecraft.world.item.Item.Properties());
    }

    @Override
    public CreativeModeTab.Builder creativeTabBuilder() {
        return FabricItemGroup.builder();
    }

    @Override
    public ItemStack itemStackFromJson(JsonObject json) {
        return ShapedRecipe.itemStackFromJson(json);
    }

    @Override
    public OmnitrixCrafterShapedRecipe createOmnitrixShapedRecipe(ResourceLocation id, String group,
            int width, int height, NonNullList<Ingredient> ingredients, ItemStack result,
            boolean showNotification, OmnitrixCrafterCraftingBookCategory category) {
        return new OmnitrixCrafterShapedRecipe(id, group, width, height, ingredients, result,
                showNotification, category);
    }

    /** Fabric can't add recipe book types without mixins, so the crafter has no recipe book. */
    @Override
    public boolean hasOmnitrixRecipeBook() {
        return false;
    }

    @Override
    public RecipeBookType omnitrixRecipeBookType() {
        return RecipeBookType.CRAFTING;
    }

    @Override
    public void syncOmnitrixState(ServerPlayer player) {
        if (player.connection != null) {
            OmnitrixNetwork.syncTrackers(player);
        }
    }

    @Override
    public boolean canBreak(ServerPlayer player, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state) {
        return net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.invoker()
            .beforeBlockBreak(player.level(), player, pos, state, null);
    }

    @Override
    public void sendFourArmsAction(ServerPlayer player, int action) {
        if (player.connection != null) {
            OmnitrixNetwork.sendFourArmsAction(player, action);
        }
    }

    @Override
    public void registerCriterion(net.minecraft.advancements.CriterionTrigger<?> trigger) {
        net.fabricmc.fabric.api.object.builder.v1.advancement.CriterionRegistry.register(trigger);
    }

    @Override
    public void sendPortalTravelEffect(ServerPlayer player) {
        if (player.connection != null) {
            OmnitrixNetwork.sendPortalTravelEffect(player);
        }
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> createMenuType(
            BiFunction<Integer, Inventory, T> factory) {
        return new MenuType<>(factory::apply, FeatureFlags.DEFAULT_FLAGS);
    }

    @Override
    public GoalSelector targetSelector(Mob mob) {
        return ((MobAccessor) mob).bentenmod$targetSelector();
    }
}
