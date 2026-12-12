package com.github.alexmodguy.alexscaves.server.misc;

import net.minecraft.core.UUIDUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.RegistryOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.util.ProblemReporter;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;

import java.util.Optional;
import java.util.UUID;

/** Helpers for reading and writing the mod's native NBT values. */
public final class ACNbtUtils {
    private ACNbtUtils() {
    }

    public static ValueInput createInput(CompoundTag tag, HolderLookup.Provider registries) {
        return TagValueInput.create(ProblemReporter.DISCARDING, registries, tag);
    }

    public static TagValueOutput createOutput(HolderLookup.Provider registries) {
        return TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
    }

    public static CompoundTag readTag(ValueInput input) {
        return input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
    }

    @SuppressWarnings("deprecation")
    public static void writeTag(ValueOutput output, CompoundTag tag) {
        output.store(MapCodec.assumeMapUnsafe(CompoundTag.CODEC), tag);
    }

    public static void writeComponentJson(ValueOutput output, String key, Component component, HolderLookup.Provider registries) {
        String json = ComponentSerialization.CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, registries), component)
                .result()
                .orElseThrow()
                .toString();
        output.putString(key, json);
    }

    public static Optional<Component> readComponentJson(ValueInput input, String key, HolderLookup.Provider registries) {
        return input.getString(key).flatMap(json -> {
            try {
                return ComponentSerialization.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, registries), JsonParser.parseString(json)).result();
            } catch (JsonParseException exception) {
                return Optional.empty();
            }
        });
    }

    public static ItemStack readItemStack(CompoundTag tag, String key, HolderLookup.Provider registries) {
        return createInput(tag, registries)
                .read(key, ItemStack.CODEC)
                .orElse(ItemStack.EMPTY);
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

    public static boolean containsCompound(CompoundTag tag, String key) {
        return tag.get(key) instanceof CompoundTag;
    }

    public static void putUUID(CompoundTag tag, String key, UUID value) {
        tag.putIntArray(key, UUIDUtil.uuidToIntArray(value));
    }

    public static Optional<BlockPos> readBlockPos(CompoundTag tag, String key) {
        return tag.getIntArray(key)
                .filter(encoded -> encoded.length == 3)
                .map(encoded -> new BlockPos(encoded[0], encoded[1], encoded[2]));
    }

    public static void putBlockPos(CompoundTag tag, String key, BlockPos value) {
        tag.putIntArray(key, new int[]{value.getX(), value.getY(), value.getZ()});
    }

    public static ListTag getCompoundListOrEmpty(CompoundTag tag, String key) {
        return getListOfTypeOrEmpty(tag, key, Tag.TAG_COMPOUND);
    }

    public static ListTag getIntArrayListOrEmpty(CompoundTag tag, String key) {
        return getListOfTypeOrEmpty(tag, key, Tag.TAG_INT_ARRAY);
    }

    private static ListTag getListOfTypeOrEmpty(CompoundTag tag, String key, byte elementType) {
        return tag.getList(key)
                .filter(list -> list.stream().allMatch(element -> element.getId() == elementType))
                .orElseGet(ListTag::new);
    }
}
