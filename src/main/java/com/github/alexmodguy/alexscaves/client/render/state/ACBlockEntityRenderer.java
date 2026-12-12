package com.github.alexmodguy.alexscaves.client.render.state;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Evaluates authored animation with a live block entity, then submits detached native commands. */
public interface ACBlockEntityRenderer<T extends BlockEntity> extends BlockEntityRenderer<T,ACBlockEntityRenderState> {
    void render(T entity,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay);
    @Override default ACBlockEntityRenderState createRenderState(){return new ACBlockEntityRenderState();}
    @Override default void extractRenderState(T entity,ACBlockEntityRenderState state,float partial,Vec3 cameraPosition,ModelFeatureRenderer.CrumblingOverlay breaking){
        BlockEntityRenderer.super.extractRenderState(entity,state,partial,cameraPosition,breaking);
        if(breaking!=null)state.breakProgress=new ModelFeatureRenderer.CrumblingOverlay(breaking.progress(),breaking.cameraPose().copy());
        try(var capture=new ACGeometrySnapshot.Capture()){
            render(entity,partial,new PoseStack(),capture,state.lightCoords,OverlayTexture.NO_OVERLAY);
            state.geometry=capture.freeze();
        }
    }
    @Override default void submit(ACBlockEntityRenderState state,PoseStack pose,SubmitNodeCollector output,CameraRenderState camera){
        if(state.geometry!=null){state.geometry.submit(pose,output,camera,0);if(state.breakProgress!=null)state.geometry.submitCrumbling(pose,output,state.breakProgress);}
    }
}
