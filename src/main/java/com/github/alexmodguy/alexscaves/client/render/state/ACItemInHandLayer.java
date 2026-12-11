package com.github.alexmodguy.alexscaves.client.render.state;

import com.github.alexthe666.citadel.client.model.basic.BasicEntityModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;

/** Native item-model extraction at the authored hand transform, with deferred item submission. */
public class ACItemInHandLayer<T extends LivingEntity,M extends BasicEntityModel<T> & ACArmedModel> extends ACRenderLayer<T,M> {
    protected final ItemModelResolver itemModelResolver;
    public ACItemInHandLayer(ACRenderLayerParent<T,M> parent,ItemModelResolver resolver){super(parent);itemModelResolver=resolver;}
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,T entity,float walk,float speed,float partial,float age,float yaw,float pitch){
        boolean right=entity.getMainArm()==HumanoidArm.RIGHT;
        renderArmWithItem(entity,right?entity.getMainHandItem():entity.getOffhandItem(),ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,HumanoidArm.RIGHT,pose,buffers,light);
        renderArmWithItem(entity,right?entity.getOffhandItem():entity.getMainHandItem(),ItemDisplayContext.THIRD_PERSON_LEFT_HAND,HumanoidArm.LEFT,pose,buffers,light);
    }
    protected void renderArmWithItem(LivingEntity entity,ItemStack stack,ItemDisplayContext context,HumanoidArm arm,PoseStack pose,MultiBufferSource buffers,int light){
        if(stack.isEmpty())return;
        pose.pushPose();
        try {
            getParentModel().translateToHand(arm,pose);pose.mulPose(Axis.XP.rotationDegrees(-90));pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate((arm==HumanoidArm.LEFT?-1:1)/16.0F,0.125F,-0.625F);
            var item=new ItemStackRenderState();itemModelResolver.updateForLiving(item,stack,context,entity);
            var capture=ACGeometrySnapshot.Capture.current();
            if(capture==null)throw new IllegalStateException("Held items require native entity extraction");
            capture.addItem(item,pose.last(),light,OverlayTexture.NO_OVERLAY,0);
        } finally {pose.popPose();}
    }
}
