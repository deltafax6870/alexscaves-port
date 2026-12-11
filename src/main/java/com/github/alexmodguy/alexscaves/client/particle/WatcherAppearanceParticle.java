package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.WatcherModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;

import net.minecraft.util.Mth;

public class WatcherAppearanceParticle extends Particle implements ACCustomParticleRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/watcher_appearance.png");
    private final WatcherModel model = new WatcherModel();


    private WatcherAppearanceParticle(ClientLevel lvl, double x, double y, double z) {
        super(lvl, x, y, z);
        this.setSize(12, 12);
        this.gravity = 0.0F;
        this.lifetime = 30;
    }

    @Override
    public ParticleRenderType getGroup() {
        return ACCustomParticleGroup.TYPE;
    }

    @Override
    public void submitCustomGeometry(SubmitNodeCollector collector, Camera camera, float partialTick) {
        float age = this.age + partialTick;
        float progress = (age - 5) / (float) (this.lifetime - 5);
        float initialFlip = Math.min(progress, 0.1F) / 0.1F;
        float alpha = Mth.clamp(1 - progress * progress, 0F, 1F);
        int color = ARGB.colorFromFloat(alpha, 1.0F, 1.0F, 1.0F);

        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(camera.rotation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180F));
        poseStack.translate(0.0D, 0F, -1.2F);
        poseStack.scale(-1, -1, 1);
        poseStack.translate(0.0D, 0.5F, 2 + (1F - initialFlip));
        this.model.positionForParticle(partialTick, age);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TEXTURE),
                (pose, vertices) -> this.model.renderToBuffer(ACCustomParticleRenderer.copyPose(pose), vertices, 240, OverlayTexture.NO_OVERLAY, color));
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new WatcherAppearanceParticle(worldIn, x, y, z);
        }
    }
}
