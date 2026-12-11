package portchecks.entity;

import com.github.alexmodguy.alexscaves.client.render.state.ACGeometrySnapshot;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.dispatch.*;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.RandomSource;
import java.util.*;
import java.nio.file.*;

/** Actual native default vertex emission versus the production deferred-quad capture path. */
final class QuadCaptureChecks {
    private static volatile Object sink;
    private static final Forwarder BASELINE=new Forwarder();
    private static List<BakedQuad> quads;
    private static RenderType type;
    private static final PoseStack LOCAL=new PoseStack();
    private static final QuadInstance INSTANCE=new QuadInstance();
    static void run() throws Exception {
        var model=Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState());
        var parts=new ArrayList<BlockStateModelPart>();model.collectParts(RandomSource.create(42),parts);
        var all=new ArrayList<BakedQuad>();for(var part:parts){for(var face:net.minecraft.core.Direction.values())all.addAll(part.getQuads(face));all.addAll(part.getQuads(null));}
        quads=List.copyOf(all);if(quads.size()!=6)throw new AssertionError("Expected a real six-face native iron block");type=quads.getFirst().materialInfo().itemRenderType();
        LOCAL.translate(0.2,0.4,-0.3);LOCAL.scale(0.7F,1.2F,0.9F);LOCAL.mulPose(com.mojang.math.Axis.YP.rotationDegrees(27));
        INSTANCE.setOverlayCoords(1234);for(int v=0;v<4;v++){INSTANCE.setColor(v,0xFF609020+v*0x00010203);INSTANCE.setLightCoords(v,15728880-v*16);}
        var baseline=capture(false);var optimized=capture(true);
        // Mutating all caller-owned state afterwards must not alter either deferred snapshot.
        LOCAL.translate(9,4,3);INSTANCE.setColor(0);INSTANCE.setLightCoords(0);INSTANCE.setOverlayCoords(0);
        var root=new PoseStack();root.translate(-1.1,0.5,0.7);root.mulPose(com.mojang.math.Axis.XP.rotationDegrees(13));
        assertSame(replay(baseline,root,0),replay(optimized,root,0));
        assertSame(replay(baseline,root,0xFFAABBCC),replay(optimized,root,0xFFAABBCC));
        INSTANCE.setColor(0xFF55CC88);INSTANCE.setLightCoords(15728880);
        validateTransformCases();
        for(int i=0;i<10000;i++){sink=capture(false);sink=capture(true);}
        var bean=(com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();
        if(!bean.isThreadAllocatedMemorySupported())throw new AssertionError("Allocation counter unavailable");bean.setThreadAllocatedMemoryEnabled(true);
        var samples=new ArrayList<Map<String,Object>>();int operations=2000;
        for(int sample=0;sample<30;sample++)for(int pass=0;pass<2;pass++){
            boolean fast=(sample+pass)%2==0;long allocated=bean.getThreadAllocatedBytes(Thread.currentThread().threadId()),start=System.nanoTime();
            for(int i=0;i<operations;i++)sink=capture(fast);
            long elapsed=System.nanoTime()-start,bytes=bean.getThreadAllocatedBytes(Thread.currentThread().threadId())-allocated;
            samples.add(Map.of("sample",sample,"optimized",fast,"ns_per_capture",elapsed/(double)operations,"bytes_per_capture",bytes/(double)operations));
        }
        var pipelineSamples=new ArrayList<Map<String,Object>>();
        try(var backing=new ByteBufferBuilder(65536)){
            var storage=new BufferStorage();var rootPose=new PoseStack();
            for(int i=0;i<10000;i++){captureAndEmit(false,backing,storage,rootPose);captureAndEmit(true,backing,storage,rootPose);}
            for(int sample=0;sample<30;sample++)for(int pass=0;pass<2;pass++){
                boolean fast=(sample+pass)%2==0;long allocated=bean.getThreadAllocatedBytes(Thread.currentThread().threadId()),start=System.nanoTime();
                for(int i=0;i<operations;i++)captureAndEmit(fast,backing,storage,rootPose);
                long elapsed=System.nanoTime()-start,bytes=bean.getThreadAllocatedBytes(Thread.currentThread().threadId())-allocated;
                pipelineSamples.add(Map.of("sample",sample,"optimized",fast,"ns_per_capture_and_emit",elapsed/(double)operations,"bytes_per_capture_and_emit",bytes/(double)operations));
            }
        }
        var report=Map.of("scope","Native default per-vertex extraction versus deferred baked-quad extraction on the same 26.1.2 port; not a whole-game RAM/FPS comparison","quad_count",quads.size(),"vertices_verified",24,"normal_and_outline_outputs_equal",true,"caller_mutation_preserved",true,"warmup_pairs",10000,"operations_per_sample",operations,"samples",samples,"pipeline_samples",pipelineSamples,"transform_cases",6);
        Files.writeString(Path.of("native-quad-capture-benchmark.json"),new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(report)+"\n");
        System.out.println("Native deferred quad checks passed: 24 complete vertices, outline, frozen caller state; 120 capture and native-buffer benchmark samples saved.");
    }
    private static void validateTransformCases(){
        float[][] localScales={{0.45F,0.45F,0.45F},{0.7F,1.2F,0.9F}};
        float[][] rootScales={{1,1,1},{0.5F,0.5F,0.5F},{0.8F,1.3F,0.6F}};
        for(var localScale:localScales)for(var rootScale:rootScales){
            LOCAL.last().setIdentity();LOCAL.translate(0.2,0.4,-0.3);LOCAL.scale(localScale[0],localScale[1],localScale[2]);LOCAL.mulPose(com.mojang.math.Axis.YP.rotationDegrees(27));
            var root=new PoseStack();root.translate(-1.1,0.5,0.7);root.scale(rootScale[0],rootScale[1],rootScale[2]);root.mulPose(com.mojang.math.Axis.XP.rotationDegrees(13));
            // Independent reference: compose through the actual native PoseStack operations in caller order.
            var direct=new PoseStack();direct.last().set(root.last());direct.translate(0.2,0.4,-0.3);direct.scale(localScale[0],localScale[1],localScale[2]);direct.mulPose(com.mojang.math.Axis.YP.rotationDegrees(27));
            var expected=new Recorder();for(var quad:quads)expected.putBakedQuad(direct.last(),quad,INSTANCE);expected.flush();
            assertSame(expected.vertices,replay(capture(true),root,0));
        }
    }
    private static void captureAndEmit(boolean fast,ByteBufferBuilder backing,BufferStorage storage,PoseStack root){
        var state=capture(fast);storage.output=new BufferBuilder(backing,VertexFormat.Mode.QUADS,type.format());
        state.submit(root,storage,null,0);
        try(var mesh=storage.output.buildOrThrow()){
            if(mesh.drawState().vertexCount()!=24)throw new AssertionError("Native buffer vertex count changed");
            sink=mesh.drawState();
        }
        backing.clear();
    }
    private static final class BufferStorage extends SubmitNodeStorage {
        BufferBuilder output;
        @Override public void submitCustomGeometry(PoseStack pose,RenderType type,SubmitNodeCollector.CustomGeometryRenderer draw){draw.render(pose.last(),output);}
    }
    private static ACGeometrySnapshot capture(boolean fast){
        try(var capture=new ACGeometrySnapshot.Capture()){
            VertexConsumer output=capture.getBuffer(type);if(!fast){BASELINE.output=output;output=BASELINE;}
            for(var quad:quads)output.putBakedQuad(LOCAL.last(),quad,INSTANCE);
            return capture.freeze();
        }
    }
    private static List<Vertex> replay(ACGeometrySnapshot state,PoseStack root,int outline){
        var recorder=new Recorder();
        var storage=new SubmitNodeStorage(){@Override public void submitCustomGeometry(PoseStack pose,RenderType type,SubmitNodeCollector.CustomGeometryRenderer draw){draw.render(pose.last().copy(),recorder);}};
        state.submit(root,storage,null,outline);recorder.flush();return List.copyOf(recorder.vertices);
    }
    private static void assertSame(List<Vertex> expected,List<Vertex> actual){
        if(expected.isEmpty() || expected.size()!=actual.size() || expected.size()%24!=0)throw new AssertionError("Quad vertex count changed");
        for(int i=0;i<expected.size();i++){
            var a=expected.get(i);var b=actual.get(i);
            if(a.color!=b.color || a.light!=b.light || a.overlay!=b.overlay)throw new AssertionError("Quad attributes changed at "+i);
            for(int j=0;j<a.values.length;j++)if(Math.abs(a.values[j]-b.values[j])>0.00002F)throw new AssertionError("Quad transform/UV/normal changed at "+i+":"+j+" expected="+java.util.Arrays.toString(a.values)+" actual="+java.util.Arrays.toString(b.values));
        }
    }
    private record Vertex(int color,int light,int overlay,float[] values){}
    private static class Forwarder implements VertexConsumer {
        VertexConsumer output;
        public VertexConsumer addVertex(float x,float y,float z){output.addVertex(x,y,z);return this;}
        public VertexConsumer setColor(int value){output.setColor(value);return this;}
        public VertexConsumer setColor(int r,int g,int b,int a){output.setColor(r,g,b,a);return this;}
        public VertexConsumer setUv(float u,float v){output.setUv(u,v);return this;}
        public VertexConsumer setUv1(int u,int v){output.setUv1(u,v);return this;}
        public VertexConsumer setUv2(int u,int v){output.setUv2(u,v);return this;}
        public VertexConsumer setNormal(float x,float y,float z){output.setNormal(x,y,z);return this;}
        public VertexConsumer setLineWidth(float width){output.setLineWidth(width);return this;}
    }
    private static final class Recorder implements VertexConsumer {
        final List<Vertex> vertices=new ArrayList<>();float x,y,z,u,v,nx,ny,nz,width;int color,light,overlay;boolean started;
        void flush(){if(started)vertices.add(new Vertex(color,light,overlay,new float[]{x,y,z,u,v,nx,ny,nz,width}));started=false;}
        public VertexConsumer addVertex(float x,float y,float z){flush();started=true;this.x=x;this.y=y;this.z=z;color=-1;light=overlay=0;u=v=nx=nz=0;ny=1;width=1;return this;}
        public VertexConsumer setColor(int value){color=value;return this;}
        public VertexConsumer setColor(int r,int g,int b,int a){color=a<<24|r<<16|g<<8|b;return this;}
        public VertexConsumer setUv(float u,float v){this.u=u;this.v=v;return this;}
        public VertexConsumer setUv1(int u,int v){overlay=(u&65535)|(v&65535)<<16;return this;}
        public VertexConsumer setUv2(int u,int v){light=(u&65535)|(v&65535)<<16;return this;}
        public VertexConsumer setNormal(float x,float y,float z){nx=x;ny=y;nz=z;return this;}
        public VertexConsumer setLineWidth(float width){this.width=width;return this;}
    }
}
