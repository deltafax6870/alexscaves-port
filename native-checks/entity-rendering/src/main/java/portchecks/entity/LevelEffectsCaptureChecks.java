package portchecks.entity;

import com.github.alexmodguy.alexscaves.client.render.state.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Real level-state extraction/custom submission, plus native coalesced block-destruction data. */
final class LevelEffectsCaptureChecks {
    private static volatile BlockPos stone;
    private static final AtomicInteger EXTRACTED=new AtomicInteger(),SUBMITTED=new AtomicInteger(),CORROSION=new AtomicInteger();
    static void register(){
        var geometry=new ACLevelGeometry(Identifier.parse("alexscaves_entity_checks:world_geometry"),List.of(LevelEffectsCaptureChecks::extract));
        NeoForge.EVENT_BUS.addListener(geometry::extract);
        NeoForge.EVENT_BUS.addListener(geometry::submit);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,ACBlockBreakingQueue::extract);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,(ExtractLevelRenderStateEvent event)->{
            if(stone==null)return;
            var records=event.getRenderState().blockBreakingRenderStates.stream().filter(state->state.blockPos().equals(stone)).toList();
            if(records.size()!=1 || records.getFirst().progress()!=8)throw new AssertionError("Corrosion was not coalesced to one native maximum-progress record");
            CORROSION.incrementAndGet();
        });
        NeoForge.EVENT_BUS.addListener((SubmitCustomGeometryEvent event)->SUBMITTED.incrementAndGet());
    }
    static void spawn(ServerLevel level,ServerPlayer player){var pos=player.blockPosition().offset(0,0,2);level.setBlockAndUpdate(pos,Blocks.STONE.defaultBlockState());stone=pos;}
    private static void extract(ExtractLevelRenderStateEvent event,PoseStack pose,MultiBufferSource buffers){
        var player=Minecraft.getInstance().player;if(player==null || stone==null)return;
        EXTRACTED.incrementAndGet();ACBlockBreakingQueue.queue(stone,2);ACBlockBreakingQueue.queue(stone,8);
        var pos=player.blockPosition().offset(0,2,6);var camera=event.getCamera().position();
        pose.translate(pos.getX()-camera.x,pos.getY()-camera.y,pos.getZ()-camera.z);pose.scale(0.6F,0.6F,0.6F);
        ACBlockModels.render(Blocks.EMERALD_BLOCK.defaultBlockState(),pose,15728880,OverlayTexture.NO_OVERLAY);
    }
    static void verify(){if(EXTRACTED.get()==0 || SUBMITTED.get()==0 || CORROSION.get()==0)throw new AssertionError("Native level geometry/destruction hooks did not run");System.out.println("Native level effects passed; extracted="+EXTRACTED+", submitted="+SUBMITTED+", coalesced destruction frames="+CORROSION);}
}
