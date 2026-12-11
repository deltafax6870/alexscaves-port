package com.github.alexmodguy.alexscaves.client.render.state;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.block.dispatch.*;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.*;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

/** Native block display states, plus immutable quads for authored uniformly tinted static props. */
public final class ACBlockModels {
    private static final BlockDisplayContext DISPLAY_CONTEXT=BlockDisplayContext.create();
    // Weak model keys naturally discard geometry after a resource reload.
    private static final Map<BlockStateModel,List<BakedQuad>> STATIC_QUADS=new WeakHashMap<>();
    private ACBlockModels(){}
    public static void render(BlockState block,PoseStack pose,int light,int overlay){
        var capture=ACGeometrySnapshot.Capture.current();
        if(capture==null)throw new IllegalStateException("Block props require native extraction");
        var state=new BlockModelRenderState();Minecraft.getInstance().getBlockModelResolver().update(state,block,DISPLAY_CONTEXT);
        if(!state.isEmpty())capture.addBlock(state,pose.last(),light,overlay);
    }
    /** The bomb and waste drum are static JSON props; retain their authored pulse tint and material passes. */
    public static void renderTinted(BlockState state,PoseStack pose,MultiBufferSource buffers,float red,float green,float blue,int light,int overlay){
        var model=Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        List<BakedQuad> quads=STATIC_QUADS.computeIfAbsent(model,ACBlockModels::collectStaticQuads);
        var instance=new QuadInstance();instance.setColor(ARGB.colorFromFloat(1,Mth.clamp(red,0,1),Mth.clamp(green,0,1),Mth.clamp(blue,0,1)));instance.setLightCoords(light);instance.setOverlayCoords(overlay);
        for(var quad:quads)buffers.getBuffer(quad.materialInfo().itemRenderType()).putBakedQuad(pose.last(),quad,instance);
    }
    @SuppressWarnings("deprecation")
    private static List<BakedQuad> collectStaticQuads(BlockStateModel model){
        var parts=new ArrayList<BlockStateModelPart>();model.collectParts(RandomSource.create(42),parts);
        var quads=new ArrayList<BakedQuad>();
        for(var part:parts){for(var face:Direction.values())quads.addAll(part.getQuads(face));quads.addAll(part.getQuads(null));}
        return List.copyOf(quads);
    }
}
