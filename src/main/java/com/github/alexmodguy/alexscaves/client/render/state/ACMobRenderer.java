package com.github.alexmodguy.alexscaves.client.render.state;
import com.github.alexthe666.citadel.client.model.basic.BasicEntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Mob;
/** Native render-state renderer for the mod's authored Citadel mob models. */
public abstract class ACMobRenderer<T extends Mob,M extends BasicEntityModel<T>> extends ACLivingEntityRenderer<T,M> {
    protected ACMobRenderer(EntityRendererProvider.Context context,M model,float shadow){super(context,model,shadow);}
    @Override protected boolean shouldShowName(T entity,double distance){return super.shouldShowName(entity,distance) && (entity.shouldShowName() || entity.hasCustomName() && entity==entityRenderDispatcher.crosshairPickEntity);}
}
