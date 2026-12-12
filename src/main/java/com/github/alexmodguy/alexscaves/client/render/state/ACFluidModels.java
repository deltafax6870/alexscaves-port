package com.github.alexmodguy.alexscaves.client.render.state;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;

/** Native fluid materials derive opaque/cutout layers from the authored alpha; soda remains explicitly translucent. */
public final class ACFluidModels {
    private ACFluidModels(){}
    public static FluidModel.Unbaked acid(){return new FluidModel.Unbaked(new Material(Identifier.parse("alexscaves:block/acid_still")),new Material(Identifier.parse("alexscaves:block/acid_flowing")),null,(net.neoforged.neoforge.client.fluid.FluidTintSource)null);}
    public static FluidModel.Unbaked soda(){return new FluidModel.Unbaked(new Material(Identifier.parse("alexscaves:block/purple_soda_still"),true),new Material(Identifier.parse("alexscaves:block/purple_soda_flowing"),true),null,(net.neoforged.neoforge.client.fluid.FluidTintSource)null);}
}
