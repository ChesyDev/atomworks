package com.chesy.atomworks.platform;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.platform.services.IFluidHelper;
import com.chesy.atomworks.registry.RegistryHandler;
import io.github.fabricators_of_create.porting_lib.fluids.FluidType;
import io.github.fabricators_of_create.porting_lib.fluids.PortingLibFluids;
import io.github.fabricators_of_create.porting_lib.fluids.extensions.FluidExtension;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

public class FabricFluidHelper implements IFluidHelper {
    /** Create asks every fluid in a tank for its Porting Lib type and crashes without one. */
    private static class TypedFluid extends ChemicalFluid implements FluidExtension {
        private final FluidType type;

        TypedFluid(FluidDefinition definition, FluidType type) {
            super(definition);
            this.type = type;
        }

        @Override
        public FluidType getFluidType() {
            return type;
        }
    }

    @Override
    public RegistryHandler<ChemicalFluid> register(FluidDefinition definition) {
        FluidType type = Registry.register(PortingLibFluids.FLUID_TYPES, Constants.id(definition.id()), new FluidType(FluidType.Properties.create()
            .descriptionId(definition.translationKey())
            .temperature(definition.temperature())
            .density(definition.isGas() ? -100 : 1000)
            .viscosity(definition.isGas() ? 200 : 1000)));
        RegistryHandler<ChemicalFluid> fluid = Services.REGISTRY.register(Registries.FLUID, definition.id(), () -> new TypedFluid(definition, type));
        FluidVariantAttributes.register(fluid.get(), new FluidVariantAttributeHandler() {
            @Override
            public Component getName(FluidVariant variant) {
                return definition.displayName();
            }

            @Override
            public int getTemperature(FluidVariant variant) {
                return definition.temperature();
            }

            @Override
            public int getViscosity(FluidVariant variant, @Nullable Level level) {
                return definition.isGas() ? FluidConstants.WATER_VISCOSITY / 5 : FluidConstants.WATER_VISCOSITY;
            }

            @Override
            public boolean isLighterThanAir(FluidVariant variant) {
                return definition.isGas();
            }
        });
        return fluid;
    }

    @Override
    public Component name(Fluid fluid) {
        return FluidVariantAttributes.getName(FluidVariant.of(fluid));
    }
}
