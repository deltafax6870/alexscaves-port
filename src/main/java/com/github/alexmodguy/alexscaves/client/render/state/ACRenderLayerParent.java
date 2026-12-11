package com.github.alexmodguy.alexscaves.client.render.state;
import com.github.alexthe666.citadel.client.model.basic.BasicEntityModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
public interface ACRenderLayerParent<T extends LivingEntity,M extends BasicEntityModel<T>> {
    M getModel();
    Identifier getTextureLocation(T entity);
}
