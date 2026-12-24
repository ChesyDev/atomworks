package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.client.render.MachineShafts;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.renderer.RenderType;

public final class ChemistryClient {
    public static final PartialModel CENTRIFUGE_ROTOR = PartialModel.of(Constants.id("block/centrifuge/rotor"));

    private ChemistryClient() {
    }

    public static void init() {
        ClientServices.CLIENT.registerRenderer(ChemistryContent.CENTRIFUGE_ENTITY, CentrifugeRenderer::new);
        ClientServices.CLIENT.setRenderLayer(ChemistryContent.CENTRIFUGE, RenderType::translucent);
        ClientEvents.SETUP.add(() -> {
            MachineShafts.half(ChemistryContent.CENTRIFUGE_ENTITY);
            MachineTooltips.register(ChemistryContent.CENTRIFUGE.get());
        });
    }
}
