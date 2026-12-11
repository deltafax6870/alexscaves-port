package com.github.alexmodguy.alexscaves.server.misc;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.mojang.serialization.MapCodec;

import java.util.UUID;

/** Helpers for reading and writing the mod's native NBT values. */
public final class ACNbtUtils {
    private ACNbtUtils() {
    }

    public static CompoundTag readTag(ValueInput input) {
        return input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
    }

    @SuppressWarnings("deprecation")
    public static void writeTag(ValueOutput output, CompoundTag tag) {
        output.store(MapCodec.assumeMapUnsafe(CompoundTag.CODEC), tag);
    }

    public static UUID getUUID(CompoundTag tag, String key) {
        int[] encoded = tag.getIntArray(key).orElseGet(() -> new int[0]);
        if (encoded.length != 4) {
            throw new IllegalArgumentException("Could not read UUID. Expected int-array of length 4, got " + encoded.length + ".");
        }
        return UUIDUtil.uuidFromIntArray(encoded);
    }

    public static boolean hasUUID(CompoundTag tag, String key) {
        return tag.getIntArray(key).filter(encoded -> encoded.length == 4).isPresent();
    }

    public static void putUUID(CompoundTag tag, String key, UUID value) {
        tag.putIntArray(key, UUIDUtil.uuidToIntArray(value));
    }
}
