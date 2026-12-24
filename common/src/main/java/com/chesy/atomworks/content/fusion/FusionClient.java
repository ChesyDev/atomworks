package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.client.render.MachineShafts;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.renderer.RenderType;

public final class FusionClient {
    public static final PartialModel WHEEL = PartialModel.of(Constants.id("block/fusion_reactor/solenoid/rotor"));

    private FusionClient() {
    }

    public static void init() {
        ClientServices.CLIENT.registerRenderer(FusionContent.CONTROLLER_ENTITY, FusionRenderer::new);
        ClientServices.CLIENT.registerRenderer(FusionContent.OUTPUT_ENTITY, FusionOutputRenderer::new);
        ClientServices.CLIENT.setRenderLayer(FusionContent.GLASS, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(FusionContent.COIL, RenderType::cutoutMipped);
        ClientEvents.TICK.add(FusionGhosts::tick);
        ClientEvents.SETUP.add(() -> {
            MachineShafts.half(FusionContent.CONTROLLER_ENTITY);
            MachineShafts.half(FusionContent.OUTPUT_ENTITY);
            MachineTooltips.register(FusionContent.CONTROLLER.get(), FusionContent.VESSEL.get(), FusionContent.COIL.get(), FusionContent.GLASS.get());
        });
    }
}
