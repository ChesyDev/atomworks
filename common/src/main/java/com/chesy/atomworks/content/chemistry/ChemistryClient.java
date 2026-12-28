package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.client.render.MachineShafts;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.renderer.RenderType;

public final class ChemistryClient {
    public static final PartialModel ELECTROLYZER_ROTOR = part("electrolyzer/rotor");
    public static final PartialModel ELECTROLYZER_GLASS = part("electrolyzer/glass");
    public static final PartialModel ELECTROLYZER_LAMP = part("electrolyzer/lamp");
    public static final PartialModel CATHODE_GLOW = part("electrolyzer/cathode_glow");
    public static final PartialModel ANODE_GLOW = part("electrolyzer/anode_glow");
    public static final PartialModel BUBBLE = part("electrolyzer/bubble");

    public static final PartialModel REACTOR_AGITATOR = part("chemical_reactor/agitator");
    public static final PartialModel REACTOR_GLASS = part("chemical_reactor/glass");
    public static final PartialModel REACTOR_NEEDLE = part("chemical_reactor/needle");
    public static final PartialModel REACTOR_LAMP = part("chemical_reactor/lamp");
    public static final PartialModel REACTOR_HEAT = part("chemical_reactor/heat");

    public static final PartialModel CENTRIFUGE_ROTOR = part("centrifuge/rotor");
    public static final PartialModel CENTRIFUGE_LAMP = part("centrifuge/lamp");

    private ChemistryClient() {
    }

    private static PartialModel part(String path) {
        return PartialModel.of(Constants.id("block/" + path));
    }

    public static void init() {
        ClientServices.CLIENT.registerRenderer(ChemistryContent.ELECTROLYZER_ENTITY, ElectrolyzerRenderer::new);
        ClientServices.CLIENT.registerRenderer(ChemistryContent.CHEMICAL_REACTOR_ENTITY, ChemicalReactorRenderer::new);
        ClientServices.CLIENT.registerRenderer(ChemistryContent.CENTRIFUGE_ENTITY, CentrifugeRenderer::new);
        // The glass of these two is drawn by their renderers after the fluid, so the static model stays cutout.
        ClientServices.CLIENT.setRenderLayer(ChemistryContent.ELECTROLYZER, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(ChemistryContent.CHEMICAL_REACTOR, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(ChemistryContent.CENTRIFUGE, RenderType::translucent);
        ClientEvents.SETUP.add(() -> {
            SimpleBlockEntityVisualizer.builder(ChemistryContent.ELECTROLYZER_ENTITY.get())
                .factory((context, entity, partialTick) -> OrientedRotatingVisual.<ElectrolyzerBlockEntity>backHorizontal(ELECTROLYZER_ROTOR).create(context, entity, partialTick))
                .skipVanillaRender(entity -> false)
                .apply();
            MachineShafts.half(ChemistryContent.CHEMICAL_REACTOR_ENTITY);
            MachineShafts.half(ChemistryContent.CENTRIFUGE_ENTITY);
            MachineTooltips.register(ChemistryContent.ELECTROLYZER.get(), ChemistryContent.CHEMICAL_REACTOR.get(), ChemistryContent.CENTRIFUGE.get());
        });
    }
}
