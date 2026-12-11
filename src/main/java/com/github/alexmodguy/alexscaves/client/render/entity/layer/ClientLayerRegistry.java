package com.github.alexmodguy.alexscaves.client.render.entity.layer;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.google.common.collect.ImmutableList;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.stream.Collectors;

@OnlyIn(Dist.CLIENT)
public class ClientLayerRegistry {

    public static void registerStateModifiers(net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new com.google.common.reflect.TypeToken<net.minecraft.client.renderer.entity.LivingEntityRenderer<LivingEntity,net.minecraft.client.renderer.entity.state.LivingEntityRenderState,?>>() {},ACPotionEffectLayer::extractNative);
    }

    @SubscribeEvent
    @SuppressWarnings({"rawtypes","unchecked"})
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for(var entityType:BuiltInRegistries.ENTITY_TYPE){
            if(entityType!=EntityType.ENDER_DRAGON && DefaultAttributes.hasSupplier(entityType))add(event.getRenderer((EntityType)entityType));
        }
        for(var model:event.getSkins())add(event.getPlayerRenderer(model));
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    private static void add(EntityRenderer renderer){
        if(renderer instanceof com.github.alexmodguy.alexscaves.client.render.state.ACLivingEntityRenderer authored)authored.addLayer(new ACPotionEffectLayer.Authored(authored));
        else if(renderer instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer nativeRenderer)nativeRenderer.addLayer(new ACPotionEffectLayer(nativeRenderer));
    }
}
