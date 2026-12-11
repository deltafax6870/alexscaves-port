package com.github.alexmodguy.alexscaves.client.render.state;
import com.github.alexthe666.citadel.client.model.basic.BasicEntityModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
/** Layer animation executes during extraction; its model parts become frozen geometry commands. */
public abstract class ACRenderLayer<T extends LivingEntity,M extends BasicEntityModel<T>> {
    private final ACRenderLayerParent<T,M> parent;
    protected ACRenderLayer(ACRenderLayerParent<T,M> parent){this.parent=parent;}
    public M getParentModel(){return parent.getModel();}
    public Identifier getTextureLocation(T entity){return parent.getTextureLocation(entity);}
    public abstract void render(PoseStack pose,MultiBufferSource buffers,int light,T entity,float walk,float speed,float partial,float age,float yaw,float pitch);
}
