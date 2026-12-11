package com.github.alexmodguy.alexscaves.client.particle;

import com.github.alexthe666.citadel.client.render.LightningRender;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Particle geometry submitted through NeoForge's custom particle-group pipeline. */
public interface ACCustomParticleRenderer {
    void submitCustomGeometry(SubmitNodeCollector collector, Camera camera, float partialTick);

    static PoseStack copyPose(PoseStack.Pose pose) {
        PoseStack copy = new PoseStack();
        copy.last().pose().set(pose.pose());
        copy.last().normal().set(pose.normal());
        return copy;
    }

    static void submitLightning(SubmitNodeCollector collector, LightningRender lightning, PoseStack poseStack, float partialTick) {
        collector.submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, vertices) -> {
            MultiBufferSource buffers = renderType -> vertices;
            lightning.render(partialTick, copyPose(pose), buffers);
        });
    }
}
