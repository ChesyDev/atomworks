package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.client.render.MachineShafts;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.renderer.RenderType;

public final class AcceleratorClient {
    public static final PartialModel INJECTOR_GLASS = PartialModel.of(Constants.id("block/ion_injector/glass"));
    public static final PartialModel CHAMBER_GLASS = PartialModel.of(Constants.id("block/collision_chamber/glass"));

    private AcceleratorClient() {
    }

    public static void init() {
        ClientServices.CLIENT.registerRenderer(AcceleratorContent.ION_INJECTOR_ENTITY, IonInjectorRenderer::new);
        ClientServices.CLIENT.registerRenderer(AcceleratorContent.COLLISION_CHAMBER_ENTITY, CollisionChamberRenderer::new);
        ClientServices.CLIENT.setRenderLayer(AcceleratorContent.ION_INJECTOR, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(AcceleratorContent.BEAM_PIPE, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(AcceleratorContent.SUPERCONDUCTING_MAGNET, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(AcceleratorContent.COLLISION_CHAMBER, RenderType::cutoutMipped);
        ClientEvents.SETUP.add(() -> {
            MachineShafts.half(AcceleratorContent.ION_INJECTOR_ENTITY);
            MachineTooltips.register(AcceleratorContent.ION_INJECTOR.get(), AcceleratorContent.BEAM_PIPE.get(), AcceleratorContent.SUPERCONDUCTING_MAGNET.get(),
                AcceleratorContent.COLLISION_CHAMBER.get());
        });
    }
}
