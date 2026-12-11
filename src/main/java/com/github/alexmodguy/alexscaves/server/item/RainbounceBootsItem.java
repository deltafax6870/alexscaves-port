package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public class RainbounceBootsItem extends Item implements CustomArmorPostRender {
    public RainbounceBootsItem(ACArmorMaterial armorMaterial) {
        super(armorMaterial.properties(ArmorType.BOOTS));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<IClientItemExtensions> consumer) {
        consumer.accept((IClientItemExtensions) AlexsCaves.PROXY.getArmorProperties());
    }

    public static void onEntityLand(LivingEntity living, Vec3 movement) {
        float fallSpeed = (float) Math.abs(movement.y);
        float bounceMultiplier = fallSpeed > 0.42F ? 1.05F : 0.7F;
        if (!living.isSuppressingBounce() && fallSpeed > 0.2F && movement.y < 0.0D) {
            BlockState blockState = living.level().getBlockState(living.getOnPosLegacy());
            double bounce = Math.abs(movement.y) * bounceMultiplier;
            if (blockState.is(ACTagRegistry.REDUCE_RAINBOUNCE_BOOTS_EFFECT_ON)) {
                bounce *= 0.15F;
            }
            float horizontalInertia = living.hasEffect(ACEffectRegistry.SUGAR_RUSH) ? 1.2F : 1.9F;
            living.setDeltaMovement(living.getDeltaMovement().multiply(horizontalInertia, 1.0F, horizontalInertia).add(0.0D, bounce, 0.0D));
            living.fallDistance = 0.0F;
            living.playSound(ACSoundRegistry.RAINBOUNCE_BOOTS_BOUNCE.get());
            living.level().addParticle(ACParticleRegistry.PLAYER_RAINBOW.get(), living.xo, living.yo, living.zo, living.getId(), 0, 0);
            for (int i = 0; i < 3 + living.getRandom().nextInt(3); i++) {
                living.level().addParticle(ParticleTypes.CLOUD, living.getRandomX(0.8F), living.getY() + 0.3F + living.getRandom().nextFloat() * 0.2F, living.getRandomZ(0.8F), 0.0D, 0.0D, 0.0D);
            }
        }
    }
}
