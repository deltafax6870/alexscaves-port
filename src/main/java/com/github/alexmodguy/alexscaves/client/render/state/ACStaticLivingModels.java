package com.github.alexmodguy.alexscaves.client.render.state;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

/** Selects the native body model (including age variants) for an authored static, model-only preview. */
public final class ACStaticLivingModels {
    private ACStaticLivingModels(){}
    @SuppressWarnings({"rawtypes","unchecked"})
    public record Body(Model model,Object state,Identifier texture){
        public void render(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color){model.setupAnim(state);model.renderToBuffer(pose,vertices,light,overlay,color);}
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    public static Body extract(LivingEntity entity,float partial){
        var selected=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        if(!(selected instanceof LivingEntityRenderer renderer))return null;
        var state=(LivingEntityRenderState)renderer.createRenderState(entity,partial);
        state.bodyRot=state.yRot=state.xRot=state.walkAnimationPos=state.walkAnimationSpeed=0;
        state.ageInTicks=-0.1F;state.isUpsideDown=false;state.isInvisible=false;state.isInvisibleToPlayer=false;state.nameTag=null;
        if(state instanceof HumanoidRenderState humanoid)humanoid.isCrouching=false;
        var selection=new BodySelection();renderer.submit(state,new PoseStack(),selection,new CameraRenderState());
        return new Body(selection.model==null?renderer.getModel():selection.model,selection.model==null?state:selection.state,renderer.getTextureLocation(state));
    }
    private static final class BodySelection extends SubmitNodeStorage {
        private Model<?> model;private Object state;
        @Override public <S> void submitModel(Model<? super S> candidate,S state,PoseStack pose,RenderType type,int light,int overlay,int color,TextureAtlasSprite sprite,int outline,ModelFeatureRenderer.CrumblingOverlay breaking){if(model==null){model=candidate;this.state=state;}}
    }
}
