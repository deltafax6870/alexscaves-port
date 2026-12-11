package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public class HazmatArmorItem extends Item {
    public HazmatArmorItem(ACArmorMaterial armorMaterial, ArmorType slot) {
        super(armorMaterial.properties(slot));
    }

    @SuppressWarnings("removal")
    @Override
    public void initializeClient(java.util.function.Consumer<IClientItemExtensions> consumer) {
        consumer.accept((IClientItemExtensions) AlexsCaves.PROXY.getArmorProperties());
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        if (!(entity instanceof Player player) || slot != EquipmentSlot.HEAD
                || !stack.is(ACItemRegistry.HAZMAT_MASK.get())
                || Math.cos(player.tickCount * 0.05F) < 0.9F) {
            return;
        }

        Vec3 eyes = player.getEyePosition();
        if (level.getRandom().nextBoolean()) {
            Vec3 offset = new Vec3(0.25F, -0.3F, 0.25F)
                    .xRot((float) Math.toRadians(-player.getXRot()))
                    .yRot((float) Math.toRadians(-player.getYHeadRot()));
            level.sendParticles(ACParticleRegistry.HAZMAT_BREATHE.get(),
                    eyes.x + offset.x, eyes.y + offset.y, eyes.z + offset.z, 1,
                    (level.getRandom().nextFloat() - 0.5F) * 0.1F,
                    (level.getRandom().nextFloat() - 0.5F) * 0.1F,
                    (level.getRandom().nextFloat() - 0.5F) * 0.1F, 0.0D);
        }
        if (level.getRandom().nextBoolean()) {
            Vec3 offset = new Vec3(-0.25F, -0.3F, 0.25F)
                    .xRot((float) Math.toRadians(-player.getXRot()))
                    .yRot((float) Math.toRadians(-player.getYHeadRot()));
            level.sendParticles(ACParticleRegistry.HAZMAT_BREATHE.get(),
                    eyes.x + offset.x, eyes.y + offset.y, eyes.z + offset.z, 1,
                    (level.getRandom().nextFloat() - 0.5F) * 0.1F,
                    (level.getRandom().nextFloat() - 0.5F) * 0.1F,
                    (level.getRandom().nextFloat() - 0.5F) * 0.1F, 0.0D);
        }
    }

    public static int getWornAmount(LivingEntity entity) {
        int count = 0;
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(ACItemRegistry.HAZMAT_MASK.get())) {
            count++;
        }
        if (entity.getItemBySlot(EquipmentSlot.CHEST).is(ACItemRegistry.HAZMAT_CHESTPLATE.get())) {
            count++;
        }
        if (entity.getItemBySlot(EquipmentSlot.LEGS).is(ACItemRegistry.HAZMAT_LEGGINGS.get())) {
            count++;
        }
        if (entity.getItemBySlot(EquipmentSlot.FEET).is(ACItemRegistry.HAZMAT_BOOTS.get())) {
            count++;
        }
        return count;
    }
}
