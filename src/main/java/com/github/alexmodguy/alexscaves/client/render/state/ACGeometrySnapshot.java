package com.github.alexmodguy.alexscaves.client.render.state;

import com.github.alexthe666.citadel.client.model.basic.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import com.github.alexthe666.citadel.client.shader.PostEffectRegistry;
import org.joml.Vector3f;
import java.util.*;

/** Immutable local-space geometry and posed part commands, without live entity references. */
public record ACGeometrySnapshot(List<Batch> batches, List<ItemDraw> items, List<Identifier> effects, boolean vanillaFeatures, List<NestedEntity> entities, List<BlockDraw> blocks) {
    private interface Emission { void emit(PoseStack.Pose root, PoseStack.Pose scratch, VertexConsumer output,QuadInstance instance,int tint); }
    private record Part(BasicModelPart geometry, PoseStack.Pose local, int light, int overlay, int color) implements Emission {
        public void emit(PoseStack.Pose root, PoseStack.Pose scratch, VertexConsumer output,QuadInstance instance,int tint) {
            compose(scratch,root,local);
            geometry.renderGeometry(scratch,output,light,overlay,tint==0?color:tint);
        }
    }
    private record Quad(net.minecraft.client.resources.model.geometry.BakedQuad geometry,PoseStack.Pose local,int c0,int c1,int c2,int c3,int l0,int l1,int l2,int l3,int overlay) implements Emission {
        public void emit(PoseStack.Pose root,PoseStack.Pose scratch,VertexConsumer output,QuadInstance instance,int tint){
            compose(scratch,root,local);
            instance.setColor(0,tint==0?c0:tint);instance.setColor(1,tint==0?c1:tint);instance.setColor(2,tint==0?c2:tint);instance.setColor(3,tint==0?c3:tint);
            instance.setLightCoords(0,l0);instance.setLightCoords(1,l1);instance.setLightCoords(2,l2);instance.setLightCoords(3,l3);instance.setOverlayCoords(overlay);
            var quad=geometry;
            if(tint!=0)quad=new net.minecraft.client.resources.model.geometry.BakedQuad(quad.position0(),quad.position1(),quad.position2(),quad.position3(),quad.packedUV0(),quad.packedUV1(),quad.packedUV2(),quad.packedUV3(),quad.direction(),quad.materialInfo(),quad.bakedNormals(),net.neoforged.neoforge.client.model.quad.BakedColors.DEFAULT);
            output.putBakedQuad(scratch,quad,instance);
        }
    }
    private record Vertex(float x,float y,float z,int color,float u,float v,int overlay,int light,float nx,float ny,float nz,float width) {}
    private record Raw(List<Vertex> vertices) implements Emission {
        public void emit(PoseStack.Pose root, PoseStack.Pose scratch, VertexConsumer output,QuadInstance instance,int tint) {
            var position=new Vector3f();var normal=new Vector3f();
            for(var vertex:vertices) {
                root.pose().transformPosition(vertex.x,vertex.y,vertex.z,position);
                root.normal().transform(vertex.nx,vertex.ny,vertex.nz,normal);
                output.addVertex(position.x,position.y,position.z,tint==0?vertex.color:tint,vertex.u,vertex.v,vertex.overlay,vertex.light,normal.x,normal.y,normal.z);
                output.setLineWidth(vertex.width);
            }
        }
    }
    public record Batch(RenderType type, List<Emission> commands,boolean hasQuads) {}
    public record BlockDraw(net.minecraft.client.renderer.block.BlockModelRenderState block,PoseStack.Pose local,int light,int overlay) {}
    public record ItemDraw(ItemStackRenderState item,PoseStack.Pose local,int light,int overlay,int outline) {}
    public record NestedEntity(net.minecraft.client.renderer.entity.EntityRenderer renderer,net.minecraft.client.renderer.entity.state.EntityRenderState state,PoseStack.Pose local) {}
    public void submit(PoseStack root,SubmitNodeCollector output,net.minecraft.client.renderer.state.level.CameraRenderState camera,int outlineColor) {
        effects.forEach(PostEffectRegistry::renderEffectForNextTick);
        for(var batch:batches) {
            output.submitCustomGeometry(root,batch.type,(pose,vertices)->{
                var scratch=new PoseStack();var instance=batch.hasQuads?new QuadInstance():null;
                int tint=batch.type.isOutline()?outlineColor:0;
                for(var command:batch.commands)command.emit(pose,scratch.last(),vertices,instance,tint);
            });
            if(outlineColor!=0 && !batch.type.isOutline() && batch.type.outline().isPresent()) {
                output.submitCustomGeometry(root,batch.type.outline().get(),(pose,vertices)->{
                    var scratch=new PoseStack();var instance=batch.hasQuads?new QuadInstance():null;
                    for(var command:batch.commands)command.emit(pose,scratch.last(),vertices,instance,outlineColor);
                });
            }
        }
        for(var block:blocks){
            var pose=new PoseStack();compose(pose.last(),root.last(),block.local);
            block.block.submitMultiLayer(pose,output,block.light,block.overlay,outlineColor);
        }
        for(var nested:entities){
            var pose=new PoseStack();compose(pose.last(),root.last(),nested.local);
            nested.renderer.submit(nested.state,pose,output,camera);
        }
        for(var item:items){
            var pose=new PoseStack();compose(pose.last(),root.last(),item.local);
            item.item.submit(pose,output,item.light,item.overlay,outlineColor!=0?outlineColor:item.outline);
        }
    }

    /** Native destruction material and decal projection, matching the model feature renderer's extra pass. */
    public void submitCrumbling(PoseStack root,SubmitNodeCollector output,net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay breaking){
        var surfaces=new ACCrumblingGeometry(output,breaking);
        for(var batch:batches)surfaces.submitCustomGeometry(root,batch.type,(pose,vertices)->{
            var scratch=new PoseStack();var instance=batch.hasQuads?new QuadInstance():null;
            for(var command:batch.commands)command.emit(pose,scratch.last(),vertices,instance,0);
        });
        for(var block:blocks){var pose=new PoseStack();compose(pose.last(),root.last(),block.local);block.block.submitMultiLayer(pose,surfaces,block.light,block.overlay,0);}
        for(var item:items){var pose=new PoseStack();compose(pose.last(),root.last(),item.local);item.item.submit(pose,surfaces,item.light,item.overlay,0);}
    }

    private static void compose(PoseStack.Pose destination,PoseStack.Pose root,PoseStack.Pose local){
        destination.set(root);destination.mulPose(local.pose());
        // Preserve native PoseStack scale metadata: uniform scaling deliberately leaves normals unscaled.
        destination.normal().set(root.normal()).mul(local.normal());
    }

    public static final class Capture implements MultiBufferSource, AutoCloseable {
        private static final ThreadLocal<Capture> CURRENT=new ThreadLocal<>();
        private final Capture previous=CURRENT.get();
        private final Map<RenderType,Marker> markers=new LinkedHashMap<>();
        private final Set<Identifier> effects=new LinkedHashSet<>();
        private final List<ItemDraw> items=new ArrayList<>();
        private final List<NestedEntity> entities=new ArrayList<>();
        private final List<BlockDraw> blocks=new ArrayList<>();
        private boolean vanillaFeatures;
        public Capture(){CURRENT.set(this);}
        public static Capture current(){return CURRENT.get();}
        public void addItem(ItemStackRenderState item,PoseStack.Pose pose,int light,int overlay,int outline){items.add(new ItemDraw(item,pose.copy(),light,overlay,outline));}
        public void addBlock(net.minecraft.client.renderer.block.BlockModelRenderState block,PoseStack.Pose pose,int light,int overlay){blocks.add(new BlockDraw(block,pose.copy(),light,overlay));}
        public void addEntity(net.minecraft.client.renderer.entity.EntityRenderer renderer,net.minecraft.client.renderer.entity.state.EntityRenderState state,PoseStack.Pose pose){entities.add(new NestedEntity(renderer,state,pose.copy()));}
        public void includeVanillaFeatures(){vanillaFeatures=true;}
        public void requestEffect(Identifier effect){effects.add(effect);}
        public VertexConsumer getBuffer(RenderType type){return markers.computeIfAbsent(type,Marker::new);}
        public ACGeometrySnapshot freeze(){
            var batches=new ArrayList<Batch>();
            markers.forEach((type,marker)->{marker.flushRun();if(!marker.commands.isEmpty())batches.add(new Batch(type,List.copyOf(marker.commands),marker.hasQuads));});
            return new ACGeometrySnapshot(List.copyOf(batches),List.copyOf(items),List.copyOf(effects),vanillaFeatures,List.copyOf(entities),List.copyOf(blocks));
        }
        @Override public void close(){if(previous==null)CURRENT.remove();else CURRENT.set(previous);}
    }
    public static void requestEffect(Identifier effect){
        var active=Capture.current();if(active==null)PostEffectRegistry.renderEffectForNextTick(effect);else active.requestEffect(effect);
    }

    private static final class Marker implements PartRenderCapture {
        private static final int POSITION=1,COLOR=2,UV=4,OVERLAY=8,LIGHT=16,NORMAL=32,WIDTH=64;
        private final RenderType type;
        private final int required;
        private final List<Emission> commands=new ArrayList<>();
        private final List<Vertex> raw=new ArrayList<>();
        private int flags,color,overlay,light;
        private float x,y,z,u,v,nx,ny,nz,width;
        private boolean started,hasQuads;
        Marker(RenderType type){
            this.type=type;int fields=POSITION;
            var format=type.format();
            if(format.contains(VertexFormatElement.COLOR))fields|=COLOR;
            if(format.contains(VertexFormatElement.UV0))fields|=UV;
            if(format.contains(VertexFormatElement.UV1))fields|=OVERLAY;
            if(format.contains(VertexFormatElement.UV2))fields|=LIGHT;
            if(format.contains(VertexFormatElement.NORMAL))fields|=NORMAL;
            if(format.contains(VertexFormatElement.LINE_WIDTH))fields|=WIDTH;
            required=fields;
        }
        private void flushVertex(){
            if(!started)return;
            if((flags&required)!=required)throw new IllegalStateException("Incomplete extracted vertex for "+type+": missing mask "+(required&~flags));
            raw.add(new Vertex(x,y,z,color,u,v,overlay,light,nx,ny,nz,width));started=false;
        }
        void flushRun(){flushVertex();if(!raw.isEmpty()){commands.add(new Raw(List.copyOf(raw)));raw.clear();}}
        @Override public void putBakedQuad(PoseStack.Pose pose,net.minecraft.client.resources.model.geometry.BakedQuad quad,QuadInstance instance){
            flushRun();hasQuads=true;commands.add(new Quad(quad,pose.copy(),instance.getColor(0),instance.getColor(1),instance.getColor(2),instance.getColor(3),instance.getLightCoords(0),instance.getLightCoords(1),instance.getLightCoords(2),instance.getLightCoords(3),instance.overlayCoords()));
        }
        public void capturePart(BasicModelPart part,PoseStack.Pose pose,int light,int overlay,int color){
            flushRun();commands.add(new Part(part,pose.copy(),light,overlay,color));
        }
        public VertexConsumer addVertex(float x,float y,float z){
            flushVertex();started=true;flags=POSITION;this.x=x;this.y=y;this.z=z;color=-1;u=v=nx=nz=0;ny=1;overlay=0;light=0;width=1;return this;
        }
        public VertexConsumer setColor(int red,int green,int blue,int alpha){return setColor((alpha&255)<<24|(red&255)<<16|(green&255)<<8|(blue&255));}
        public VertexConsumer setColor(int value){color=value;flags|=COLOR;return this;}
        public VertexConsumer setUv(float u,float v){this.u=u;this.v=v;flags|=UV;return this;}
        public VertexConsumer setUv1(int u,int v){overlay=(u&65535)|(v&65535)<<16;flags|=OVERLAY;return this;}
        public VertexConsumer setUv2(int u,int v){light=(u&65535)|(v&65535)<<16;flags|=LIGHT;return this;}
        public VertexConsumer setNormal(float x,float y,float z){nx=x;ny=y;nz=z;flags|=NORMAL;return this;}
        public VertexConsumer setLineWidth(float value){width=value;flags|=WIDTH;return this;}
    }
}
