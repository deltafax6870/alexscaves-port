package com.github.alexmodguy.alexscaves.client.render.state;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.HumanoidArm;
/** Applies the already-extracted authored arm pose before an item state is captured. */
public interface ACArmedModel { void translateToHand(HumanoidArm arm,PoseStack pose); }
