package com.github.alexmodguy.alexscaves.client.render.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.layered.*;
import com.github.alexmodguy.alexscaves.server.item.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Equippable;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public class ACArmorRenderProperties implements IClientItemExtensions {
    private static final Identifier DARKNESS_ARMOR_GLOW = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/armor/darkness_armor_glow.png");
    private static final Identifier RAINBOUNCE_ARMOR_TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/equipment/humanoid/rainbounce_boots.png");
    private static boolean initialized;
    public static PrimordialArmorModel PRIMORDIAL_ARMOR_MODEL;
    public static HazmatArmorModel HAZMAT_ARMOR_MODEL;
    public static DivingArmorModel DIVING_ARMOR_MODEL;
    public static DarknessArmorModel DARKNESS_ARMOR_MODEL;
    public static RainbounceArmorModel RAINBOUNCE_ARMOR_MODEL;
    public static GingerbreadArmorModel GINGERBREAD_ARMOR_MODEL;

    public static void initializeModels() {
        initialized = true;
        PRIMORDIAL_ARMOR_MODEL = new PrimordialArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.PRIMORDIAL_ARMOR));
        HAZMAT_ARMOR_MODEL = new HazmatArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.HAZMAT_ARMOR));
        DIVING_ARMOR_MODEL = new DivingArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.DIVING_ARMOR));
        DARKNESS_ARMOR_MODEL = new DarknessArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.DARKNESS_ARMOR));
        RAINBOUNCE_ARMOR_MODEL = new RainbounceArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.RAINBOUNCE_ARMOR));
        GINGERBREAD_ARMOR_MODEL = new GingerbreadArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(ACModelLayers.GINGERBREAD_ARMOR));
    }

    @Override
    public Model getHumanoidArmorModel(ItemStack itemStack, EquipmentClientInfo.LayerType layerType, Model original) {
        if (!initialized) {
            initializeModels();
        }
        if (itemStack.getItem() instanceof PrimordialArmorItem) {
            return PRIMORDIAL_ARMOR_MODEL;
        }
        if (itemStack.getItem() instanceof HazmatArmorItem) {
            return HAZMAT_ARMOR_MODEL;
        }
        if (itemStack.getItem() instanceof DivingArmorItem) {
            return DIVING_ARMOR_MODEL;
        }
        if (itemStack.getItem() instanceof DarknessArmorItem) {
            return DARKNESS_ARMOR_MODEL;
        }
        if (itemStack.getItem() instanceof RainbounceBootsItem) {
            return RAINBOUNCE_ARMOR_MODEL;
        }
        if (itemStack.getItem() instanceof GingerbreadArmorItem) {
            return GINGERBREAD_ARMOR_MODEL;
        }
        return original;
    }

    /** Adds the additive passes used by the darkness cloak and rainbounce boots after the equipment layers. */
    public static <S> void renderCustomArmorEffects(ItemStack itemStack, Model<? super S> model, S state, PoseStack poseStack,
                                                     SubmitNodeCollector collector, int outlineColor) {
        Equippable equipment = itemStack.get(DataComponents.EQUIPPABLE);
        if (equipment == null) {
            return;
        }
        if (itemStack.is(ACItemRegistry.HOOD_OF_DARKNESS.get()) || itemStack.is(ACItemRegistry.CLOAK_OF_DARKNESS.get())) {
            collector.order(5).submitModel(model, state, poseStack, RenderTypes.eyes(DARKNESS_ARMOR_GLOW),
                    240, OverlayTexture.NO_OVERLAY, outlineColor, null);
        } else if (itemStack.is(ACItemRegistry.RAINBOUNCE_BOOTS.get())) {
            collector.order(5).submitModel(model, state, poseStack, RenderTypes.eyes(RAINBOUNCE_ARMOR_TEXTURE),
                    240, OverlayTexture.NO_OVERLAY, outlineColor, null);
        }
    }
}
