package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.renderer.RenderType;

public final class NuclearClient {
    static final PartialModel URANIUM_ROD = partial("fission_core/rod_uranium");
    static final PartialModel MOX_ROD = partial("fission_core/rod_mox");
    static final PartialModel THORIUM_ROD = partial("fission_core/rod_thorium");
    static final PartialModel SPENT_ROD = partial("fission_core/rod_spent");
    static final PartialModel CORE_POOL = partial("fission_core/pool");
    static final PartialModel CORE_GLOW = partial("fission_core/glow");
    static final PartialModel CORE_HEAT = partial("fission_core/heat");
    static final PartialModel CORE_ALARM = partial("fission_core/alarm");
    static final PartialModel CORE_NEEDLE = partial("fission_core/needle");
    static final PartialModel CORE_WINDOW = partial("fission_core/window");
    static final PartialModel HOT_ROD = partial("spent_fuel_rack/rod_hot");
    static final PartialModel COLD_ROD = partial("spent_fuel_rack/rod_cold");
    static final PartialModel RACK_GLOW = partial("spent_fuel_rack/glow");
    static final PartialModel BLANKET_GLOW = partial("breeding_blanket/glow");
    static final PartialModel BLANKET_LITHIUM = partial("breeding_blanket/lithium");
    static final PartialModel DRIVE_CARRIAGE = partial("control_rod_drive/carriage");
    static final PartialModel DRIVE_GEAR = partial("control_rod_drive/gear");
    static final PartialModel DRIVE_LAMP = partial("control_rod_drive/lamp");

    private NuclearClient() {
    }

    private static PartialModel partial(String path) {
        return PartialModel.of(Constants.id("block/" + path));
    }

    public static void init() {
        ClientServices.CLIENT.registerRenderer(NuclearContent.FISSION_CORE_ENTITY, FissionCoreRenderer::new);
        ClientServices.CLIENT.registerRenderer(NuclearContent.CONTROL_ROD_DRIVE_ENTITY, ControlRodDriveRenderer::new);
        ClientServices.CLIENT.registerRenderer(NuclearContent.REACTOR_CONTROLLER_ENTITY, ReactorVesselRenderer::new);
        ClientServices.CLIENT.registerRenderer(NuclearContent.SPENT_FUEL_RACK_ENTITY, SpentFuelRackRenderer::new);
        ClientServices.CLIENT.registerRenderer(NuclearContent.BREEDING_BLANKET_ENTITY, BreedingBlanketRenderer::new);
        ClientServices.CLIENT.setRenderLayer(NuclearContent.SPENT_FUEL_RACK, RenderType::cutout);
        ClientServices.CLIENT.setRenderLayer(NuclearContent.BREEDING_BLANKET, RenderType::cutout);
        ClientServices.CLIENT.setRenderLayer(NuclearContent.REACTOR_CONTROLLER, RenderType::cutout);
        ClientServices.CLIENT.setRenderLayer(NuclearContent.REACTOR_PORT, RenderType::cutout);
        ClientServices.CLIENT.setRenderLayer(NuclearContent.WASTE_CASK, RenderType::cutout);
        ClientEvents.TICK.add(VesselOutline::tick);
        ClientServices.CLIENT.setRenderLayer(NuclearContent.FISSION_CORE, RenderType::cutout);
        ClientServices.CLIENT.setRenderLayer(NuclearContent.GRAPHITE_MODERATOR, RenderType::cutout);
        ClientServices.CLIENT.setRenderLayer(NuclearContent.CONTROL_ROD_DRIVE, RenderType::cutout);
        ClientEvents.SETUP.add(() -> MachineTooltips.register(NuclearContent.FISSION_CORE.get(), NuclearContent.GRAPHITE_MODERATOR.get(), NuclearContent.CONTROL_ROD_DRIVE.get(),
            NuclearContent.SPENT_FUEL_RACK.get(), NuclearContent.BREEDING_BLANKET.get(), NuclearContent.REACTOR_CASING.get(), NuclearContent.REACTOR_CONTROLLER.get(), NuclearContent.REACTOR_PORT.get(),
            NuclearContent.WASTE_CASK.get()));
    }
}
