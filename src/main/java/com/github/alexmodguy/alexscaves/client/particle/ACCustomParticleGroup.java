package com.github.alexmodguy.alexscaves.client.particle;

import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;

/** Owns particles whose geometry is submitted with a native custom render type. */
public final class ACCustomParticleGroup extends ParticleGroup<Particle> {
    public static final ParticleRenderType TYPE = new ParticleRenderType("alexscaves_custom_geometry");

    public ACCustomParticleGroup(ParticleEngine engine) {
        super(engine);
    }

    @Override
    public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTick) {
        List<ACCustomParticleRenderer> renderers = this.getAll().stream()
                .filter(ACCustomParticleRenderer.class::isInstance)
                .map(ACCustomParticleRenderer.class::cast)
                .toList();
        return (SubmitNodeCollector collector, net.minecraft.client.renderer.state.level.CameraRenderState cameraState) -> {
            for (ACCustomParticleRenderer renderer : renderers) {
                renderer.submitCustomGeometry(collector, camera, partialTick);
            }
        };
    }
}
