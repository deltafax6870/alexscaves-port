package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.joml.Quaternionf;

import java.util.function.Consumer;

/** Adapts legacy texture-sheet particles to the native single-quad render pipeline. */
public abstract class ACTextureSheetParticle extends SingleQuadParticle {
    protected ACTextureSheetParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.quadSize = 0.1F;
    }

    protected ACTextureSheetParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites) {
        super(level, x, y, z, xa, ya, za, sprites.first());
        this.quadSize = 0.1F;
    }

    public void pickSprite(SpriteSet sprites) {
        this.setSprite(sprites.get(this.random));
    }

    protected void extractSignal(QuadParticleRenderState renderState, Camera camera, float partialTick, Consumer<Quaternionf> rotation) {
        Quaternionf orientation = new Quaternionf();
        rotation.accept(orientation);
        this.extractRotatedQuad(renderState, camera, orientation, partialTick);
    }
}
