package com.github.alexmodguy.alexscaves.server.recipe;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class ACRecipeRegistry {
    public static final DeferredRegister<RecipeType<?>> TYPE_DEF_REG = DeferredRegister.create(Registries.RECIPE_TYPE, AlexsCaves.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> DEF_REG = DeferredRegister.create(Registries.RECIPE_SERIALIZER, AlexsCaves.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<NuclearFurnaceRecipe>> NUCLEAR_FURNACE_TYPE = TYPE_DEF_REG.register("nuclear_furnace", () -> new RecipeType<>() {
    });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<RecipeCaveMap>> CAVE_MAP = DEF_REG.register("cave_map", () -> new RecipeSerializer<>(MapCodec.unit(RecipeCaveMap::new), StreamCodec.unit(new RecipeCaveMap())));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<NuclearFurnaceRecipe>> NUCLEAR_FURNACE = DEF_REG.register("nuclear_furnace", () -> new RecipeSerializer<>(AbstractCookingRecipe.cookingMapCodec(NuclearFurnaceRecipe::new, 100), AbstractCookingRecipe.cookingStreamCodec(NuclearFurnaceRecipe::new)));
}
