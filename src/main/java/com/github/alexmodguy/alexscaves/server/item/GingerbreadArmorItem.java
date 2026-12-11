package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DataComponents;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class GingerbreadArmorItem extends Item {
    private static final double MIN_SPEED_BOOST = 0.1D;
    private static final double MAX_SPEED_BOOST = 1.0D;
    private final Map<Integer, ItemAttributeModifiers> durabilityAttributes = new HashMap<>();
    private final ItemAttributeModifiers defaultItemAttributes;
    private final ACArmorMaterial armorMaterial;
    private final ArmorType armorType;

    public GingerbreadArmorItem(ACArmorMaterial armorMaterial, ArmorType armorType) {
        super(armorMaterial.properties(armorType).attributes(createAttributes(armorMaterial, armorType, MIN_SPEED_BOOST)));
        this.armorMaterial = armorMaterial;
        this.armorType = armorType;
        this.defaultItemAttributes = createAttributes(armorMaterial, armorType, MIN_SPEED_BOOST);
    }

    private static ItemAttributeModifiers createAttributes(ACArmorMaterial armorMaterial, ArmorType armorType, double speedBoost) {
        Identifier id = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "armor_gingerbread_" + armorType.getName());
        EquipmentSlotGroup slotGroup = EquipmentSlotGroup.bySlot(armorType.getSlot());
        return ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, armorMaterial.getDefenseForType(armorType), AttributeModifier.Operation.ADD_VALUE), slotGroup)
                .add(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, speedBoost, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slotGroup)
                .build();
    }

    private ItemAttributeModifiers getDurabilityAttributes(int damage, int maxDamage) {
        return this.durabilityAttributes.computeIfAbsent(damage, value -> {
            double damagedFraction = value / (double) maxDamage;
            double speed = MIN_SPEED_BOOST + (MAX_SPEED_BOOST - MIN_SPEED_BOOST) * damagedFraction;
            Identifier id = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "armor_gingerbread_" + armorType.getName() + "_durability_" + value);
            EquipmentSlotGroup slotGroup = EquipmentSlotGroup.bySlot(armorType.getSlot());
            return ItemAttributeModifiers.builder()
                    .add(Attributes.ARMOR, new AttributeModifier(id, armorMaterial.getDefenseForType(armorType), AttributeModifier.Operation.ADD_VALUE), slotGroup)
                    .add(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slotGroup)
                    .build();
        });
    }

    @Override
    public void initializeClient(java.util.function.Consumer<IClientItemExtensions> consumer) {
        consumer.accept((IClientItemExtensions) AlexsCaves.PROXY.getArmorProperties());
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        if (slot != armorType.getSlot()) {
            return;
        }
        ItemAttributeModifiers desired = stack.getDamageValue() > 0
                ? getDurabilityAttributes(stack.getDamageValue(), stack.getMaxDamage())
                : defaultItemAttributes;
        if (!Objects.equals(desired, stack.get(DataComponents.ATTRIBUTE_MODIFIERS))) {
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, desired);
        }
    }
}
