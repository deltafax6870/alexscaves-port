package com.github.alexmodguy.alexscaves.server.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Preserves the vanilla non-living entity hit response for entities with no custom damage behavior. */
public abstract class ACBaseEntity extends Entity {
    protected ACBaseEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (this.isInvulnerableToBase(source)) {
            return false;
        }
        this.markHurt();
        return false;
    }
}
