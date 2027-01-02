package com.chesy.atomworks.content.power;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.client.render.MachineShafts;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import com.chesy.atomworks.platform.services.IClientHelper;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;

public final class PowerClient {
    static final PartialModel TURBINE_ROTOR = partial("gas_turbine/rotor");
    static final PartialModel TURBINE_BLADE = partial("gas_turbine/blade");
    static final PartialModel TURBINE_HEAT = partial("gas_turbine/heat");
    static final PartialModel TURBINE_FLAME = partial("gas_turbine/flame");
    static final PartialModel STEAM_ROTOR = partial("steam_turbine/rotor");
    static final PartialModel TOWER_FAN = partial("cooling_tower/fan");
    static final PartialModel ACCUMULATOR_SEGMENT = partial("accumulator/segment");
    static final PartialModel ACCUMULATOR_LAMP = partial("accumulator/lamp");
    static final PartialModel SOLAR_PANEL = partial("solar_array/panel");
    static final PartialModel SOLAR_LAMP = partial("solar_array/lamp");
    static final PartialModel GENERATOR_CORE = partial("radioisotope_generator/core");
    static final PartialModel GENERATOR_EMBERS = partial("radioisotope_generator/embers");
    static final PartialModel GENERATOR_WINDOW = partial("radioisotope_generator/window");

    private PowerClient() {
    }

    private static PartialModel partial(String path) {
        return PartialModel.of(Constants.id("block/" + path));
    }

    public static void init() {
        IClientHelper client = ClientServices.CLIENT;
        client.registerRenderer(PowerContent.GAS_TURBINE_ENTITY, GasTurbineRenderer::new);
        client.registerRenderer(PowerContent.ACCUMULATOR_ENTITY, AccumulatorRenderer::new);
        client.registerRenderer(PowerContent.SOLAR_ARRAY_ENTITY, SolarArrayRenderer::new);
        client.registerRenderer(PowerContent.RADIOISOTOPE_GENERATOR_ENTITY, RadioisotopeGeneratorRenderer::new);
        client.registerRenderer(PowerContent.STEAM_TURBINE_ENTITY, SteamTurbineRenderer::new);
        client.registerRenderer(PowerContent.COOLING_TOWER_ENTITY, CoolingTowerRenderer::new);
        client.setRenderLayer(PowerContent.STEAM_TURBINE, RenderType::cutoutMipped);
        client.setRenderLayer(PowerContent.COOLING_TOWER, RenderType::cutoutMipped);
        client.setRenderLayer(PowerContent.GAS_TURBINE, RenderType::cutoutMipped);
        client.setRenderLayer(PowerContent.SOLAR_ARRAY, RenderType::cutoutMipped);
        ClientEvents.SETUP.add(() -> {
            MachineShafts.half(PowerContent.GAS_TURBINE_ENTITY);
            MachineShafts.full(PowerContent.ACCUMULATOR_ENTITY);
            MachineShafts.half(PowerContent.SOLAR_ARRAY_ENTITY);
            MachineShafts.full(PowerContent.RADIOISOTOPE_GENERATOR_ENTITY);
            MachineTooltips.register(PowerContent.GAS_TURBINE.get(), PowerContent.ACCUMULATOR.get(), PowerContent.SOLAR_ARRAY.get(), PowerContent.RADIOISOTOPE_GENERATOR.get(),
                PowerContent.STEAM_TURBINE.get(), PowerContent.COOLING_TOWER.get());
            ClampedItemPropertyFunction charge = (stack, level, entity, seed) -> AccumulatorItem.fill(stack);
            ItemProperties.register(PowerContent.ACCUMULATOR.get().asItem(), Constants.id("charge"), charge);
        });
    }
}
