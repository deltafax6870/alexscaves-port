package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.EnumMap;
import java.util.Map;

/** Native material data for Alex's Caves equipment on Minecraft 26.1.2. */
public final class ACArmorMaterial {
    private final ArmorMaterial material;
    private final Map<ArmorType, Integer> defense;
    private final int durability;
    private final float toughness;
    private final float knockbackResistance;

    public ACArmorMaterial(String name, int durability, int[] damageReduction, int enchantability, Holder<SoundEvent> sound, float toughness) {
        this(name, durability, damageReduction, enchantability, sound, toughness, 0.0F);
    }

    public ACArmorMaterial(String name, int durability, int[] damageReduction, int enchantability, Holder<SoundEvent> sound, float toughness, float knockbackResistance) {
        this.durability = durability;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.defense = new EnumMap<>(ArmorType.class);
        this.defense.put(ArmorType.HELMET, damageReduction[0]);
        this.defense.put(ArmorType.CHESTPLATE, damageReduction[1]);
        this.defense.put(ArmorType.LEGGINGS, damageReduction[2]);
        this.defense.put(ArmorType.BOOTS, damageReduction[3]);
        this.defense.put(ArmorType.BODY, damageReduction[1]);

        TagKey<Item> repairItems = TagKey.create(
                Registries.ITEM,
                Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "repairs/" + name)
        );
        ResourceKey<EquipmentAsset> asset = ResourceKey.create(
                EquipmentAssets.ROOT_ID,
                Identifier.fromNamespaceAndPath(AlexsCaves.MODID, name)
        );
        this.material = new ArmorMaterial(
                durability,
                Map.copyOf(this.defense),
                enchantability,
                sound,
                toughness,
                knockbackResistance,
                repairItems,
                asset
        );
    }

    public Item.Properties properties(ArmorType type) {
        return new Item.Properties().humanoidArmor(this.material, type);
    }

    public ArmorMaterial material() {
        return this.material;
    }

    public int getDurabilityForType(ArmorType type) {
        return type.getDurability(this.durability);
    }

    public int getDefenseForType(ArmorType type) {
        return this.defense.getOrDefault(type, 0);
    }

    public float getToughness() {
        return this.toughness;
    }

    public float getKnockbackResistance() {
        return this.knockbackResistance;
    }
}
