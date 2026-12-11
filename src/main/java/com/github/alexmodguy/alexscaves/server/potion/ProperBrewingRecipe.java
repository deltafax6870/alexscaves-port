package com.github.alexmodguy.alexscaves.server.potion;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.brewing.BrewingRecipe;

import javax.annotation.Nonnull;

class ProperBrewingRecipe extends BrewingRecipe {

    private final ItemStack input;

    public ProperBrewingRecipe(ItemStack input, Ingredient ingredient, ItemStack output) {
        super(Ingredient.of(input.getItem()), ingredient, output);
        this.input = input.copy();
    }

    @Override
    public boolean isInput(@Nonnull ItemStack stack) {
        return ItemStack.isSameItemSameComponents(input, stack);
    }

}
