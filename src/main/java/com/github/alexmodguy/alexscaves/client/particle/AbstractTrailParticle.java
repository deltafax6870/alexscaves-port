package com.github.alexmodguy.alexscaves.client.particle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import static net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;

public abstract class AbstractTrailParticle extends Particle implements ACCustomParticleRenderer {

    protected Vec3[] trailPositions = new Vec3[64];
    private int trailPointer = -1;

    protected float trailR = 1.0F;
    protected float trailG = 1.0F;
    protected float trailB = 1.0F;

    protected float trailA = 1.0F;

    public AbstractTrailParticle(ClientLevel world, double x, double y, double z, double xd, double yd, double zd) {
        super(world, x, y, z);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
    }

    public void tick() {
        tickTrail();
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.xd *= 0.99;
        this.yd *= 0.99;
        this.zd *= 0.99;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.move(this.xd, this.yd, this.zd);
            this.yd -= (double) this.gravity;
        }
    }

    public void tickTrail() {

        Vec3 currentPosition = new Vec3(this.x, this.y, this.z);
        if (trailPointer == -1) {
            for (int i = 0; i < trailPositions.length; i++) {
                trailPositions[i] = currentPosition;
            }
        }
        if (++this.trailPointer == this.trailPositions.length) {
            this.trailPointer = 0;
        }
        this.trailPositions[this.trailPointer] = currentPosition;
    }

    @Override
    public void submitCustomGeometry(SubmitNodeCollector collector, Camera camera, float partialTick) {
        if (trailPointer <= -1) {
            return;
        }

        Vec3 cameraPos = camera.position();
        PoseStack poseStack = new PoseStack();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        int lightCoords = getLightCoords(partialTick);
        float zRot = getTrailRot(camera);
        Vec3 topAngleVec = new Vec3(0, getTrailHeight() / 2F, 0).zRot(zRot);
        Vec3 bottomAngleVec = new Vec3(0, getTrailHeight() / -2F, 0).zRot(zRot);
        double x = Mth.lerp((double) partialTick, this.xo, this.x);
        double y = Mth.lerp((double) partialTick, this.yo, this.y);
        double z = Mth.lerp((double) partialTick, this.zo, this.z);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentCullItemTarget(getTrailTexture()), (pose, vertexConsumer) -> {
            int samples = 0;
            Vec3 drawFrom = new Vec3(x, y, z);
            Matrix4f matrix = pose.pose();
            while (samples < sampleCount()) {
                Vec3 sample = getTrailPosition(samples * sampleStep(), partialTick);
                float u1 = samples / (float) sampleCount();
                float u2 = u1 + 1 / (float) sampleCount();
                Vec3 drawTo = sample;
                vertexConsumer.addVertex(matrix, (float) drawFrom.x + (float) bottomAngleVec.x, (float) drawFrom.y + (float) bottomAngleVec.y, (float) drawFrom.z + (float) bottomAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u1, 1F).setOverlay(NO_OVERLAY).setLight(lightCoords).setNormal(0.0F, 1.0F, 0.0F);
                vertexConsumer.addVertex(matrix, (float) drawTo.x + (float) bottomAngleVec.x, (float) drawTo.y + (float) bottomAngleVec.y, (float) drawTo.z + (float) bottomAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u2, 1F).setOverlay(NO_OVERLAY).setLight(lightCoords).setNormal(0.0F, 1.0F, 0.0F);
                vertexConsumer.addVertex(matrix, (float) drawTo.x + (float) topAngleVec.x, (float) drawTo.y + (float) topAngleVec.y, (float) drawTo.z + (float) topAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u2, 0).setOverlay(NO_OVERLAY).setLight(lightCoords).setNormal(0.0F, 1.0F, 0.0F);
                vertexConsumer.addVertex(matrix, (float) drawFrom.x + (float) topAngleVec.x, (float) drawFrom.y + (float) topAngleVec.y, (float) drawFrom.z + (float) topAngleVec.z).setColor(trailR, trailG, trailB, trailA).setUv(u1, 0).setOverlay(NO_OVERLAY).setLight(lightCoords).setNormal(0.0F, 1.0F, 0.0F);
                samples++;
                drawFrom = drawTo;
            }
        });
    }

    public float getTrailRot(Camera camera) {
        return -0.017453292F * camera.getXRot();
    }

    public abstract float getTrailHeight();

    public abstract Identifier getTrailTexture();

    public int sampleCount() {
        return 20;
    }

    public int sampleStep() {
        return 1;
    }


    public Vec3 getTrailPosition(int pointer, float partialTick) {
        if (this.removed) {
            partialTick = 1.0F;
        }
        int i = this.trailPointer - pointer & 63;
        int j = this.trailPointer - pointer - 1 & 63;
        Vec3 d0 = this.trailPositions[j];
        Vec3 d1 = this.trailPositions[i].subtract(d0);
        return d0.add(d1.scale(partialTick));
    }

    @Override
    public ParticleRenderType getGroup() {
        return ACCustomParticleGroup.TYPE;
    }
}
