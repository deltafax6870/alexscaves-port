package com.github.alexmodguy.alexscaves.server.entity.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class MovingBlockData {

    private BlockState state;
    private VoxelShape shape;
    private BlockPos offset;
    @Nullable
    public CompoundTag blockData;

    public MovingBlockData(BlockState state, VoxelShape shape, BlockPos offset, @Nullable CompoundTag blockData) {
        this.state = state;
        this.shape = shape;
        this.offset = offset;
        this.blockData = blockData;
    }

    public MovingBlockData(Level level, CompoundTag tag) {
        this(NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), tag.getCompound("BlockState").orElseGet(CompoundTag::new)), getShapeFromTag(tag.getCompound("VoxelShape").orElseGet(CompoundTag::new)), new BlockPos(tag.getInt("OffsetX").orElse(0), tag.getInt("OffsetY").orElse(0), tag.getInt("OffsetZ").orElse(0)), tag.contains("BlockData") ? tag.getCompound("BlockData").orElseGet(CompoundTag::new) : null);
    }

    public BlockState getState() {
        return state;
    }

    public void setState(BlockState state) {
        this.state = state;
    }

    public VoxelShape getShape() {
        return shape;
    }

    public void setShape(VoxelShape shape) {
        this.shape = shape;
    }

    public BlockPos getOffset() {
        return offset;
    }

    public void setOffset(BlockPos offset) {
        this.offset = offset;
    }

    @Nullable
    public CompoundTag getBlockData() {
        return blockData;
    }

    public void setBlockData(@Nullable CompoundTag blockData) {
        this.blockData = blockData;
    }

    public CompoundTag toTag() {
        CompoundTag data = new CompoundTag();
        data.put("BlockState", NbtUtils.writeBlockState(state));
        data.put("VoxelShape", getShapeTag());
        data.putInt("OffsetX", offset.getX());
        data.putInt("OffsetY", offset.getY());
        data.putInt("OffsetZ", offset.getZ());
        if (blockData != null) {
            data.put("BlockData", blockData);
        }
        return data;
    }

    private CompoundTag getShapeTag() {
        CompoundTag data = new CompoundTag();
        ListTag listTag = new ListTag();
        for (AABB shapeAABB : shape.toAabbs()) {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("BoxMinX", shapeAABB.minX);
            tag.putDouble("BoxMinY", shapeAABB.minY);
            tag.putDouble("BoxMinZ", shapeAABB.minZ);
            tag.putDouble("BoxMaxX", shapeAABB.maxX);
            tag.putDouble("BoxMaxY", shapeAABB.maxY);
            tag.putDouble("BoxMaxZ", shapeAABB.maxZ);
            listTag.add(tag);
        }
        data.put("AABBs", listTag);
        return data;
    }

    private static VoxelShape getShapeFromTag(CompoundTag data) {
        VoxelShape shape = Shapes.empty();
        if (data.contains("AABBs")) {
            ListTag listtag = data.getList("AABBs", 10);
            for (int i = 0; i < listtag.size(); ++i) {
                CompoundTag innerTag = listtag.getCompound(i).orElseGet(CompoundTag::new);
                AABB aabb = new AABB(innerTag.getDouble("BoxMinX").orElse(0.0D), innerTag.getDouble("BoxMinY").orElse(0.0D), innerTag.getDouble("BoxMinZ").orElse(0.0D), innerTag.getDouble("BoxMaxX").orElse(0.0D), innerTag.getDouble("BoxMaxY").orElse(0.0D), innerTag.getDouble("BoxMaxZ").orElse(0.0D));
                shape = Shapes.join(shape, Shapes.create(aabb), BooleanOp.OR);
            }
        }
        return shape;
    }

}
