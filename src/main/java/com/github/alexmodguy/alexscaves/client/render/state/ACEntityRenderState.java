package com.github.alexmodguy.alexscaves.client.render.state;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.Vec3;

/** The native dispatcher owns position/name/leash data; custom visuals are frozen commands. */
public final class ACEntityRenderState extends EntityRenderState {
    public ACGeometrySnapshot geometry;
    public Vec3 customOffset=Vec3.ZERO;
    public float capturedShadowRadius,capturedShadowStrength;
}
