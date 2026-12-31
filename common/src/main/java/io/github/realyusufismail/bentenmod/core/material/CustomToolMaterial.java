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
package io.github.realyusufismail.bentenmod.core.material;

import io.github.realyusufismail.bentenmod.core.init.ItemInit;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.function.Supplier;

public enum CustomToolMaterial implements Tier {
    // Ladder: iron level 2 / 250 uses, diamond level 3 / 1561, netherite level 4 / 2031.
    // Mining speed and damage bonus match diamond (level 3) and netherite (level 4). Each item's
    // own damage and attack speed modifiers are added on top, in ItemInit.
    SWORD(3, 1561, 8f, 3f, 10, () -> Ingredient.of(ItemInit.LEGENDARY.get())),
    HEATBLAST_SWORD(3, 1561, 8f, 3f, 10, () -> Ingredient.of(ItemInit.FIRE.get())),
    BLACK_DIAMOND_SWORD(3, 1561, 8f, 3f, 10, () -> Ingredient.of(ItemInit.BLACK_DIAMOND.get())),
    BLACK_DIAMOND_AXE(3, 1561, 8f, 3f, 10, () -> Ingredient.of(ItemInit.BLACK_DIAMOND.get())),
    BLACK_DIAMOND_PICKAXE(3, 1561, 8f, 3f, 10, () -> Ingredient.of(ItemInit.BLACK_DIAMOND.get())),
    BLACK_DIAMOND_SHOVEL(3, 1561, 8f, 3f, 10, () -> Ingredient.of(ItemInit.BLACK_DIAMOND.get())),
    BLACK_DIAMOND_HOE(3, 1561, 8f, 3f, 10, () -> Ingredient.of(ItemInit.BLACK_DIAMOND.get())),
    INFINITUM_SWORD(4, 2031, 9f, 4f, 15, () -> Ingredient.of(ItemInit.INFINITUM.get())),
    INFINITUM_AXE(4, 2031, 9f, 4f, 15, () -> Ingredient.of(ItemInit.INFINITUM.get())),
    INFINITUM_PICKAXE(4, 2031, 9f, 4f, 15, () -> Ingredient.of(ItemInit.INFINITUM.get())),
    INFINITUM_SHOVEL(4, 2031, 9f, 4f, 15, () -> Ingredient.of(ItemInit.INFINITUM.get())),
    INFINITUM_HOE(4, 2031, 9f, 4f, 15, () -> Ingredient.of(ItemInit.INFINITUM.get())),
    AXE(3, 1561, 8f, 3f, 10, () -> Ingredient.of(ItemInit.RUBY.get())),
    IMPERIUM_SWORD(4, 2031, 9f, 4f, 15, () -> Ingredient.of(ItemInit.IMPERIUM.get())),
    IMPERIUM_PICKAXE(4, 2031, 9f, 4f, 15, () -> Ingredient.of(ItemInit.IMPERIUM.get())),
    IMPERIUM_PICKAXE_UPGRADED(4, 2300, 10f, 4f, 18, () -> Ingredient.of(ItemInit.IMPERIUM.get())),
    IMPERIUM_AXE(4, 2031, 9f, 4f, 15, () -> Ingredient.of(ItemInit.IMPERIUM.get()));


    private final int harvestLevel;
    private final int maxUses;
    private final float miningSpeed;
    private final float attackDamageBonus;
    private final int enchantability;
    private final Ingredient repairMaterial;

    CustomToolMaterial(int harvestLevel, int maxUses, float miningSpeed, float attackDamageBonus,
            int enchantability, Supplier<Ingredient> repairMaterial) {
        this.harvestLevel = harvestLevel;
        this.maxUses = maxUses;
        this.miningSpeed = miningSpeed;
        this.attackDamageBonus = attackDamageBonus;
        this.enchantability = enchantability;
        this.repairMaterial = repairMaterial.get();
    }

    @Override
    public int getUses() {
        return this.maxUses;
    }

    /** @return how fast the tool breaks the blocks it is made for (a bare hand is 1) */
    @Override
    public float getSpeed() {
        return this.miningSpeed;
    }

    /** @return damage added to the item's own attack damage modifier */
    @Override
    public float getAttackDamageBonus() {
        return this.attackDamageBonus;
    }

    @Override
    public int getLevel() {
        return this.harvestLevel;
    }

    @Override
    public int getEnchantmentValue() {
        return this.enchantability;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return this.repairMaterial;
    }

}
