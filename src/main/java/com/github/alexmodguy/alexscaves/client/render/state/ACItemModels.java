package com.github.alexmodguy.alexscaves.client.render.state;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Resolves native item layers at an authored attachment pose before deferred submission. */
public final class ACItemModels {
    private ACItemModels(){}
    public static void render(LivingEntity entity,ItemStack stack,ItemDisplayContext context,PoseStack pose,int light,int overlay){
        render(Minecraft.getInstance().getItemModelResolver(),entity,stack,context,pose,light,overlay);
    }
    public static void render(ItemModelResolver resolver,LivingEntity entity,ItemStack stack,ItemDisplayContext context,PoseStack pose,int light,int overlay){
        if(stack.isEmpty())return;
        var capture=ACGeometrySnapshot.Capture.current();
        if(capture==null)throw new IllegalStateException("Item attachments require native extraction");
        var item=new ItemStackRenderState();resolver.updateForLiving(item,stack,context,entity);
        capture.addItem(item,pose.last(),light,overlay,0);
    }
}
