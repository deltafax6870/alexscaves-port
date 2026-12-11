package portchecks.render;

import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.github.alexmodguy.alexscaves.client.render.ACInternalShaders;
import com.github.alexthe666.citadel.client.shader.PostEffectRegistry;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11C;
import java.nio.file.*;
import java.util.*;

/** Exercises the actual production shader helpers and native driver; it is never a production mod. */
@Mod(value="alexscaves_render_checks", dist=Dist.CLIENT)
public final class NativeRenderPipelineChecks {
    private static final int SIZE=512, COLUMNS=6, ROWS=5;
    private static final boolean POST=Boolean.getBoolean("alexscaves.renderProbe.post");
    private static final List<Identifier> EFFECTS=List.of(ACInternalShaders.IRRADIATED_POST,ACInternalShaders.HOLOGRAM_POST,ACInternalShaders.PURPLE_WITCH_POST);
    private boolean requested, submitted, done, postSubmitted;
    private final java.util.concurrent.atomic.AtomicInteger postCaptured=new java.util.concurrent.atomic.AtomicInteger();
    private int ticks;
    private volatile boolean captured;
    private volatile Throwable captureFailure;
    private TextureTarget target;
    private ProjectionMatrixBuffer projection;

    public NativeRenderPipelineChecks(IEventBus bus) {
        bus.addListener((RegisterRenderPipelinesEvent event)->ACRenderTypes.registerPipelines(event::registerPipeline));
        NeoForge.EVENT_BUS.addListener(this::tick);
        if(POST)EFFECTS.forEach(PostEffectRegistry::registerEffect);
    }
    private void tick(ClientTickEvent.Post event) {
        var client=Minecraft.getInstance();
        if(done || client.getOverlay()!=null)return;
        if(captureFailure!=null)throw new AssertionError("Native shader frame failed",captureFailure);
        if(captured && POST && !postSubmitted) { postSubmitted=true;drawPost();return; }
        if(captured && (!POST || postCaptured.get()==3)) {
            if(Boolean.getBoolean("alexscaves.renderProbe.cache"))RenderSetupCacheChecks.run();
            try {Files.writeString(Path.of("native-render-checks.passed"),"All 29 production render setups compiled and drew; the mask intentionally writes only depth.\n");}
            catch(java.io.IOException failure){throw new RuntimeException(failure);}
            target.destroyBuffers();projection.close();done=true;client.stop();return;
        }
        if(!requested) {
            if(!(client.screen instanceof net.minecraft.client.gui.screens.TitleScreen))return;
            requested=true;
            var settings=new net.minecraft.world.level.LevelSettings("Native shader validation",net.minecraft.world.level.GameType.CREATIVE,
                    new net.minecraft.world.level.LevelSettings.DifficultySettings(net.minecraft.world.Difficulty.PEACEFUL,false,false),true,
                    net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
            client.createWorldOpenFlows().createFreshLevel("native-shaders-"+System.currentTimeMillis(),settings,
                    new net.minecraft.world.level.levelgen.WorldOptions(12345L,false,false),
                    net.minecraft.world.level.levelgen.presets.WorldPresets::createFlatWorldDimensions,client.screen);
            return;
        }
        if(client.level==null || client.player==null || ++ticks<60 || submitted)return;
        submitted=true;draw();
    }
    private void draw() {
        var texture=Identifier.parse("minecraft:textures/block/white_concrete.png");
        var types=List.of(
                ACRenderTypes.getParticleTrail(texture),ACRenderTypes.getVoidBeingCloud(texture),ACRenderTypes.getEyesAlphaEnabled(texture),
                ACRenderTypes.getAmbersolShine(),ACRenderTypes.getNucleeperLights(),ACRenderTypes.getHologramLights(),
                ACRenderTypes.getCrucibleItemBeam(),ACRenderTypes.getSubmarineLights(),ACRenderTypes.getGel(texture),
                ACRenderTypes.getRadiationGlow(texture),ACRenderTypes.getBlueRadiationGlow(texture),ACRenderTypes.getGelTriangles(texture),
                ACRenderTypes.getSubmarineMask(),ACRenderTypes.getGhostly(texture),ACRenderTypes.getTeslaBulb(texture),
                ACRenderTypes.getRainbow(texture),ACRenderTypes.getHologram(texture),ACRenderTypes.getRedGhost(texture),
                ACRenderTypes.getCaveMapBackground(texture,true),ACRenderTypes.getCaveMapBackground(texture,false),ACRenderTypes.getBookWidget(texture,true),
                ACRenderTypes.getBubbledCull(texture),ACRenderTypes.getBubbledNoCull(texture),ACRenderTypes.getRaygunRay(texture,false),
                ACRenderTypes.getRaygunRay(texture,true),ACRenderTypes.getTremorzillaBeam(texture,false),ACRenderTypes.getTremorzillaBeam(texture,true),
                ACRenderTypes.getPurpleWitch(texture),ACRenderTypes.getWatcherAppearance(texture));
        if(ACRenderTypes.pipelines().size()!=29)throw new AssertionError("Unexpected production pipeline coverage");
        for(var pipeline:ACRenderTypes.pipelines())if(!RenderSystem.getDevice().precompilePipeline(pipeline).isValid())throw new AssertionError("Driver rejected pipeline "+pipeline.getLocation());
        if(ACRenderTypes.getGel(texture)!=ACRenderTypes.getGel(texture) || ACRenderTypes.getGhostly(texture)!=ACRenderTypes.getGhostly(texture))throw new AssertionError("Render setup cache is not stable");
        while(GL11C.glGetError()!=GL11C.GL_NO_ERROR){}
        target=new TextureTarget("Native Alex shader frame",SIZE,SIZE,true);
        projection=new ProjectionMatrixBuffer("Native Alex shader projection");
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(),0,target.getDepthTexture(),1);
        var previousProjection=RenderSystem.getProjectionMatrixBuffer();var previousProjectionType=RenderSystem.getProjectionType();
        var previousColor=RenderSystem.outputColorTextureOverride;var previousDepth=RenderSystem.outputDepthTextureOverride;
        var scissor=RenderSystem.getScissorStateForRenderTypeDraws();boolean clipped=scissor.enabled();int sx=scissor.x(),sy=scissor.y(),sw=scissor.width(),sh=scissor.height();
        var matrices=RenderSystem.getModelViewStack();matrices.pushMatrix();matrices.identity();
        try {
            RenderSystem.setProjectionMatrix(projection.getBuffer(new Matrix4f()),ProjectionType.ORTHOGRAPHIC);
            RenderSystem.outputColorTextureOverride=target.getColorTextureView();RenderSystem.outputDepthTextureOverride=target.getDepthTextureView();
            for(int index=0;index<types.size();index++) {
                int column=index%COLUMNS,row=index/COLUMNS;
                RenderSystem.enableScissorForRenderTypeDraws(column*(SIZE/COLUMNS),row*(SIZE/ROWS),SIZE/COLUMNS,SIZE/ROWS);
                float x=-1+2.0F*column/COLUMNS+0.04F,y=-1+2.0F*row/ROWS+0.04F;
                if(index==2)quad(ACRenderTypes.getSubmarineMask(),x,y);
                quad(types.get(index),x,y);
                int error=GL11C.glGetError();if(error!=GL11C.GL_NO_ERROR)throw new AssertionError("OpenGL error "+error+" in "+types.get(index));
            }
            Screenshot.takeScreenshot(target,image->{
                try(image) {
                    int visible=0;
                    for(int row=0;row<ROWS;row++)for(int column=0;column<COLUMNS;column++) {
                        boolean found=false;
                        for(int y=row*(SIZE/ROWS)+6;y<(row+1)*(SIZE/ROWS)-6 && !found;y++)
                            for(int x=column*(SIZE/COLUMNS)+6;x<(column+1)*(SIZE/COLUMNS)-6;x++)
                                if((image.getPixel(x,y)&0x00FFFFFF)!=0){found=true;break;}
                        if(found)visible++;
                    }
                    image.writeToFile(Path.of("native-render-types.png"));
                    if(visible!=28)throw new AssertionError("Expected 28 visible shader tiles plus the depth-only mask; got "+visible);
                    System.out.println("All 29 production pipelines valid; 28 color tiles and the depth-only mask verified by framebuffer readback");
                    captured=true;
                }catch(Throwable failure){captureFailure=failure;}
            });
        } finally {
            matrices.popMatrix();RenderSystem.setProjectionMatrix(previousProjection,previousProjectionType);
            RenderSystem.outputColorTextureOverride=previousColor;RenderSystem.outputDepthTextureOverride=previousDepth;
            if(clipped)RenderSystem.enableScissorForRenderTypeDraws(sx,sy,sw,sh);else RenderSystem.disableScissorForRenderTypeDraws();
        }
    }
    private void drawPost() {
        var main=Minecraft.getInstance().getMainRenderTarget();
        var texture=Identifier.parse("minecraft:textures/block/white_concrete.png");
        var types=List.of(ACRenderTypes.getRadiationGlow(texture),ACRenderTypes.getHologram(texture),ACRenderTypes.getPurpleWitch(texture));
        for(int i=0;i<EFFECTS.size();i++) {
            var effect=PostEffectRegistry.getRenderTargetFor(EFFECTS.get(i));
            if(effect==null || effect==main || types.get(i).outputTarget().getRenderTarget()!=effect)
                throw new AssertionError("Native effect routing is unavailable: "+EFFECTS.get(i));
            PostEffectRegistry.renderEffectForNextTick(EFFECTS.get(i));
        }
        PostEffectRegistry.clearAndBindWrite(main);
        var previousProjection=RenderSystem.getProjectionMatrixBuffer();var previousType=RenderSystem.getProjectionType();
        var previousColor=RenderSystem.outputColorTextureOverride;var previousDepth=RenderSystem.outputDepthTextureOverride;
        var clipped=RenderSystem.getScissorStateForRenderTypeDraws();boolean enabled=clipped.enabled();int x=clipped.x(),y=clipped.y(),w=clipped.width(),h=clipped.height();
        var matrices=RenderSystem.getModelViewStack();matrices.pushMatrix();matrices.identity();
        try {
            RenderSystem.outputColorTextureOverride=null;RenderSystem.outputDepthTextureOverride=null;
            RenderSystem.disableScissorForRenderTypeDraws();
            RenderSystem.setProjectionMatrix(projection.getBuffer(new Matrix4f()),ProjectionType.ORTHOGRAPHIC);
            for(var type:types)quad(type,-0.15F,-0.15F);
        } finally {
            matrices.popMatrix();RenderSystem.setProjectionMatrix(previousProjection,previousType);
            RenderSystem.outputColorTextureOverride=previousColor;RenderSystem.outputDepthTextureOverride=previousDepth;
            if(enabled)RenderSystem.enableScissorForRenderTypeDraws(x,y,w,h);else RenderSystem.disableScissorForRenderTypeDraws();
        }
        PostEffectRegistry.processEffects(main);
        int error=GL11C.glGetError();if(error!=GL11C.GL_NO_ERROR)throw new AssertionError("Native framegraph error "+error);
        for(var id:EFFECTS) {
            var effect=PostEffectRegistry.getRenderTargetFor(id);
            String filename=id.getPath().substring(id.getPath().lastIndexOf('/')+1).replace(".json","");
            Screenshot.takeScreenshot(effect,image->{
                try(image) {
                    int colored=0;
                    for(int py=0;py<image.getHeight();py++)for(int px=0;px<image.getWidth();px++)if((image.getPixel(px,py)&0x00FFFFFF)!=0)colored++;
                    image.writeToFile(Path.of("native-post-"+filename+".png"));
                    if(colored==0)throw new AssertionError("Native effect produced no color: "+id);
                    System.out.println("Native effect chain processed with "+colored+" colored pixels: "+id);
                    postCaptured.incrementAndGet();
                }catch(Throwable failure){captureFailure=failure;}
            });
        }
        PostEffectRegistry.blitEffects();
        error=GL11C.glGetError();if(error!=GL11C.GL_NO_ERROR)throw new AssertionError("Native effect composite error "+error);
    }
    private static void quad(RenderType type,float x,float y) {
        float w=2.0F/COLUMNS-0.08F,h=2.0F/ROWS-0.08F;
        float[][] points={{x,y,0,0},{x+w,y,1,0},{x+w,y+h,1,1},{x,y+h,0,1}};
        int[] indices=type.mode()==VertexFormat.Mode.TRIANGLES ? new int[]{0,1,2,0,2,3}:new int[]{0,1,2,3};
        try(var memory=new ByteBufferBuilder(4096)) {
            var buffer=new BufferBuilder(memory,type.mode(),type.format());
            for(int index:indices) {
                float[] p=points[index];buffer.addVertex(p[0],p[1],0.5F).setColor(-1).setUv(p[2],p[3])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(0,0,1);
            }
            var mesh=buffer.build();if(mesh==null)throw new AssertionError("Empty shader geometry");type.draw(mesh);
        }
    }
}
