package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.client.Camera;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;

/** Particle geometry submitted through NeoForge's custom particle-group pipeline. */
public interface ACCustomParticleRenderer {
    void submitCustomGeometry(SubmitNodeCollector collector, Camera camera, float partialTick);

    static PoseStack copyPose(PoseStack.Pose pose) {
        PoseStack copy = new PoseStack();
        copy.last().pose().set(pose.pose());
        copy.last().normal().set(pose.normal());
        return copy;
    }
}
