package portchecks.render;

import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.resources.Identifier;
import java.lang.management.ManagementFactory;
import java.nio.file.*;
import java.util.*;

/** Equivalent native construction versus the production cache; this is not a game FPS benchmark. */
final class RenderSetupCacheChecks {
    private static volatile Object sink;
    private static final int SAMPLES=30, ITERATIONS=5000;
    private static final Identifier TEXTURE=Identifier.parse("minecraft:textures/block/white_concrete.png");
    private static RenderType uncached() {
        var pipeline=ACRenderTypes.getGel(TEXTURE).pipeline();
        var setup=RenderSetup.builder(pipeline).bufferSize(256)
                .withTexture("Sampler0",TEXTURE,()->{
                    var original=Minecraft.getInstance().getTextureManager().getTexture(TEXTURE).getSampler();
                    return RenderSystem.getSamplerCache().getSampler(original.getAddressModeU(),original.getAddressModeV(),FilterMode.NEAREST,FilterMode.NEAREST,false);
                }).useLightmap().useOverlay().affectsCrumbling().sortOnUpload()
                .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE).createRenderSetup();
        return RenderType.create("uncached_native_gel_setup",setup);
    }
    public static void main(String[] args) { run(); }
    static void run() {
        var cached=ACRenderTypes.getGel(TEXTURE);var baseline=uncached();
        if(cached.pipeline()!=baseline.pipeline() || cached.mode()!=baseline.mode() || cached.format()!=baseline.format()
                || cached.outputTarget()!=baseline.outputTarget() || cached.sortOnUpload()!=baseline.sortOnUpload()
                || cached.affectsCrumbling()!=baseline.affectsCrumbling() || !cached.outline().equals(baseline.outline()))
            throw new AssertionError("Uncached baseline differs from the production render setup");
        for(int i=0;i<200000;i++){sink=uncached();sink=ACRenderTypes.getGel(TEXTURE);}
        var generic=ManagementFactory.getThreadMXBean();
        var memory=generic instanceof com.sun.management.ThreadMXBean supported ? supported : null;
        if(memory!=null && memory.isThreadAllocatedMemorySupported() && !memory.isThreadAllocatedMemoryEnabled())memory.setThreadAllocatedMemoryEnabled(true);
        boolean allocations=memory!=null && memory.isThreadAllocatedMemorySupported() && memory.isThreadAllocatedMemoryEnabled();
        long thread=Thread.currentThread().threadId();
        double[][] nanos=new double[2][SAMPLES],bytes=new double[2][SAMPLES];
        for(int sample=0;sample<SAMPLES;sample++)for(int ordered=0;ordered<2;ordered++) {
            int kind=(sample+ordered)&1;
            long beforeBytes=allocations?memory.getThreadAllocatedBytes(thread):0;
            long start=System.nanoTime();
            if(kind==0)for(int i=0;i<ITERATIONS;i++)sink=uncached();
            else for(int i=0;i<ITERATIONS;i++)sink=ACRenderTypes.getGel(TEXTURE);
            nanos[kind][sample]=(System.nanoTime()-start)/(double)ITERATIONS;
            bytes[kind][sample]=allocations?(memory.getThreadAllocatedBytes(thread)-beforeBytes)/(double)ITERATIONS:Double.NaN;
        }
        RenderType first=ACRenderTypes.getGel(TEXTURE);
        for(int i=0;i<512;i++)ACRenderTypes.getGel(Identifier.fromNamespaceAndPath("alexscaves","textures/cache_probe/"+i+".png"));
        if(first==ACRenderTypes.getGel(TEXTURE))throw new AssertionError("Dynamic texture setup cache did not evict old entries");
        ACRenderTypes.clearTextureCaches();
        StringBuilder json=new StringBuilder("{\n\"scope\":\"equivalent uncached native render setup versus production cache; not whole-game FPS or retained heap\",\n\"samples\":30,\n\"iterations_per_sample\":5000,\n\"allocation_meter\":"+allocations+",\n\"bounded_cache_eviction\":true,\n\"results\":[\n");
        for(int kind=0;kind<2;kind++) {
            if(kind!=0)json.append(",\n");
            json.append("{\"variant\":\"").append(kind==0?"uncached_native_baseline":"cached_native_setup").append("\",\"nanoseconds_per_lookup\":").append(Arrays.toString(nanos[kind]));
            json.append(",\"allocated_bytes_per_lookup\":").append(allocations?Arrays.toString(bytes[kind]):"null").append("}");
        }
        json.append("\n]}\n");
        try{Files.writeString(Path.of(System.getProperty("alexscaves.benchmarkOutput","render-setup-cache-benchmark.json")),json);}
        catch(java.io.IOException failure){throw new RuntimeException(failure);}
        System.out.println("Native render setup cache benchmark recorded: 30 samples per variant, stable semantics, bounded eviction");
    }
}
