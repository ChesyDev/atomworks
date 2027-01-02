package com.chesy.atomworks.content.electric;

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

public final class ElectricClient {
    static final PartialModel GENERATOR_LAMP = partial("electric_generator/lamp");
    static final PartialModel MOTOR_LAMP = partial("electric_motor/lamp");
    static final PartialModel BATTERY_SEGMENT = partial("lithium_battery/segment");

    private ElectricClient() {
    }

    private static PartialModel partial(String path) {
        return PartialModel.of(Constants.id("block/" + path));
    }

    public static void init() {
        IClientHelper client = ClientServices.CLIENT;
        client.registerRenderer(ElectricContent.GENERATOR_ENTITY, context -> new ElectricRenderer<>(context, GENERATOR_LAMP, 0x8FE645, generator -> generator.output() > 0));
        client.registerRenderer(ElectricContent.MOTOR_ENTITY, context -> new ElectricRenderer<>(context, MOTOR_LAMP, 0x58E2F0, MotorBlockEntity::isRunning));
        client.registerRenderer(ElectricContent.BATTERY_ENTITY, BatteryRenderer::new);
        client.setRenderLayer(ElectricContent.GENERATOR, RenderType::cutoutMipped);
        client.setRenderLayer(ElectricContent.MOTOR, RenderType::cutoutMipped);
        ClientEvents.SETUP.add(() -> {
            MachineShafts.half(ElectricContent.GENERATOR_ENTITY);
            MachineShafts.half(ElectricContent.MOTOR_ENTITY);
            MachineTooltips.register(ElectricContent.GENERATOR.get(), ElectricContent.MOTOR.get(), ElectricContent.COPPER_CABLE.get(), ElectricContent.ALUMINUM_CABLE.get(),
                ElectricContent.SUPERCONDUCTING_CABLE.get(), ElectricContent.BATTERY.get());
            ClampedItemPropertyFunction charge = (stack, level, entity, seed) -> BatteryItem.fill(stack);
            ItemProperties.register(ElectricContent.BATTERY.get().asItem(), Constants.id("charge"), charge);
        });
    }
}
