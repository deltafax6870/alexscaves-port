package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.SubmitNodeCollector;

/** Particle geometry submitted through NeoForge's custom particle-group pipeline. */
public interface ACCustomParticleRenderer {
    void submitCustomGeometry(SubmitNodeCollector collector, Camera camera, float partialTick);
}
