package com.github.alexmodguy.alexscaves.server.entity.util;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Invokes the native server-only item drop API from shared entity logic. */
public final class ACEntitySpawnUtils {
    private ACEntitySpawnUtils() {
    }

    public static ItemEntity spawnAtLocation(Entity entity, ItemLike item) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            return entity.spawnAtLocation(serverLevel, item);
        }
        return null;
    }

    public static ItemEntity spawnAtLocation(Entity entity, ItemStack stack) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            return entity.spawnAtLocation(serverLevel, stack);
        }
        return null;
    }

    public static ItemEntity spawnAtLocation(Entity entity, ItemStack stack, float yOffset) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            return entity.spawnAtLocation(serverLevel, stack, yOffset);
        }
        return null;
    }
}
