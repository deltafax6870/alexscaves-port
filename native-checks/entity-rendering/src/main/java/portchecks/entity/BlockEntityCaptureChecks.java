package portchecks.entity;

import com.github.alexmodguy.alexscaves.client.render.state.*;
import com.github.alexthe666.citadel.client.model.*;
import com.github.alexthe666.citadel.client.model.basic.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Real block-entity dispatcher, independent posed parts and a native destruction animation. */
final class BlockEntityCaptureChecks {
    static final AtomicInteger ORANGE=new AtomicInteger(),CYAN=new AtomicInteger(),FROZEN=new AtomicInteger(),BREAKING=new AtomicInteger();
    private static volatile List<BlockPos> positions=List.of();
    private static boolean breakSent;
    static void register(IEventBus bus){bus.addListener((EntityRenderersEvent.RegisterRenderers event)->event.registerBlockEntityRenderer(BlockEntityType.SIGN,context->new Renderer()));}
    static void spawn(ServerLevel level,ServerPlayer player){
        var placed=new ArrayList<BlockPos>();
        for(int offset:new int[]{-2,2}){var pos=player.blockPosition().offset(offset,0,3);level.setBlockAndUpdate(pos,Blocks.OAK_SIGN.defaultBlockState());placed.add(pos);}
        positions=List.copyOf(placed);
    }
    static void tick(Minecraft client){
        if(!breakSent && client.level!=null && positions.size()==2 && positions.stream().allMatch(p->client.level.getBlockEntity(p) instanceof SignBlockEntity)){
            client.level.destroyBlockProgress(90001,positions.getFirst(),3);breakSent=true;
        }
    }
    static void verify(Minecraft client){
        if(ORANGE.get()==0 || CYAN.get()==0 || FROZEN.get()==0 || BREAKING.get()==0)throw new AssertionError("Native block-entity geometry/destruction path missing: "+ORANGE+" / "+CYAN+" / "+FROZEN+" / "+BREAKING);
        for(var pos:positions){
            var sign=(SignBlockEntity)client.level.getBlockEntity(pos);Object renderer=client.getBlockEntityRenderDispatcher().getRenderer(sign);
            if(!(renderer instanceof Renderer typed))throw new AssertionError("Native block-entity dispatcher did not select the production bridge");
            var state=typed.createRenderState();typed.extractRenderState(sign,state,0.5F,net.minecraft.world.phys.Vec3.ZERO,null);
            if(!state.blockPos.equals(pos) || state.geometry==null || state.geometry.batches().isEmpty() || state.geometry.blocks().isEmpty() || state.geometry.items().isEmpty())throw new AssertionError("Block position, geometry or attached native props were not extracted");
        }
        System.out.println("Native block-entity checks passed; orange="+ORANGE+", cyan="+CYAN+", frozen="+FROZEN+", destruction submissions="+BREAKING);
    }
    private static final class Renderer implements ACBlockEntityRenderer<SignBlockEntity>{
        private final Model model=new Model();private ItemStack shield;
        public void render(SignBlockEntity sign,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
            boolean orange=(sign.getBlockPos().getX()&4)==0;model.tint=orange?0xFFFF8800:0xFF00CCFF;model.resetToDefaultPose();model.body.rotateAngleZ=orange?0.17F:-0.17F;
            pose.pushPose();
            try {pose.translate(0.5,1.5,0.5);pose.scale(1,-1,-1);model.renderToBuffer(pose,buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(Identifier.parse("minecraft:textures/block/white_concrete.png"))),light,overlay,model.tint);}
            finally {pose.popPose();}
            pose.pushPose();
            try {pose.translate(0.35,0.9,0.35);pose.scale(0.3F,0.3F,0.3F);ACBlockModels.render(Blocks.GLASS.defaultBlockState(),pose,light,overlay);}
            finally {pose.popPose();}
            if(shield==null)shield=new ItemStack(Items.SHIELD);
            pose.pushPose();
            try {pose.translate(0.5,1.45,0.5);pose.scale(0.45F,0.45F,0.45F);var item=ACItemModels.resolve(sign.getLevel(),shield,ItemDisplayContext.FIXED,0);ACItemModels.capture(item,pose,light,OverlayTexture.NO_OVERLAY);}
            finally {pose.popPose();}
        }
        @Override public void submit(ACBlockEntityRenderState state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
            if(state.breakProgress!=null)BREAKING.incrementAndGet();ACBlockEntityRenderer.super.submit(state,pose,collector,camera);
        }
    }
    private static final class Part extends AdvancedModelBox {
        private final Model model;
        Part(Model model){super(model);this.model=model;}
        @Override public void renderGeometry(PoseStack.Pose pose,VertexConsumer output,int light,int overlay,int color){if(color==0xFFFF8800)ORANGE.incrementAndGet();if(color==0xFF00CCFF)CYAN.incrementAndGet();if(color!=model.tint)FROZEN.incrementAndGet();super.renderGeometry(pose,output,light,overlay,color);}
    }
    private static final class Model extends AdvancedEntityModel<Entity>{
        final Part body=new Part(this);int tint;
        Model(){body.setRotationPoint(0,16,0);body.addBox(-6,-5,-3,12,10,6,0,false);updateDefaultPose();}
        public Iterable<BasicModelPart> parts(){return List.of(body);}
        public Iterable<AdvancedModelBox> getAllParts(){return List.of(body);}
        public void setupAnim(Entity entity,float walk,float speed,float age,float yaw,float pitch){resetToDefaultPose();}
    }
}
