package com.chesy.atomworks.platform;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.platform.services.IFluidHelper;
import com.chesy.atomworks.registry.RegistryHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

public class FabricFluidHelper implements IFluidHelper {
    @Override
    public RegistryHandler<ChemicalFluid> register(FluidDefinition definition) {
        RegistryHandler<ChemicalFluid> fluid = Services.REGISTRY.register(Registries.FLUID, definition.id(), () -> new ChemicalFluid(definition));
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
