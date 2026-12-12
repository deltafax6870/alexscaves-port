package com.github.alexmodguy.alexscaves.client.render.state;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import java.util.List;

/** Frame-owned world effects: producers may inspect the level only during extraction. */
public final class ACLevelGeometry {
    @FunctionalInterface public interface Extractor {void extract(ExtractLevelRenderStateEvent event,PoseStack pose,MultiBufferSource buffers);}
    private final ContextKey<ACGeometrySnapshot> key;
    private final List<Extractor> producers;
    public ACLevelGeometry(Identifier id,List<Extractor> producers){key=new ContextKey<>(id);this.producers=List.copyOf(producers);}
    public void extract(ExtractLevelRenderStateEvent event){
        try(var capture=new ACGeometrySnapshot.Capture()){
            for(var producer:producers)producer.extract(event,new PoseStack(),capture);
            event.getRenderState().setRenderData(key,capture.freeze());
        }
    }
    public void submit(SubmitCustomGeometryEvent event){
        var geometry=event.getLevelRenderState().getRenderData(key);
        if(geometry!=null)geometry.submit(event.getPoseStack(),event.getSubmitNodeCollector(),event.getLevelRenderState().cameraRenderState,0);
    }
}
