package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.message.ArmorKeyMessage;
import com.github.alexmodguy.alexscaves.server.message.UpdateItemTagMessage;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.potion.DarknessIncarnateEffect;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public class DarknessArmorItem extends Item implements CustomArmorPostRender, KeybindUsingArmor, UpdatesStackTags {
    public DarknessArmorItem(ACArmorMaterial armorMaterial, ArmorType slot) {
        super(armorMaterial.properties(slot).rarity(ACItemRegistry.getRarityDemonic()));
    }

    private static boolean canChargeUp(LivingEntity entity, boolean creative) {
        return (!DarknessIncarnateEffect.isInLight(entity, 11)
                || creative && entity instanceof Player player && player.isCreative())
                && entity.getItemBySlot(EquipmentSlot.HEAD).is(ACItemRegistry.HOOD_OF_DARKNESS.get())
                && !entity.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE);
    }

    public static boolean canChargeUp(ItemStack itemStack) {
        CustomData customData = itemStack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return true;
        }
        return customData.copyTag().getBoolean("CanCharge").orElse(false);
    }

    public static boolean hasMeter(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).is(ACItemRegistry.CLOAK_OF_DARKNESS.get())
                && player.getItemBySlot(EquipmentSlot.HEAD).is(ACItemRegistry.HOOD_OF_DARKNESS.get())
                && !player.hasEffect(ACEffectRegistry.DARKNESS_INCARNATE);
    }

    public static float getMeterProgress(ItemStack cloak) {
        CustomData customData = cloak.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return 0.0F;
        }
        return customData.copyTag().getInt("CloakCharge").orElse(0) / (float) AlexsCaves.COMMON_CONFIG.darknessCloakChargeTime.get();
    }

    @SuppressWarnings("removal")
    @Override
    public void initializeClient(java.util.function.Consumer<IClientItemExtensions> consumer) {
        consumer.accept((IClientItemExtensions) AlexsCaves.PROXY.getArmorProperties());
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        if (!stack.is(ACItemRegistry.CLOAK_OF_DARKNESS.get()) || slot != EquipmentSlot.CHEST
                || !(entity instanceof LivingEntity living)) {
            return;
        }

        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        boolean modified = false;
        int charge = tag.getInt("CloakCharge").orElse(0);
        if (charge < AlexsCaves.COMMON_CONFIG.darknessCloakChargeTime.get() && canChargeUp(stack)) {
            tag.putInt("CloakCharge", charge + 1);
            modified = true;
        }
        long lastLightTimestamp = tag.getLong("LastLightTimestamp").orElse(0L);
        if (lastLightTimestamp <= 0 || level.getGameTime() - lastLightTimestamp > 10) {
            tag.putLong("LastLightTimestamp", level.getGameTime());
            tag.putBoolean("CanCharge", canChargeUp(living, true));
            modified = true;
        }
        if (entity instanceof Player player && tag.getLong("LastEquipMessageTime").orElse(0L) <= 0) {
            tag.putLong("LastEquipMessageTime", level.getGameTime());
            player.displayClientMessage(Component.translatable("item.alexscaves.cloak_of_darkness.equip"), true);
            modified = true;
        }
        if (modified) {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            if (entity instanceof ServerPlayer player) {
                AlexsCaves.sendNonLocal(new UpdateItemTagMessage(player.getId(), stack), player);
            }
        }
    }

    public static void clientTick(Player player) {
        ItemStack cloak = player.getItemBySlot(EquipmentSlot.CHEST);
        if (cloak.is(ACItemRegistry.CLOAK_OF_DARKNESS.get())
                && getMeterProgress(cloak) >= 1.0F
                && AlexsCaves.PROXY.isKeyDown(2)) {
            AlexsCaves.sendMSGToServer(new ArmorKeyMessage(EquipmentSlot.CHEST.ordinal(), player.getId(), 2));
            if (cloak.getItem() instanceof DarknessArmorItem armorItem) {
                armorItem.onKeyPacket(player, cloak, 2);
            }
        }
    }

    @Override
    public void onKeyPacket(Entity wearer, ItemStack itemStack, int key) {
        if (wearer instanceof LivingEntity living && canChargeUp(living, false)) {
            CompoundTag tag = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            tag.putInt("CloakCharge", 0);
            itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            living.addEffect(new MobEffectInstance(ACEffectRegistry.DARKNESS_INCARNATE,
                    AlexsCaves.COMMON_CONFIG.darknessCloakFlightTime.get(), 0, false, false, false));
        } else if (wearer instanceof Player player && !wearer.level().isClientSide()) {
            player.displayClientMessage(Component.translatable("item.alexscaves.cloak_of_darkness.requires_darkness"), true);
        }
    }
}
