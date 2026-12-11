package com.github.alexmodguy.alexscaves.mixin.client;

import com.github.alexmodguy.alexscaves.client.render.item.ACArmorRenderProperties;
import com.github.alexmodguy.alexscaves.server.item.CustomArmorPostRender;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EquipmentLayerRenderer.class)
public abstract class HumanoidArmorLayerMixin {
    @Inject(
            method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
            at = @At("TAIL")
    )
    private <S> void alexscaves$renderArmorEffects(EquipmentClientInfo.LayerType layerType,
                                                   ResourceKey<EquipmentAsset> equipmentAssetId,
                                                   Model<? super S> model,
                                                   S state,
                                                   ItemStack itemStack,
                                                   PoseStack poseStack,
                                                   SubmitNodeCollector submitNodeCollector,
                                                   int lightCoords,
                                                   Identifier playerTextureOverride,
                                                   int outlineColor,
                                                   int order,
                                                   CallbackInfo callbackInfo) {
        if (itemStack.getItem() instanceof CustomArmorPostRender) {
            ACArmorRenderProperties.renderCustomArmorEffects(itemStack, model, state, poseStack, submitNodeCollector, outlineColor);
        }
    }
}
