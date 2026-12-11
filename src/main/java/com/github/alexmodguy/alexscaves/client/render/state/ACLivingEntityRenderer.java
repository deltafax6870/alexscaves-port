package com.github.alexmodguy.alexscaves.client.render.state;

import com.github.alexthe666.citadel.client.model.basic.BasicEntityModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import java.util.*;

/** Authored Citadel animation is evaluated while entities are available, never during submission. */
public abstract class ACLivingEntityRenderer<T extends LivingEntity,M extends BasicEntityModel<T>>
        extends ACEntityRenderer<T> implements ACRenderLayerParent<T,M> {
    protected M model;
    protected final List<ACRenderLayer<T,M>> layers=new ArrayList<>();
    protected ACLivingEntityRenderer(EntityRendererProvider.Context context,M model,float shadow){super(context);this.model=model;shadowRadius=shadow;}
    public final boolean addLayer(ACRenderLayer<T,M> layer){return layers.add(layer);}
    public M getModel(){return model;}
    @Override public abstract Identifier getTextureLocation(T entity);
    protected float getAttackAnim(T entity,float partial){return entity.getAttackAnim(partial);}
    protected float getBob(T entity,float partial){return entity.tickCount+partial;}
    protected boolean isBodyVisible(T entity){return !entity.isInvisible();}
    protected boolean isShaking(T entity){return entity.isFullyFrozen();}
    protected float getFlipDegrees(T entity){return 90;}
    protected float getWhiteOverlayProgress(T entity,float partial){return 0;}
    protected void scale(T entity,PoseStack pose,float partial){}
    public final void scaleForHologram(T entity,PoseStack pose,float partial){scale(entity,pose,partial);}
    public boolean isEntityUpsideDown(T entity){var name=entity.getCustomName();return name!=null && (name.getString().equals("Dinnerbone") || name.getString().equals("Grumm"));}
    protected RenderType getRenderType(T entity,boolean visible,boolean transparent,boolean glowing){
        var texture=getTextureLocation(entity);
        return transparent?RenderTypes.entityTranslucentCullItemTarget(texture):visible?model.renderType(texture):glowing?RenderTypes.outline(texture):null;
    }
    public static int getOverlayCoords(LivingEntity entity,float white){return OverlayTexture.pack(OverlayTexture.u(white),OverlayTexture.v(entity.hurtTime>0 || entity.deathTime>0));}
    private float bodyYaw(T entity,float head,float partial){
        if(entity.getVehicle() instanceof LivingEntity vehicle){
            float difference=Mth.clamp(Mth.wrapDegrees(head-Mth.rotLerp(partial,vehicle.yBodyRotO,vehicle.yBodyRot)),-85,85);
            float body=head-difference;return Math.abs(difference)>50?body+difference*0.2F:body;
        }
        return Mth.rotLerp(partial,entity.yBodyRotO,entity.yBodyRot);
    }
    @Override public void render(T entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        model.attackTime=getAttackAnim(entity,partial);model.riding=entity.isPassenger() && entity.getVehicle()!=null && entity.getVehicle().shouldRiderSit();model.young=entity.isBaby();
        float head=Mth.rotLerp(partial,entity.yHeadRotO,entity.yHeadRot),body=bodyYaw(entity,head,partial),relative=Mth.wrapDegrees(head-body),pitch=entity.getXRot(partial);
        if(isEntityUpsideDown(entity)){relative=-relative;pitch=-pitch;}
        float age=getBob(entity,partial),walk=0,speed=0;
        if(!entity.isPassenger() && entity.isAlive()){walk=entity.walkAnimation.position(partial);speed=Math.min(1,entity.walkAnimation.speed(partial));}
        if(entity.isBaby())walk*=3;
        pose.pushPose();
        try {
            if(entity.hasPose(Pose.SLEEPING) && entity.getBedOrientation()!=null){var bed=entity.getBedOrientation();float offset=entity.getEyeHeight(Pose.STANDING)-0.1F;pose.translate(-bed.getStepX()*offset,0,-bed.getStepZ()*offset);}
            float scale=entity.getScale();pose.scale(scale,scale,scale);
            setupRotations(entity,pose,age,body,partial);pose.scale(-1,-1,1);scale(entity,pose,partial);pose.translate(0,-1.501,0);
            model.prepareMobModel(entity,walk,speed,partial);model.setupAnim(entity,walk,speed,age,relative,pitch);
            boolean visible=isBodyVisible(entity),transparent=!visible && !entity.isInvisibleTo(Minecraft.getInstance().player);
            RenderType type=getRenderType(entity,visible,transparent,Minecraft.getInstance().shouldEntityAppearGlowing(entity));
            if(type!=null)model.renderToBuffer(pose,buffers.getBuffer(type),light,getOverlayCoords(entity,getWhiteOverlayProgress(entity,partial)),transparent?0x26FFFFFF:-1);
            if(!entity.isSpectator())for(var layer:layers)layer.render(pose,buffers,light,entity,walk,speed,partial,age,relative,pitch);
        } finally {pose.popPose();}
        super.render(entity,yaw,partial,pose,buffers,light);
    }
    protected void setupRotations(T entity,PoseStack pose,float age,float body,float partial){setupRotations(entity,pose,age,body,partial,entity.getScale());}
    protected void setupRotations(T entity,PoseStack pose,float age,float body,float partial,float entityScale){
        if(isShaking(entity))body+=(float)(Math.cos(Math.floor(age)*3.25F)*Math.PI*0.4F);
        if(!entity.hasPose(Pose.SLEEPING))pose.mulPose(Axis.YP.rotationDegrees(180-body));
        if(entity.deathTime>0){float fall=Math.min(1,Mth.sqrt((entity.deathTime+partial-1)/20*1.6F));pose.mulPose(Axis.ZP.rotationDegrees(fall*getFlipDegrees(entity)));}
        else if(entity.isAutoSpinAttack()){pose.mulPose(Axis.XP.rotationDegrees(-90-entity.getXRot()));pose.mulPose(Axis.YP.rotationDegrees(age*-75));}
        else if(entity.hasPose(Pose.SLEEPING)){
            Direction bed=entity.getBedOrientation();float angle=bed==null?body:switch(bed){case SOUTH->90;case NORTH->270;case EAST->180;default->0;};
            pose.mulPose(Axis.YP.rotationDegrees(angle));pose.mulPose(Axis.ZP.rotationDegrees(getFlipDegrees(entity)));pose.mulPose(Axis.YP.rotationDegrees(270));
        } else if(isEntityUpsideDown(entity)){pose.translate(0,(entity.getBbHeight()+0.1F)/entityScale,0);pose.mulPose(Axis.ZP.rotationDegrees(180));}
    }
}
