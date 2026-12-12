package portchecks.entity;

import com.github.alexmodguy.alexscaves.client.render.state.ACFluidModels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.registries.*;

/** Uses actual registered native water source types to inspect the production fluid-material bake. */
final class FluidModelChecks {
    private static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(Registries.FLUID,"alexscaves_entity_checks");
    private static final DeferredHolder<Fluid,Fluid> ACID=FLUIDS.register("acid_material",WaterFluid.Source::new),SODA=FLUIDS.register("soda_material",WaterFluid.Source::new);
    static void register(IEventBus bus){FLUIDS.register(bus);bus.addListener((RegisterFluidModelsEvent event)->{event.register(ACFluidModels.acid(),ACID);event.register(ACFluidModels.soda(),SODA);});}
    static void verify(Minecraft client){
        var models=client.getModelManager().getFluidStateModelSet();var acid=models.get(ACID.get().defaultFluidState());var soda=models.get(SODA.get().defaultFluidState());
        if(acid.layer()!=ChunkSectionLayer.SOLID || soda.layer()!=ChunkSectionLayer.TRANSLUCENT)throw new AssertionError("Authored acid opacity/soda translucency changed");
        if(!acid.stillMaterial().sprite().contents().name().toString().equals("alexscaves:block/acid_still") || !soda.flowingMaterial().sprite().contents().name().toString().equals("alexscaves:block/purple_soda_flowing"))throw new AssertionError("Native fluid materials did not resolve authored sprites");
        System.out.println("Native fluid material checks passed: opaque acid and translucent soda, original still/flow sprites.");
    }
}
