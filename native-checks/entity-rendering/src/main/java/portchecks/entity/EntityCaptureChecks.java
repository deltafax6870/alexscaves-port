package portchecks.entity;

import com.github.alexthe666.citadel.client.model.*;
import com.github.alexthe666.citadel.client.model.basic.*;
import com.github.alexmodguy.alexscaves.client.render.state.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Tests production extraction/submission using real native mobs, posed parts and item states. */
@Mod(value="alexscaves_entity_checks",dist=Dist.CLIENT)
public final class EntityCaptureChecks {
    static final AtomicInteger RED=new AtomicInteger(),BLUE=new AtomicInteger(),FROZEN=new AtomicInteger();
    private static final Set<Identifier> PROJECTED_ATLASES=new HashSet<>();
    private boolean requested,spawned,screenshot;
    private volatile boolean captured;
    private volatile Throwable failure;
    private int ticks;
    public EntityCaptureChecks(IEventBus bus){
        bus.addListener((EntityRenderersEvent.RegisterRenderers event)->event.registerEntityRenderer(EntityType.PIG,Renderer::new));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent event)->com.github.alexmodguy.alexscaves.client.render.ACRenderTypes.registerPipelines(event::registerPipeline));
        bus.addListener(ACItemModelProperties::registerTypes);
        bus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.ItemTintSources event)->event.register(ACItemModelColors.TYPE,ACItemModelColors.Source.CODEC));
        ACItemModelColors.register(Items.PAPER,(stack,index,level,owner)->index==1?0xFF335577:-1);
        ACItemModelColors.register(Items.SLIME_BALL,(stack,index,level,owner)->index==0?0xFF44CC88:-1);
        ACItemModelProperties.register(Items.IRON_NUGGET,Identifier.withDefaultNamespace("nugget"),(stack,level,entity,seed)->(stack.getCount()%4)/4F);
        FluidModelChecks.register(bus);
        BlockEntityCaptureChecks.register(bus);
        LevelEffectsCaptureChecks.register();
        NeoForge.EVENT_BUS.addListener(this::tick);
    }
    private void tick(ClientTickEvent.Post event){
        var client=Minecraft.getInstance();if(client.getOverlay()!=null)return;
        if(failure!=null)throw new AssertionError("Entity capture frame failed",failure);
        if(captured){
            try{Files.writeString(Path.of("native-entity-checks.passed"),"Native mobs retained independent posed geometry, colors and held-item states through extraction/submission.\n");}
            catch(java.io.IOException error){throw new RuntimeException(error);}
            System.out.println("Native entity extraction/submission passed; red draws="+RED.get()+", blue draws="+BLUE.get()+", frozen draws after model mutation="+FROZEN.get());client.stop();return;
        }
        if(!requested){
            if(!(client.screen instanceof net.minecraft.client.gui.screens.TitleScreen))return;requested=true;
            if(Boolean.getBoolean("portchecks.quadOnly")){
                try {QuadCaptureChecks.run();Files.writeString(Path.of("native-entity-checks.passed"),"Native quad attribute equivalence and benchmark completed.\n");}
                catch(Exception error){throw new RuntimeException(error);}
                client.stop();return;
            }
            var settings=new net.minecraft.world.level.LevelSettings("Native entity validation",net.minecraft.world.level.GameType.CREATIVE,new net.minecraft.world.level.LevelSettings.DifficultySettings(net.minecraft.world.Difficulty.PEACEFUL,false,false),true,net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
            client.createWorldOpenFlows().createFreshLevel("native-entities-"+System.currentTimeMillis(),settings,new net.minecraft.world.level.levelgen.WorldOptions(12345L,false,false),net.minecraft.world.level.levelgen.presets.WorldPresets::createFlatWorldDimensions,client.screen);return;
        }
        if(client.level==null || client.player==null)return;
        BlockEntityCaptureChecks.tick(client);
        if(!spawned){spawned=true;client.options.hideGui=true;client.player.setYRot(0);client.player.setXRot(15);
            client.getSingleplayerServer().execute(()->{
                var server=client.getSingleplayerServer();var player=server.getPlayerList().getPlayers().getFirst();var level=server.overworld();
                BlockEntityCaptureChecks.spawn(level,player);
                LevelEffectsCaptureChecks.spawn(level,player);
                for(int index=0;index<2;index++){
                    var pig=EntityType.PIG.create(level,EntitySpawnReason.TRIGGERED);if(pig==null)throw new AssertionError("Native pig creation failed");
                    pig.setPos(player.getX()+(index==0?-1.2:1.2),player.getY(),player.getZ()+4);pig.setNoAi(true);
                    pig.setCustomName(net.minecraft.network.chat.Component.literal(index==0?"Capture Red":"Capture Blue"));pig.setCustomNameVisible(true);
                    pig.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(index==0?Items.DIAMOND_SWORD:Items.STICK));level.addFreshEntity(pig);
                }
            });return;
        }
        if(++ticks<160 || screenshot)return;
        var pigs=new ArrayList<Pig>();for(var entity:client.level.entitiesForRendering())if(entity instanceof Pig pig && pig.hasCustomName())pigs.add(pig);
        if(pigs.size()!=2)return;
        if(RED.get()==0 || BLUE.get()==0 || FROZEN.get()==0)throw new AssertionError("Deferred model draws did not preserve per-entity state: "+RED+" / "+BLUE+" / "+FROZEN);
        for(var pig:pigs){
            var renderer=client.getEntityRenderDispatcher().getRenderer(pig);if(!(renderer instanceof Renderer))throw new AssertionError("Native dispatcher did not use the production bridge");
            var state=((Renderer)renderer).createRenderState(pig,0.5F);
            if(state.geometry==null || state.geometry.batches().isEmpty() || state.geometry.items().size()!=2 || state.geometry.blocks().size()!=1 || state.geometry.entities().size()!=1 || state.geometry.entities().getFirst().state().entityType!=EntityType.COW)throw new AssertionError("Model/item commands were not extracted");
        }
        BlockEntityCaptureChecks.verify(client);
        LevelEffectsCaptureChecks.verify();
        FluidModelChecks.verify(client);
        if(PROJECTED_ATLASES.size()!=2)throw new AssertionError("Projected models must bind their actual item and block atlases: "+PROJECTED_ATLASES);
        try {QuadCaptureChecks.run();} catch(Exception error){throw new RuntimeException(error);}
        screenshot=true;Screenshot.takeScreenshot(client.getMainRenderTarget(),image->{try(image){image.writeToFile(Path.of("native-entity-capture.png"));captured=true;}catch(Throwable error){failure=error;}});
    }
    private static net.minecraft.client.renderer.rendertype.RenderType projectedMaterial(Identifier atlas){PROJECTED_ATLASES.add(atlas);return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentCullItemTarget(atlas);}
    private static final class Renderer extends ACMobRenderer<Pig,Model>{
        private net.minecraft.world.entity.animal.cow.Cow carried;
        private ItemStack dagger,peppermint,carriedItem;
        private boolean resourcesChecked;
        @Override public void render(Pig pig,float yaw,float partial,PoseStack pose,net.minecraft.client.renderer.MultiBufferSource buffers,int light){
            super.render(pig,yaw,partial,pose,buffers,light);
            if(dagger==null){
                dagger=new ItemStack(Items.DIAMOND_SWORD);peppermint=new ItemStack(Items.IRON_BLOCK);carriedItem=new ItemStack(Items.GOLDEN_AXE);
                dagger.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,Identifier.parse("alexscaves:desolate_dagger"));
                peppermint.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,Identifier.parse("alexscaves:small_peppermint"));
            }
            if(carried==null){carried=EntityType.COW.create(pig.level(),EntitySpawnReason.TRIGGERED);if(carried==null)throw new AssertionError("Native carried mob creation failed");}
            pose.pushPose();
            try {
                pose.translate(0.55,0,-0.5);pose.scale(0.45F,0.45F,0.45F);
                ACBlockModels.render(net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState(),pose,light,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                pose.translate(-3,0,0);
                ACBlockModels.renderTinted(net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(),pose,buffers,0.2F,1,0.3F,light,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            } finally {pose.popPose();}
            carried.setPos(pig.position());
            var daggerState=ACItemModels.resolveProjection(pig,dagger);var peppermintState=ACItemModels.resolveProjection(pig,peppermint);
            if(!resourcesChecked){
                var daggerMaterial=daggerState.pickParticleMaterial(net.minecraft.util.RandomSource.create(1));
                var peppermintMaterial=peppermintState.pickParticleMaterial(net.minecraft.util.RandomSource.create(1));
                if(daggerMaterial==null || !daggerMaterial.sprite().contents().name().equals(Identifier.parse("alexscaves:item/desolate_dagger")))throw new AssertionError("Authored dagger material was not baked");
                if(peppermintMaterial==null || !peppermintMaterial.sprite().contents().name().equals(Identifier.parse("alexscaves:block/small_peppermint_front")))throw new AssertionError("Authored peppermint material was not baked");
                resourcesChecked=true;
            }
            pose.pushPose();
            try {
                pose.translate(-0.45,0.7,-0.6);pose.scale(0.7F,0.7F,0.7F);
                ACItemModels.project(daggerState,pose,buffers,EntityCaptureChecks::projectedMaterial,1,0.4F,0.4F,0.85F,light,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                pose.translate(1,0,0);pose.scale(0.6F,0.6F,0.6F);
                ACItemModels.project(peppermintState,pose,buffers,EntityCaptureChecks::projectedMaterial,1,1,1,1,light,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                pose.translate(-2,0.3,0);ACItemModels.renderNonLiving(carried,carriedItem,ItemDisplayContext.GROUND,pose,light,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            } finally {pose.popPose();}
            pose.pushPose();
            try {pose.translate(0,1.1,0);pose.scale(0.45F,0.45F,0.45F);ACEntityRenderer.renderNested(carried,yaw,partial,pose,buffers,light);}
            finally {pose.popPose();}
        }
        Renderer(EntityRendererProvider.Context context){super(context,new Model(),0.5F);addLayer(new ACItemInHandLayer<>(this,context.getItemModelResolver()));
        }
        public Identifier getTextureLocation(Pig pig){return Identifier.parse("minecraft:textures/block/white_concrete.png");}
    }
    private static final class Part extends AdvancedModelBox {
        private final Model owner;
        Part(Model owner){super(owner);this.owner=owner;}
        @Override public void renderGeometry(PoseStack.Pose pose,VertexConsumer output,int light,int overlay,int color){
            if(color==0xFFFF3030)RED.incrementAndGet();else if(color==0xFF3060FF)BLUE.incrementAndGet();
            if(color!=owner.tint)FROZEN.incrementAndGet();super.renderGeometry(pose,output,light,overlay,color);
        }
    }
    private static final class Model extends AdvancedEntityModel<Pig> implements ACArmedModel {
        final Part body=new Part(this),hand=new Part(this);int tint;
        Model(){body.setRotationPoint(0,16,0);body.addBox(-6,-4,-4,12,8,8,0,false);hand.setRotationPoint(6,-2,0);hand.addBox(0,-1,-1,4,2,2,0,false);body.addChild(hand);updateDefaultPose();}
        public Iterable<BasicModelPart> parts(){return List.of(body);}
        public Iterable<AdvancedModelBox> getAllParts(){return List.of(body,hand);}
        public void setupAnim(Pig pig,float walk,float speed,float age,float yaw,float pitch){resetToDefaultPose();boolean red=pig.getName().getString().contains("Red");tint=red?0xFFFF3030:0xFF3060FF;body.rotateAngleZ=red?0.18F:-0.18F;hand.rotateAngleX=(float)Math.sin(age*0.08)*0.25F;}
        @Override public void renderToBuffer(PoseStack pose,VertexConsumer output,int light,int overlay,int color){super.renderToBuffer(pose,output,light,overlay,tint);}
        public void translateToHand(HumanoidArm arm,PoseStack pose){body.translateAndRotate(pose);hand.translateAndRotate(pose);}
    }
}
