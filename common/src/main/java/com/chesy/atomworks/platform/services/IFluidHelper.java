package com.chesy.atomworks.platform.services;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.registry.RegistryHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;

public interface IFluidHelper {
    RegistryHandler<ChemicalFluid> register(FluidDefinition definition);

    Component name(Fluid fluid);
}
