package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.SplashModel;
import com.github.alexmodguy.alexscaves.client.render.ColorUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;

import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class BigSplashParticle extends Particle implements ACCustomParticleRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/splash.png");
    private static final Identifier TEXTURE_OVERLAY = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/particle/splash_overlay.png");
    private final SplashModel model = new SplashModel();
    private float scale;
    private float alpha = 1.0F;
    private final int waterColor;

    protected BigSplashParticle(ClientLevel level, double x, double y, double z, float scale, int lifetime) {
        super(level, x, y, z);
        this.gravity = 0.0F;
        this.lifetime = lifetime;
        this.scale = scale;
        this.waterColor = BiomeColors.getAverageWaterColor(level, BlockPos.containing(x, y, z));
        this.setSize(3.0F, 3.0F);
    }

    public boolean shouldCull() {
        return false;
    }

    public void tick() {
        super.tick();
        int k = this.lifetime - this.age;
        if (k < 5) {
            float f = k / 5F;
            this.alpha = f;
        } else {
            for (int j = 0; j < scale * 2 + 1; j++) {
                Vec3 sputterFrom = new Vec3((level.getRandom().nextFloat() - 0.5F) * 0.1F * scale, -0.25F, (level.getRandom().nextFloat() - 0.5F) * 0.1F * scale).add(this.x, this.y, this.z);
                this.level.addParticle(ACParticleRegistry.BIG_SPLASH_EFFECT.get(), sputterFrom.x, sputterFrom.y, sputterFrom.z, (level.getRandom().nextFloat() - 0.5F) * 0.2F, 0.3F + level.getRandom().nextFloat() * 0.2F, (level.getRandom().nextFloat() - 0.5F) * 0.2F);
            }

        }
    }

    public void remove() {
        super.remove();
    }

    @Override
    public ParticleRenderType getGroup() {
        return ACCustomParticleGroup.TYPE;
    }

    @Override
    public void submitCustomGeometry(SubmitNodeCollector collector, Camera camera, float partialTick) {
        Vec3 cameraPosition = camera.position();
        float x = (float) (Mth.lerp((double) partialTick, this.xo, this.x) - cameraPosition.x());
        float y = (float) (Mth.lerp((double) partialTick, this.yo, this.y) - cameraPosition.y());
        float z = (float) (Mth.lerp((double) partialTick, this.zo, this.z) - cameraPosition.z());
        int lightCoords = this.getLightCoords(partialTick);
        float colorR = (waterColor >> 16 & 255) / 255F;
        float colorG = (waterColor >> 8 & 255) / 255F;
        float colorB = (waterColor & 255) / 255F;
        this.model.setupAnim(null, 0, lifetime, age + partialTick, 0, 0);
        PoseStack poseStack = new PoseStack();
        poseStack.translate(x, y - 0.5F, z);
        poseStack.scale(-scale, -scale, scale);
        int baseColor = ColorUtil.packColor(colorR, colorG, colorB, alpha);
        int overlayColor = ColorUtil.packColor(1.0F, 1.0F, 1.0F, alpha);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TEXTURE),
                (pose, vertices) -> this.model.renderToBuffer(ACCustomParticleRenderer.copyPose(pose), vertices, lightCoords, OverlayTexture.NO_OVERLAY, baseColor));
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TEXTURE_OVERLAY),
                (pose, vertices) -> this.model.renderToBuffer(ACCustomParticleRenderer.copyPose(pose), vertices, lightCoords, OverlayTexture.NO_OVERLAY, overlayColor));
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            if (xSpeed == 0.0) {
                xSpeed = 1.0F;
            }
            int lifetime = 5 + (int) Math.round(ySpeed * 5);
            return new BigSplashParticle(worldIn, x, y, z, (float) Math.max(0.5F, xSpeed), lifetime);
        }
    }
}
