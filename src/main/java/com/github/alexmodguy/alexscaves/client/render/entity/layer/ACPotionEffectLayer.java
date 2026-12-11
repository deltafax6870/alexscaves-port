package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import net.minecraft.client.renderer.rendertype.RenderTypes;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.ClientProxy;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.potion.DarknessIncarnateEffect;
import com.github.alexmodguy.alexscaves.server.potion.IrradiatedEffect;
import com.github.alexthe666.citadel.client.shader.PostEffectRegistry;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.Lightmap;
import com.github.alexmodguy.alexscaves.client.render.state.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.context.ContextKey;
import com.github.alexthe666.citadel.client.model.basic.BasicEntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class ACPotionEffectLayer extends RenderLayer {
    private record NativeVisuals(Identifier texture,int radiation,float darkness,boolean sugar,ACGeometrySnapshot bubble) {}
    private static final ContextKey<NativeVisuals> VISUALS = new ContextKey<>(Identifier.fromNamespaceAndPath(AlexsCaves.MODID,"potion_visuals"));
    @FunctionalInterface private interface ModelDraw { void render(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color); }

    private static final Identifier TEXTURE_BUBBLE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/entity/deep_one/bubble.png");
    private static final Identifier TEXTURE_WATER = Identifier.parse("textures/block/water_still.png");
    public static final Identifier INSIDE_BUBBLE_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/misc/inside_bubble.png");
    public static final Identifier TEXTURE_DARKNESS = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/entity/darkness_incarnate.png");
    public static final Identifier TEXTURE_SUGAR_RUSH = Identifier.fromNamespaceAndPath(AlexsCaves.MODID,
            "textures/entity/sugar_rush.png");

    public ACPotionEffectLayer(RenderLayerParent parent) {
        super(parent);
    }

    public static void renderBubbledFirstPerson(PoseStack poseStack) {
        poseStack.pushPose();
        renderBubbledFluid(Minecraft.getInstance(), poseStack, TEXTURE_BUBBLE, false);
        renderBubbledFluid(Minecraft.getInstance(), poseStack, INSIDE_BUBBLE_TEXTURE, true);
        poseStack.popPose();
    }

    public static void renderBubbledFluid(Minecraft p110726, PoseStack poseStack, Identifier texture,
            boolean translate) {
        BlockPos blockpos = BlockPos.containing(p110726.player.getX(), p110726.player.getEyeY(), p110726.player.getZ());
        float f = Lightmap.getBrightness(p110726.player.level().dimensionType(), p110726.player.level().getMaxLocalRawBrightness(blockpos));
        var buffers = p110726.renderBuffers().bufferSource();
        Matrix4f matrix4f = poseStack.last().pose();
        VertexConsumer bufferbuilder = buffers.getBuffer(RenderTypes.blockScreenEffect(texture));
        int color = net.minecraft.util.ARGB.colorFromFloat(translate ? 0.3F : 1.0F,f,f,f);
        if (translate) {
            float f7 = -p110726.player.getYRot() / 64.0F;
            float f8 = p110726.player.getXRot() / 64.0F;
            bufferbuilder.addVertex(matrix4f, -1.0F, -1.0F, -0.5F).setUv(4.0F + f7, 4.0F + f8).setColor(color);
            bufferbuilder.addVertex(matrix4f, 1.0F, -1.0F, -0.5F).setUv(0.0F + f7, 4.0F + f8).setColor(color);
            bufferbuilder.addVertex(matrix4f, 1.0F, 1.0F, -0.5F).setUv(0.0F + f7, 0.0F + f8).setColor(color);
            bufferbuilder.addVertex(matrix4f, -1.0F, 1.0F, -0.5F).setUv(4.0F + f7, 0.0F + f8).setColor(color);
        } else {
            float min = -0.5F;
            float max = 1.5F;
            bufferbuilder.addVertex(matrix4f, -1.0F, -1.0F, -0.5F).setUv(max, max).setColor(color);
            bufferbuilder.addVertex(matrix4f, 1.0F, -1.0F, -0.5F).setUv(min, max).setColor(color);
            bufferbuilder.addVertex(matrix4f, 1.0F, 1.0F, -0.5F).setUv(min, min).setColor(color);
            bufferbuilder.addVertex(matrix4f, -1.0F, 1.0F, -0.5F).setUv(max, min).setColor(color);

        }
    }

    @Override public void submit(PoseStack pose,SubmitNodeCollector output,int light,net.minecraft.client.renderer.entity.state.EntityRenderState rawState,float yaw,float pitch) {
        var visual = rawState.getRenderData(VISUALS);
        if(visual==null)return;
        var state=(LivingEntityRenderState)rawState;
        // Use the model selected by vanilla submission, including its adult/baby variant.
        var model=getParentModel();
        int overlay=LivingEntityRenderer.getOverlayCoords(state,0);
        if(visual.radiation>0){
            PostEffectRegistry.renderEffectForNextTick(ClientProxy.IRRADIATED_SHADER);
            boolean blue=visual.radiation>=IrradiatedEffect.BLUE_LEVEL;
            float alpha=blue?0.9F:Math.min(visual.radiation*0.33F,1F);
            output.order(1).submitModel(model,state,pose,blue?ACRenderTypes.getBlueRadiationGlow(visual.texture):ACRenderTypes.getRadiationGlow(visual.texture),light,overlay,ColorUtil.packColor(1,1,1,alpha),null,state.outlineColor,null);
        }
        if(visual.bubble!=null)visual.bubble.submit(pose,output,null,state.outlineColor);
        if(visual.darkness>0)output.order(1).submitModel(model,state,pose,RenderTypes.entityTranslucent(visual.texture),0,overlay,ColorUtil.packColor(0,0,0,visual.darkness),null,state.outlineColor,null);
        if(visual.sugar && model instanceof HumanoidModel)output.order(1).submitModel(model,state,pose,RenderTypes.entityCutout(TEXTURE_SUGAR_RUSH),light,overlay,-1,null,state.outlineColor,null);
    }

    /** Captures effect data while entities are available; vanilla models stay in the native model path. */
    @SuppressWarnings({"rawtypes","unchecked"})
    public static void extractNative(LivingEntity living,LivingEntityRenderState state) {
        boolean glow=AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get();
        var radiation=living.getEffect(ACEffectRegistry.IRRADIATED);
        int level=glow && radiation!=null?radiation.getAmplifier()+1:0;
        float darkness=glow && living.isAlive() && living.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE)?DarknessIncarnateEffect.getIntensity(living,state.ageInTicks-living.tickCount,25F):0;
        boolean sugar=living.hasEffect(ACEffectRegistry.SUGAR_RUSH);
        boolean bubbled=living.isAlive() && (living.hasEffect(ACEffectRegistry.BUBBLED) || AlexsCaves.PROXY.hasBubbledEffectVisual(living.getId()));
        if(level==0 && darkness<=0 && !sugar && !bubbled){state.setRenderData(VISUALS,null);return;}
        var renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(living);
        if(!(renderer instanceof LivingEntityRenderer nativeRenderer))return;
        ACGeometrySnapshot bubble=null;
        if(bubbled)try(var capture=new ACGeometrySnapshot.Capture()){
            drawBubble(living,state.ageInTicks-living.tickCount,state.ageInTicks,new PoseStack(),capture,state.lightCoords);
            bubble=capture.freeze();
        }
        state.setRenderData(VISUALS,new NativeVisuals(nativeRenderer.getTextureLocation(state),level,darkness,sugar,bubble));
    }

    /** Authored Citadel models use the same effect geometry during their extraction phase. */
    public static final class Authored<T extends LivingEntity,M extends BasicEntityModel<T>> extends ACRenderLayer<T,M> {
        public Authored(ACRenderLayerParent<T,M> parent){super(parent);}
        @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,T entity,float walk,float speed,float partial,float age,float yaw,float pitch){
            renderVisuals(pose,buffers,light,entity,partial,age,getTextureLocation(entity),false,getParentModel()::renderToBuffer);
        }
    }

    private static void renderVisuals(PoseStack poseStack,MultiBufferSource bufferIn,int packedLightIn,LivingEntity entity,float partialTicks,float ageInTicks,Identifier texture,boolean humanoid,ModelDraw model) {
        if (entity instanceof LivingEntity living) {
            if (living.hasEffect(ACEffectRegistry.IRRADIATED)
                    && AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get()) {
                ACGeometrySnapshot.requestEffect(ClientProxy.IRRADIATED_SHADER);
                int level = living.getEffect(ACEffectRegistry.IRRADIATED).getAmplifier() + 1;
                VertexConsumer ivertexbuilder = bufferIn.getBuffer(level >= IrradiatedEffect.BLUE_LEVEL
                        ? ACRenderTypes.getBlueRadiationGlow(texture)
                        : ACRenderTypes.getRadiationGlow(texture));
                float alpha = level >= IrradiatedEffect.BLUE_LEVEL ? 0.9F : Math.min(level * 0.33F, 1F);
                poseStack.pushPose();
                model.render(poseStack, ivertexbuilder, packedLightIn,
                        ACLivingEntityRenderer.getOverlayCoords(entity, 0), ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha));
                poseStack.popPose();
            }
            // Check both the MobEffect (for local player) and client-side visual tracker (for remote entities)
            if ((living.hasEffect(ACEffectRegistry.BUBBLED) || AlexsCaves.PROXY.hasBubbledEffectVisual(living.getId())) && living.isAlive()) {
                drawBubble(living,partialTicks,ageInTicks,poseStack,bufferIn,packedLightIn);
            }
            if (living.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE)
                    && AlexsCaves.CLIENT_CONFIG.radiationGlowEffect.get() && living.isAlive()) {
                VertexConsumer ivertexbuilder = bufferIn
                        .getBuffer(RenderTypes.entityTranslucent(texture));
                poseStack.pushPose();
                float alpha = DarknessIncarnateEffect.getIntensity(living, partialTicks, 25F);
                model.render(poseStack, ivertexbuilder, 0,
                        ACLivingEntityRenderer.getOverlayCoords(entity, 0), ColorUtil.packColor(0.0F, 0.0F, 0.0F, alpha));
                poseStack.popPose();
            }
            if (living.hasEffect(ACEffectRegistry.SUGAR_RUSH) && humanoid) {
                VertexConsumer ivertexbuilder = bufferIn.getBuffer(RenderTypes.entityCutout(TEXTURE_SUGAR_RUSH));
                model.render(poseStack, ivertexbuilder, packedLightIn,
                        ACLivingEntityRenderer.getOverlayCoords(entity, 0), ColorUtil.packColor(1.0F, 1.0F, 1.0F, 1.0F));
            }
        }
    }

    private static void drawBubble(LivingEntity living,float partialTicks,float ageInTicks,PoseStack poseStack,MultiBufferSource bufferIn,int packedLightIn) {
        poseStack.pushPose();
        try {
                float bodyYaw = Mth.rotLerp(partialTicks, living.yBodyRotO, living.yBodyRot);
                float size = (float) Math.ceil(Math.max(living.getBbHeight(), living.getBbWidth()));
                poseStack.translate(0, 1.4 - size * 0.5F, 0);
                poseStack.mulPose(Axis.YP.rotationDegrees(180 - bodyYaw));
                poseStack.scale(1.1F, 1.1F, 1.1F);
                float waterAnimOffset = (float) (Math.round(ageInTicks * 0.4)) % 16.0F;
                renderBubble(living, partialTicks, poseStack,
                        bufferIn.getBuffer(ACRenderTypes.getBubbledCull(TEXTURE_WATER)), size - 0.1F, packedLightIn,
                        size * 0.5F, size * 0.5F * 0.0625F, -0.0625F * waterAnimOffset, true);
                renderBubble(living, partialTicks, poseStack,
                        bufferIn.getBuffer(ACRenderTypes.getBubbledNoCull(TEXTURE_BUBBLE)), size, packedLightIn, 1, 1,
                        0, false);

        } finally {poseStack.popPose();}
    }

    private static void renderBubble(LivingEntity entity, float partialTicks, PoseStack poseStack,
            VertexConsumer consumer, float size, int packedLight, float textureScaleXZ, float textureScaleY,
            float uvOffset, boolean water) {
        Matrix4f cubeAt = poseStack.last().pose();
        Matrix3f matrix3f = poseStack.last().normal();
        float cubeStart = size * -0.5F;
        float cubeEnd = size * 0.5F;
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeStart, cubeEnd, cubeStart, cubeEnd, cubeEnd,
                cubeEnd, cubeEnd, cubeEnd, textureScaleXZ, textureScaleY, uvOffset, water);
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeStart, cubeEnd, cubeEnd, cubeStart,
                cubeStart, cubeStart, cubeStart, cubeStart, textureScaleXZ, textureScaleY, uvOffset, water);
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeEnd, cubeEnd, cubeEnd, cubeStart, cubeStart,
                cubeEnd, cubeEnd, cubeStart, textureScaleXZ, textureScaleY, uvOffset, water);
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeStart, cubeStart, cubeStart, cubeEnd,
                cubeStart, cubeEnd, cubeEnd, cubeStart, textureScaleXZ, textureScaleY, uvOffset, water);
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeStart, cubeEnd, cubeStart, cubeStart,
                cubeStart, cubeStart, cubeEnd, cubeEnd, textureScaleXZ, textureScaleY, uvOffset, water);
        renderCubeFace(entity, cubeAt, matrix3f, consumer, packedLight, cubeStart, cubeEnd, cubeEnd, cubeEnd, cubeEnd,
                cubeEnd, cubeStart, cubeStart, textureScaleXZ, textureScaleY, uvOffset, water);
    }

    private static void renderCubeFace(LivingEntity entity, Matrix4f matrix4f, Matrix3f matrix3f,
            VertexConsumer vertexConsumer, int packedLightIn, float f1, float f2, float f3, float f4, float f5,
            float f6, float f7, float f8, float textureScaleXZ, float textureScaleY, float uvOffset, boolean water) {
        int overlayCoords = OverlayTexture.NO_OVERLAY;
        int colorR = 255;
        int colorG = 255;
        int colorB = 255;
        int colorA = water ? 200 : 255;
        if (water) {
            int waterColorAt = entity.level().getBiome(entity.blockPosition()).value().getWaterColor();
            colorR = waterColorAt >> 16 & 255;
            colorG = waterColorAt >> 8 & 255;
            colorB = waterColorAt & 255;
        }
        vertexConsumer.addVertex(matrix4f, f1, f3, f5).setColor(colorR, colorG, colorB, colorA)
                .setUv((float) 0, (float) textureScaleY + uvOffset).setOverlay(overlayCoords).setLight(packedLightIn)
                .setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f2, f3, f6).setColor(colorR, colorG, colorB, colorA)
                .setUv((float) textureScaleXZ, (float) textureScaleY + uvOffset).setOverlay(overlayCoords)
                .setLight(packedLightIn).setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f2, f4, f7).setColor(colorR, colorG, colorB, colorA)
                .setUv((float) textureScaleXZ, (float) uvOffset).setOverlay(overlayCoords).setLight(packedLightIn)
                .setNormal(0.0F, -1.0F, 0.0F);
        vertexConsumer.addVertex(matrix4f, f1, f4, f8).setColor(colorR, colorG, colorB, colorA)
                .setUv((float) 0, (float) uvOffset).setOverlay(overlayCoords).setLight(packedLightIn)
                .setNormal(0.0F, -1.0F, 0.0F);
    }
}
