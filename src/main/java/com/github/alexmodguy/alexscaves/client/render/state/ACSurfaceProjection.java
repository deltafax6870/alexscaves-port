package com.github.alexmodguy.alexscaves.client.render.state;

import com.github.alexthe666.citadel.client.model.basic.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemDisplayContext;
import java.util.*;
import java.util.function.Function;

/** Projects real native surface nodes; opaque effect renderers retain their complete native submission. */
final class ACSurfaceProjection extends SubmitNodeStorage {
    private final MultiBufferSource buffers;
    private final Function<Identifier,RenderType> material;
    private final int tint;
    private final List<Runnable> surfaces=new ArrayList<>();
    ACSurfaceProjection(MultiBufferSource buffers,Function<Identifier,RenderType> material,int tint){this.buffers=buffers;this.material=material;this.tint=tint;}
    boolean replaySurfaces(){if(!getSubmitsPerOrder().isEmpty())return false;surfaces.forEach(Runnable::run);return true;}
    private RenderType projected(RenderType input){var texture=input.state.textures.get("Sampler0");return texture==null?input:material.apply(texture.location());}
    private static PoseStack pose(PoseStack.Pose captured){var pose=new PoseStack();pose.last().set(captured);return pose;}
    @Override public <S> void submitModel(Model<? super S> model,S state,PoseStack pose,RenderType type,int light,int overlay,int color,TextureAtlasSprite sprite,int outline,ModelFeatureRenderer.CrumblingOverlay breaking){
        var captured=pose.last().copy();surfaces.add(()->{var output=buffers.getBuffer(projected(type));model.setupAnim(state);model.renderToBuffer(pose(captured),sprite==null?output:sprite.wrap(output),light,overlay,ARGB.multiply(color,tint));});
    }
    @Override public void submitModelPart(ModelPart part,PoseStack pose,RenderType type,int light,int overlay,TextureAtlasSprite sprite,boolean sheeted,boolean foil,int color,ModelFeatureRenderer.CrumblingOverlay breaking,int outline){
        var captured=pose.last().copy();surfaces.add(()->{var output=buffers.getBuffer(projected(type));part.render(pose(captured),sprite==null?output:sprite.wrap(output),light,overlay,ARGB.multiply(color,tint));});
    }
    @Override public void submitCustomGeometry(PoseStack pose,RenderType type,SubmitNodeCollector.CustomGeometryRenderer geometry){var captured=pose.last().copy();surfaces.add(()->geometry.render(captured,new Tint(buffers.getBuffer(projected(type)),tint)));}
    @Override public void submitItem(PoseStack pose,ItemDisplayContext context,int light,int overlay,int outline,int[] tints,List<BakedQuad> quads,ItemStackRenderState.FoilType foil){var captured=pose.last().copy();surfaces.add(()->quads(captured,quads,tints,light,overlay));}
    @Override public void submitBlockModel(PoseStack pose,RenderType type,List<BlockStateModelPart> parts,int[] tints,int light,int overlay,int outline){parts(pose,parts,tints,light,overlay);}
    @Override public void submitMultiLayerBlockModel(PoseStack pose,List<BlockStateModelPart> parts,boolean translucent,int[] tints,int light,int overlay,int outline){parts(pose,parts,tints,light,overlay);}
    private void parts(PoseStack pose,List<BlockStateModelPart> parts,int[] tints,int light,int overlay){
        var captured=pose.last().copy();surfaces.add(()->{for(var part:parts){for(var face:Direction.values())quads(captured,part.getQuads(face),tints,light,overlay);quads(captured,part.getQuads(null),tints,light,overlay);}});
    }
    private void quads(PoseStack.Pose pose,List<BakedQuad> quads,int[] tints,int light,int overlay){
        var instance=new QuadInstance();instance.setLightCoords(light);instance.setOverlayCoords(overlay);
        for(var quad:quads){int index=quad.materialInfo().tintIndex();instance.setColor(ARGB.multiply(tint,index>=0 && index<tints.length?tints[index]:-1));buffers.getBuffer(material.apply(quad.materialInfo().sprite().atlasLocation())).putBakedQuad(pose,quad,instance);}
    }
    private static final class Tint implements PartRenderCapture {
        private final VertexConsumer output;private final int tint;
        Tint(VertexConsumer output,int tint){this.output=output;this.tint=tint;}
        public VertexConsumer addVertex(float x,float y,float z){output.addVertex(x,y,z);return this;}
        public VertexConsumer setColor(int color){output.setColor(ARGB.multiply(color,tint));return this;}
        public VertexConsumer setColor(int r,int g,int b,int a){return setColor((a&255)<<24|(r&255)<<16|(g&255)<<8|(b&255));}
        public VertexConsumer setUv(float u,float v){output.setUv(u,v);return this;}
        public VertexConsumer setUv1(int u,int v){output.setUv1(u,v);return this;}
        public VertexConsumer setUv2(int u,int v){output.setUv2(u,v);return this;}
        public VertexConsumer setNormal(float x,float y,float z){output.setNormal(x,y,z);return this;}
        public VertexConsumer setLineWidth(float width){output.setLineWidth(width);return this;}
        public void capturePart(BasicModelPart part,PoseStack.Pose pose,int light,int overlay,int color){if(output instanceof PartRenderCapture capture)capture.capturePart(part,pose,light,overlay,ARGB.multiply(color,tint));else part.renderGeometry(pose,output,light,overlay,ARGB.multiply(color,tint));}
        @Override public void putBakedQuad(PoseStack.Pose pose,BakedQuad quad,QuadInstance instance){var frozen=new QuadInstance();for(int v=0;v<4;v++){frozen.setColor(v,ARGB.multiply(instance.getColor(v),tint));frozen.setLightCoords(v,instance.getLightCoords(v));}frozen.setOverlayCoords(instance.overlayCoords());output.putBakedQuad(pose,quad,frozen);}
    }
}
