package com.github.alexmodguy.alexscaves.client.render.blockentity;

import net.minecraft.client.renderer.rendertype.RenderTypes;

import com.github.alexmodguy.alexscaves.client.model.SauropodBaseModel;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.block.blockentity.AmberMonolithBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import com.github.alexmodguy.alexscaves.client.render.state.ACBlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class AmberMonolithBlockRenderer<T extends AmberMonolithBlockEntity> implements ACBlockEntityRenderer<T> {


    protected final RandomSource random = RandomSource.create();

    public AmberMonolithBlockRenderer(BlockEntityRendererProvider.Context rendererDispatcherIn) {
    }

    @Override
    public void render(T amber, float partialTicks, PoseStack poseStack, MultiBufferSource bufferIn, int combinedLightIn, int combinedOverlayIn) {
        Entity currentEntity = amber.getDisplayEntity(Minecraft.getInstance().level);
        float age = amber.tickCount + partialTicks;
        float spin = amber.getRotation(partialTicks);
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.65F, 0.5F);
        if (currentEntity != null) {
            float f = 0.45F;
            float f1 = Math.max(currentEntity.getBbWidth(), currentEntity.getBbHeight());
            if ((double) f1 > 1.0D) {
                f /= f1 * 1.5F;
            }
            poseStack.translate(0, f * 1.5F - 1.25F + (float) (Math.cos(age * 0.05) * 0.05F), 0);
            poseStack.scale(f, f, f);
            poseStack.mulPose(Axis.YP.rotationDegrees(spin));
            renderEntityInAmber(currentEntity, 0, 0, 0, 0, partialTicks, poseStack, bufferIn, 1.0F);
        }
        poseStack.popPose();
    }

    @SuppressWarnings({"rawtypes","unchecked"})
    public static <E extends Entity> void renderEntityInAmber(E entity,double x,double y,double z,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,float transparency){
        if(!(entity instanceof LivingEntity living))return;
        float xRot=living.getXRot(),xOld=living.xRotO,yRot=living.getYRot(),yOld=living.yRotO,body=living.yBodyRot,bodyOld=living.yBodyRotO,head=living.yHeadRot,headOld=living.yHeadRotO;
        try {
            living.setXRot(0);living.xRotO=0;living.setYRot(0);living.yRotO=0;living.yBodyRot=living.yBodyRotO=living.yHeadRot=living.yHeadRotO=0;
            var renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
            pose.pushPose();
            try {
                pose.scale(living.getScale(),-living.getScale(),living.getScale());
                int color=ColorUtil.packColor(0.3F,0.16F,0.2F,transparency);
                if(renderer instanceof com.github.alexmodguy.alexscaves.client.render.state.ACLivingEntityRenderer authored){
                    var model=authored.getModel();model.young=living.isBaby();model.riding=living.isPassenger() && living.getVehicle()!=null && living.getVehicle().shouldRiderSit();model.attackTime=living.getAttackAnim(partial);
                    if(model instanceof SauropodBaseModel sauropod)sauropod.straighten=true;
                    try {model.setupAnim(living,0,0,-0.1F,0,0);}finally{if(model instanceof SauropodBaseModel sauropod)sauropod.straighten=false;}
                    model.renderToBuffer(pose,buffers.getBuffer(RenderTypes.entityTranslucent(authored.getTextureLocation(living))),240,OverlayTexture.NO_OVERLAY,color);
                } else {
                    var nativeBody=com.github.alexmodguy.alexscaves.client.render.state.ACStaticLivingModels.extract(living,partial);
                    if(nativeBody!=null)nativeBody.render(pose,buffers.getBuffer(RenderTypes.entityTranslucent(nativeBody.texture())),240,OverlayTexture.NO_OVERLAY,color);
                }
            }finally{pose.popPose();}
        }finally{
            living.setXRot(xRot);living.xRotO=xOld;living.setYRot(yRot);living.yRotO=yOld;living.yBodyRot=body;living.yBodyRotO=bodyOld;living.yHeadRot=head;living.yHeadRotO=headOld;
        }
    }
}
