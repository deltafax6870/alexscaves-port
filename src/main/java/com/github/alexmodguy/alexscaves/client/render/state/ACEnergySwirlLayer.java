package com.github.alexmodguy.alexscaves.client.render.state;

import com.github.alexthe666.citadel.client.model.basic.BasicEntityModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

/** Extracts the charged shell at its authored animation pose and scrolling texture offset. */
public abstract class ACEnergySwirlLayer<T extends LivingEntity,M extends BasicEntityModel<T>> extends ACRenderLayer<T,M> {
    protected ACEnergySwirlLayer(ACRenderLayerParent<T,M> parent){super(parent);}
    protected abstract boolean isPowered(T entity);
    protected abstract float xOffset(float age);
    protected abstract Identifier getTextureLocation();
    protected abstract M model();
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,T entity,float walk,float speed,float partial,float age,float yaw,float pitch){
        if(!isPowered(entity))return;
        M shell=model();getParentModel().copyPropertiesTo(shell);
        shell.prepareMobModel(entity,walk,speed,partial);shell.setupAnim(entity,walk,speed,age,yaw,pitch);
        shell.renderToBuffer(pose,buffers.getBuffer(RenderTypes.energySwirl(getTextureLocation(),xOffset(age)%1.0F,age*0.01F%1.0F)),light,OverlayTexture.NO_OVERLAY,0xFF808080);
    }
}
