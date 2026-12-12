package com.github.alexmodguy.alexscaves.server.entity.item;

import com.github.alexmodguy.alexscaves.server.entity.ACBaseEntity;
import com.github.alexmodguy.alexscaves.server.misc.ACNbtUtils;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FloaterEntity extends ACBaseEntity {

    public int timeOutOfWater = 0;

    public FloaterEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    public void tick() {
        super.tick();
        if (!this.isNoGravity()) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.04D, 0.0D));
        }
        if (this.wasEyeInWater) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0D, 0.2D, 0.0D));
            if (this.level().isClientSide()) {
                Vec3 center = this.position();
                this.level().addParticle(ParticleTypes.CURRENT_DOWN, center.x, center.y, center.z, 0, 0, 0);
            }
        } else if (!level().isClientSide() && timeOutOfWater++ > 5) {
            this.level().broadcastEntityEvent(this, (byte) 3);
            this.discard();
        }
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));

    }

    public void handleEntityEvent(byte message) {
        if (message == 3) {
            for (int i = 0; i < 10 + random.nextInt(4); ++i) {
                this.level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, new net.minecraft.world.item.ItemStackTemplate(ACItemRegistry.FLOATER.get())), this.getRandomX(1.0D), this.getRandomY(), this.getRandomZ(1.0D), ((double) this.random.nextFloat() - 0.5D) * 0.3D, ((double) this.random.nextFloat() - 0.5D) * 0.3D, ((double) this.random.nextFloat() - 0.5D) * 0.3D);
            }
        } else {
            super.handleEntityEvent(message);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        CompoundTag legacyTag = ACNbtUtils.readTag(input);
        readLegacyCompoundData(legacyTag);
    }
    private void readLegacyCompoundData(CompoundTag compoundTag) {

    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        CompoundTag legacyTag = new CompoundTag();
        writeLegacyCompoundData(legacyTag);
        ACNbtUtils.writeTag(output, legacyTag);
    }
    private void writeLegacyCompoundData(CompoundTag compoundTag) {

    }

    public boolean isPickable() {
        return !this.isRemoved();
    }

    public boolean shouldBeSaved() {
        return !this.isRemoved();
    }

    public boolean isAttackable() {
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ACItemRegistry.FLOATER.get());
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, net.minecraft.world.phys.Vec3 hitPos) {
        if (!this.level().isClientSide()) {
            return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
        } else {
            return InteractionResult.SUCCESS;
        }
    }

    public void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (this.isPassengerOfSameVehicle(passenger) && passenger instanceof LivingEntity living && !this.touchingUnloadedChunk()) {
            double d0 = this.getY() + 0.7F;
            moveFunction.accept(passenger, this.getX(), d0, this.getZ());
            passenger.fallDistance = 0.0F;
        } else {
            super.positionRider(passenger, moveFunction);
        }
    }

    public boolean causeFallDamage(float f, float f1, DamageSource damageSource) {
        return false;
    }
}
