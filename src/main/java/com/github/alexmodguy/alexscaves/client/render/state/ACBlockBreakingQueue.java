package com.github.alexmodguy.alexscaves.client.render.state;

import net.minecraft.client.renderer.state.level.BlockBreakingRenderState;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import java.util.*;

/** Coalesces corrosion by position during extraction, then hands it to native block destruction rendering. */
public final class ACBlockBreakingQueue {
    private static final Map<BlockPos,Integer> queued=new HashMap<>();
    private ACBlockBreakingQueue(){}
    public static void queue(BlockPos position,int progress){if(progress>=0 && progress<10)queued.merge(position.immutable(),progress,Math::max);}
    public static void extract(ExtractLevelRenderStateEvent event){
        try {queued.forEach((pos,progress)->event.getRenderState().blockBreakingRenderStates.add(new BlockBreakingRenderState(pos,event.getLevel().getBlockState(pos),progress)));}
        finally {queued.clear();}
    }
}
