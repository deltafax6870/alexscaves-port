package com.github.alexmodguy.alexscaves.client.particle;


import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.FluidTags;

import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class WaterTremorParticle extends SimpleAnimatedParticle {

    protected WaterTremorParticle(ClientLevel level, double x, double y, double z, SpriteSet set) {
        super(level, x, y, z, set, 0);
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
        this.alpha = 0.8F;
        this.gravity = 0.0F;
        this.quadSize = (float) ((Math.random() * 0.25F + 0.75F) * 0.5F);
        this.lifetime = 20;
        this.setColor(BiomeColors.getAverageWaterColor(level, BlockPos.containing(x, y, z)));
        this.setSpriteFromAge(set);
    }

    public void tick() {
        super.tick();
        BlockPos slightlyAbove = BlockPos.containing(this.x, this.y + 0.1F, this.z);
        BlockPos slightlyBelow = BlockPos.containing(this.x, this.y - 0.1F, this.z);

        if (!isWater(slightlyAbove) && !isWater(slightlyBelow)) {
            this.remove();
        }
    }

    private boolean isWater(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.WATER_CAULDRON)) {
            return true;
        } else if (state.getFluidState().is(FluidTags.WATER)) {
            return true;
        } else {
            return false;
        }
    }


        @Override
    public void extract(QuadParticleRenderState renderState, Camera camera, float partialTick) {
        this.extractRotatedQuad(renderState, camera, Axis.XP.rotationDegrees(90F), partialTick);
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Factory(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new WaterTremorParticle(worldIn, x, y, z, spriteSet);
        }
    }
}
