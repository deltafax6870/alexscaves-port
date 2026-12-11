package com.github.alexmodguy.alexscaves.client.render.state;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Runs authored rendering during extraction, then submits immutable native commands. */
public abstract class ACEntityRenderer<T extends Entity> extends EntityRenderer<T,ACEntityRenderState> {
    protected ACEntityRenderer(EntityRendererProvider.Context context){super(context);}
    @Override public ACEntityRenderState createRenderState(){return new ACEntityRenderState();}
    public abstract Identifier getTextureLocation(T entity);
    public Vec3 getRenderOffset(T entity,float partialTicks){return Vec3.ZERO;}
    protected float getShadowRadius(T entity){return shadowRadius;}
    protected float getShadowStrength(T entity){return shadowStrength;}
    @Override public Vec3 getRenderOffset(ACEntityRenderState state){return super.getRenderOffset(state).add(state.customOffset);}
    @Override protected float getShadowRadius(ACEntityRenderState state){return state.capturedShadowRadius;}
    @Override protected float getShadowStrength(ACEntityRenderState state){return state.capturedShadowStrength;}
    @Override public void extractRenderState(T entity,ACEntityRenderState state,float partialTicks){
        super.extractRenderState(entity,state,partialTicks);
        state.customOffset=getRenderOffset(entity,partialTicks);
        try(var capture=new ACGeometrySnapshot.Capture()){
            render(entity,Mth.rotLerp(partialTicks,entity.yRotO,entity.getYRot()),partialTicks,new PoseStack(),capture,getPackedLightCoords(entity,partialTicks));
            state.geometry=capture.freeze();
        }
        state.capturedShadowRadius=getShadowRadius(entity);state.capturedShadowStrength=getShadowStrength(entity);
    }
    /** Extracts riders and carried mobs without retaining a live entity in deferred commands. */
    @SuppressWarnings({"rawtypes","unchecked"})
    public static void renderNested(Entity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        EntityRenderer renderer=net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        if(renderer instanceof ACEntityRenderer authored){authored.render(entity,yaw,partial,pose,buffers,light);return;}
        var capture=ACGeometrySnapshot.Capture.current();
        if(capture==null)throw new IllegalStateException("Nested entities require native extraction");
        var state=renderer.createRenderState(entity,partial);state.lightCoords=light;
        capture.addEntity(renderer,state,pose.last());
    }
    /** Authored subclasses append their geometry, then delegate native name/leash submission here. */
    public void render(T entity,float yaw,float partialTicks,PoseStack pose,MultiBufferSource buffers,int light){
        var capture=ACGeometrySnapshot.Capture.current();
        if(capture==null)throw new IllegalStateException("Entity visuals must be extracted through the native render-state dispatcher");
        capture.includeVanillaFeatures();
    }
    @Override public void submit(ACEntityRenderState state,PoseStack pose,SubmitNodeCollector output,CameraRenderState camera){
        if(state.geometry!=null){state.geometry.submit(pose,output,camera,state.outlineColor);if(state.geometry.vanillaFeatures())super.submit(state,pose,output,camera);}
    }
}
