package com.chesy.atomworks.platform;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.platform.services.IFluidHelper;
import com.chesy.atomworks.registry.RegistryHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class NeoForgeFluidHelper implements IFluidHelper {
    private static class TypedFluid extends ChemicalFluid {
        private final Supplier<FluidType> type;

        TypedFluid(FluidDefinition definition, Supplier<FluidType> type) {
            super(definition);
            this.type = type;
        }

        @Override
        public FluidType getFluidType() {
            return type.get();
        }
    }

    @Override
    public RegistryHandler<ChemicalFluid> register(FluidDefinition definition) {
        RegistryHandler<FluidType> type = Services.REGISTRY.register(NeoForgeRegistries.Keys.FLUID_TYPES, definition.id(), () -> new FluidType(FluidType.Properties.create()
            .descriptionId(definition.translationKey())
            .temperature(definition.temperature())
            .density(definition.isGas() ? -100 : 1000)
            .viscosity(definition.isGas() ? 200 : 1000)));
        return Services.REGISTRY.register(Registries.FLUID, definition.id(), () -> new TypedFluid(definition, type));
    }

    @Override
    public Component name(Fluid fluid) {
        return new FluidStack(fluid, 1).getHoverName();
    }
}
