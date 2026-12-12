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
    private static net.minecraft.world.entity.animal.cow.Cow adult,baby;
    private static final AtomicInteger ASSET_CHECKS=new AtomicInteger();
    private static final Set<net.minecraft.resources.Identifier> PREDICATE_MATERIALS=new HashSet<>();
    private static final AtomicInteger STATIC_MODELS=new AtomicInteger();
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
        if(adult==null){
            adult=net.minecraft.world.entity.EntityType.COW.create(event.getLevel(),net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            baby=net.minecraft.world.entity.EntityType.COW.create(event.getLevel(),net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if(adult==null || baby==null)throw new AssertionError("Native preview cow creation failed");baby.setBaby(true);
        }
        var adultBody=ACStaticLivingModels.extract(adult,0.5F);var babyBody=ACStaticLivingModels.extract(baby,0.5F);
        if(adultBody==null || babyBody==null || adultBody.model()==babyBody.model())throw new AssertionError("Native age-specific body meshes were not selected");
        if(((net.minecraft.client.renderer.entity.state.LivingEntityRenderState)adultBody.state()).isBaby || !((net.minecraft.client.renderer.entity.state.LivingEntityRenderState)babyBody.state()).isBaby)throw new AssertionError("Native preview age state changed");
        pose.pushPose();
        try {pose.translate(-1.8,1.3,0);pose.scale(0.6F,-0.6F,0.6F);adultBody.render(pose,buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(adultBody.texture())),15728880,OverlayTexture.NO_OVERLAY,0xFF804040);}
        finally {pose.popPose();}
        pose.pushPose();
        try {pose.translate(1.8,1.3,0);pose.scale(0.6F,-0.6F,0.6F);babyBody.render(pose,buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(babyBody.texture())),15728880,OverlayTexture.NO_OVERLAY,0xFF804040);}
        finally {pose.popPose();}
        STATIC_MODELS.incrementAndGet();
        for(var entry:Map.of("uranium_rod","alexscaves:block/uranium_rod","abyssal_altar","alexscaves:block/abyssal_altar_0").entrySet()){
            var checked=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK);checked.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,Identifier.parse("alexscaves:"+entry.getKey()));
            var baked=ACItemModels.resolve(event.getLevel(),checked,net.minecraft.world.item.ItemDisplayContext.FIXED,0);var particle=baked.pickParticleMaterial(net.minecraft.util.RandomSource.create(1));
            if(particle==null || !particle.sprite().contents().name().equals(Identifier.parse(entry.getValue())))throw new AssertionError("Model fell back instead of baking: "+entry.getKey());
        }
        for(var tintCase:java.util.List.of(new Object[]{net.minecraft.world.item.Items.PAPER,"cave_tablet",new int[]{-1,0xFF335577}},new Object[]{net.minecraft.world.item.Items.SLIME_BALL,"jelly_bean",new int[]{0xFF44CC88,-1}})){
            var tinted=new net.minecraft.world.item.ItemStack((net.minecraft.world.item.Item)tintCase[0]);tinted.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,Identifier.parse("alexscaves:"+tintCase[1]));
            var tintState=ACItemModels.resolve(event.getLevel(),tinted,net.minecraft.world.item.ItemDisplayContext.FIXED,0);int[] expected=(int[])tintCase[2];var called=new boolean[1];
            tintState.submit(new PoseStack(),new net.minecraft.client.renderer.SubmitNodeStorage(){
                @Override public void submitItem(PoseStack p,net.minecraft.world.item.ItemDisplayContext context,int light,int overlay,int outline,int[] values,java.util.List<net.minecraft.client.resources.model.geometry.BakedQuad> quads,net.minecraft.client.renderer.item.ItemStackRenderState.FoilType foil){if(!java.util.Arrays.equals(expected,values))throw new AssertionError("Authored tint-layer mapping changed for "+tintCase[1]);called[0]=true;}
            },15728880,OverlayTexture.NO_OVERLAY,0);
            if(!called[0])throw new AssertionError("Tinted native model did not submit");
        }
        var egg=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EGG);egg.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,Identifier.parse("alexscaves:spawn_egg_nucleeper"));
        egg.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,new net.minecraft.world.item.component.CustomModelData(List.of(),List.of(),List.of(),List.of(0x112233,0x667788)));
        var eggState=ACItemModels.resolve(event.getLevel(),egg,net.minecraft.world.item.ItemDisplayContext.FIXED,0);var verified=new boolean[1];
        eggState.submit(new PoseStack(),new net.minecraft.client.renderer.SubmitNodeStorage(){
            @Override public void submitItem(PoseStack p,net.minecraft.world.item.ItemDisplayContext context,int light,int overlay,int outline,int[] tints,java.util.List<net.minecraft.client.resources.model.geometry.BakedQuad> quads,net.minecraft.client.renderer.item.ItemStackRenderState.FoilType foil){
                if(tints.length!=2 || (tints[0]&0xFFFFFF)!=0x112233 || (tints[1]&0xFFFFFF)!=0x667788 || quads.isEmpty())throw new AssertionError("Native egg color components or geometry were not preserved");verified[0]=true;
            }
        },15728880,OverlayTexture.NO_OVERLAY,0);
        if(!verified[0])throw new AssertionError("Native spawn egg definition did not resolve");
        pose.pushPose();try {pose.translate(-3.8,1.5,0);pose.scale(0.9F,0.9F,0.9F);ACItemModels.capture(eggState,pose,15728880,OverlayTexture.NO_OVERLAY);}finally{pose.popPose();}
        ASSET_CHECKS.incrementAndGet();
        for(int count=1;count<=4;count++){
            var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_NUGGET,count);
            stack.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,Identifier.parse("alexscaves:dinosaur_nugget"));
            var state=ACItemModels.resolve(event.getLevel(),stack,net.minecraft.world.item.ItemDisplayContext.FIXED,0);
            var material=state.pickParticleMaterial(net.minecraft.util.RandomSource.create(1));
            var expected=Identifier.parse("alexscaves:item/dinosaur_nugget_"+(count%4));
            if(material==null || !material.sprite().contents().name().equals(expected))throw new AssertionError("Native predicate selected the wrong authored variant for count "+count);
            PREDICATE_MATERIALS.add(material.sprite().contents().name());
            pose.pushPose();
            try {pose.translate(-2.5+count,2.3,0);pose.scale(0.65F,0.65F,0.65F);ACItemModels.capture(state,pose,15728880,OverlayTexture.NO_OVERLAY);}
            finally {pose.popPose();}
        }
    }
    static void verify(){if(EXTRACTED.get()==0 || SUBMITTED.get()==0 || CORROSION.get()==0 || STATIC_MODELS.get()==0 || PREDICATE_MATERIALS.size()!=4 || ASSET_CHECKS.get()==0)throw new AssertionError("Native level geometry/destruction hooks did not run");System.out.println("Native level effects passed; extracted="+EXTRACTED+", submitted="+SUBMITTED+", coalesced destruction frames="+CORROSION+", age-specific previews="+STATIC_MODELS+", predicate variants="+PREDICATE_MATERIALS.size()+", asset/color checks="+ASSET_CHECKS);}
}
