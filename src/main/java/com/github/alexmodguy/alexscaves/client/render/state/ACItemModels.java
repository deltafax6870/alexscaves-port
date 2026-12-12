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
    public static ItemStackRenderState resolve(net.minecraft.world.level.Level level,ItemStack stack,ItemDisplayContext context,int seed){
        var item=new ItemStackRenderState();Minecraft.getInstance().getItemModelResolver().updateForTopItem(item,stack,context,level,null,seed);return item;
    }
    public static void capture(ItemStackRenderState item,PoseStack pose,int light,int overlay){
        var capture=ACGeometrySnapshot.Capture.current();if(capture==null)throw new IllegalStateException("Item props require native extraction");
        if(!item.isEmpty())capture.addItem(item,pose.last(),light,overlay,0);
    }
    /** Resolve the fixed JSON model used by a projected prop, preserving the legacy seed and absent owner. */
    public static ItemStackRenderState resolveProjection(net.minecraft.world.entity.Entity entity,ItemStack stack){
        var item=new ItemStackRenderState();Minecraft.getInstance().getItemModelResolver().updateForTopItem(item,stack,ItemDisplayContext.NONE,entity.level(),null,0);return item;
    }
    public static void renderNonLiving(net.minecraft.world.entity.Entity entity,ItemStack stack,ItemDisplayContext context,PoseStack pose,int light,int overlay){
        if(stack.isEmpty())return;
        var capture=ACGeometrySnapshot.Capture.current();if(capture==null)throw new IllegalStateException("Item props require native extraction");
        var item=new ItemStackRenderState();Minecraft.getInstance().getItemModelResolver().updateForTopItem(item,stack,context,entity.level(),null,0);
        capture.addItem(item,pose.last(),light,overlay,0);
    }
    public static void projectSurface(ItemStackRenderState item,PoseStack pose,net.minecraft.client.renderer.MultiBufferSource buffers,java.util.function.Function<net.minecraft.resources.Identifier,net.minecraft.client.renderer.rendertype.RenderType> material,float red,float green,float blue,float alpha,int light,int overlay){
        int tint=net.minecraft.util.ARGB.colorFromFloat(net.minecraft.util.Mth.clamp(alpha,0,1),net.minecraft.util.Mth.clamp(red,0,1),net.minecraft.util.Mth.clamp(green,0,1),net.minecraft.util.Mth.clamp(blue,0,1));
        var surfaces=new ACSurfaceProjection(buffers,material,tint);pose.pushPose();
        try {pose.translate(0.5F,0.5F,0.5F);item.submit(pose,surfaces,light,overlay,0);if(!surfaces.replaySurfaces())capture(item,pose,light,overlay);}
        finally {pose.popPose();}
    }
    /** Project fixed baked-quad item models through an authored material, using each quad's actual atlas. */
    public static void project(ItemStackRenderState item,PoseStack pose,net.minecraft.client.renderer.MultiBufferSource buffers,java.util.function.Function<net.minecraft.resources.Identifier,net.minecraft.client.renderer.rendertype.RenderType> material,float red,float green,float blue,float alpha,int light,int overlay){
        var instance=new com.mojang.blaze3d.vertex.QuadInstance();instance.setColor(net.minecraft.util.ARGB.colorFromFloat(net.minecraft.util.Mth.clamp(alpha,0,1),net.minecraft.util.Mth.clamp(red,0,1),net.minecraft.util.Mth.clamp(green,0,1),net.minecraft.util.Mth.clamp(blue,0,1)));instance.setLightCoords(light);instance.setOverlayCoords(overlay);
        var collector=new net.minecraft.client.renderer.SubmitNodeStorage(){
            @Override public void submitItem(PoseStack modelPose,ItemDisplayContext context,int itemLight,int itemOverlay,int outline,int[] tints,java.util.List<net.minecraft.client.resources.model.geometry.BakedQuad> quads,ItemStackRenderState.FoilType foil){
                for(var quad:quads)buffers.getBuffer(material.apply(quad.materialInfo().sprite().atlasLocation())).putBakedQuad(modelPose.last(),quad,instance);
            }
        };
        pose.pushPose();
        try {
            // NONE's native item transform centers the model; these authored projections use 0..1 model coordinates.
            pose.translate(0.5F,0.5F,0.5F);item.submit(pose,collector,light,overlay,0);
            if(!collector.getSubmitsPerOrder().isEmpty())throw new IllegalArgumentException("Projected props require baked-quad item layers; special models must use native item submission");
        } finally {pose.popPose();}
    }
}
