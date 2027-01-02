package com.chesy.atomworks.content.power;

import com.chesy.atomworks.content.electric.BatteryBlockEntity;
import com.chesy.atomworks.content.electric.ElectricContent;
import com.chesy.atomworks.content.electric.Electricity;
import com.chesy.atomworks.content.electric.GeneratorBlockEntity;
import com.chesy.atomworks.content.electric.MotorBlockEntity;
import com.chesy.atomworks.content.nuclear.FissionCoreBlockEntity;
import com.chesy.atomworks.content.nuclear.NuclearContent;
import com.chesy.atomworks.content.nuclear.ReactorControllerBlockEntity;
import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.RegistryHandler;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Function;
import java.util.function.Supplier;

/** Values that Display Links can read from our reactors and turbines. */
public final class Readouts {
    private Readouts() {
    }

    public static void init() {
        source("core_temperature", () -> NuclearContent.FISSION_CORE_ENTITY.get(), FissionCoreBlockEntity.class, core -> Math.round(core.temperature()) + " °C");
        source("core_flux", () -> NuclearContent.FISSION_CORE_ENTITY.get(), FissionCoreBlockEntity.class, core -> Math.round(core.flux() * 100) + "%");
        source("vessel_temperature", () -> NuclearContent.REACTOR_CONTROLLER_ENTITY.get(), ReactorControllerBlockEntity.class, vessel -> Math.round(vessel.hottest()) + " °C");
        source("vessel_steam", () -> NuclearContent.REACTOR_CONTROLLER_ENTITY.get(), ReactorControllerBlockEntity.class, vessel -> Math.round(vessel.steamRate()) + " mB/s");
        source("vessel_water", () -> NuclearContent.REACTOR_CONTROLLER_ENTITY.get(), ReactorControllerBlockEntity.class, vessel -> Math.round(vessel.water().fill() * 100) + "%");
        source("turbine_output", () -> PowerContent.STEAM_TURBINE_ENTITY.get(), SteamTurbineBlockEntity.class, turbine -> String.format("%,d su", Math.round(turbine.first().output())));
        source("turbine_flow", () -> PowerContent.STEAM_TURBINE_ENTITY.get(), SteamTurbineBlockEntity.class, turbine -> Math.round(turbine.first().flow()) + " mB/s");
        source("generator_output", () -> ElectricContent.GENERATOR_ENTITY.get(), GeneratorBlockEntity.class, generator -> Electricity.rate(generator.output()));
        source("motor_use", () -> ElectricContent.MOTOR_ENTITY.get(), MotorBlockEntity.class, motor -> Electricity.rate(motor.use()));
        source("battery_charge", () -> ElectricContent.BATTERY_ENTITY.get(), BatteryBlockEntity.class, battery -> Math.round(battery.fill() * 100) + "%");
    }

    private static <T extends BlockEntity> void source(String id, Supplier<BlockEntityType<?>> type, Class<T> machine, Function<T, String> value) {
        RegistryHandler<Readout<T>> source = Services.REGISTRY.<DisplaySource, Readout<T>>register(CreateRegistries.DISPLAY_SOURCE, id, () -> new Readout<>(machine, value));
        CommonEvents.SETUP.add(() -> DisplaySource.BY_BLOCK_ENTITY.add(type.get(), source.get()));
    }

    private static class Readout<T extends BlockEntity> extends SingleLineDisplaySource {
        private final Class<T> machine;
        private final Function<T, String> value;

        Readout(Class<T> machine, Function<T, String> value) {
            this.machine = machine;
            this.value = value;
        }

        @Override
        protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
            return machine.isInstance(context.getSourceBlockEntity()) ? Component.literal(value.apply(machine.cast(context.getSourceBlockEntity()))) : EMPTY_LINE.copy();
        }

        @Override
        protected boolean allowsLabeling(DisplayLinkContext context) {
            return true;
        }

        @Override
        public int getPassiveRefreshTicks() {
            return 20;
        }
    }
}
