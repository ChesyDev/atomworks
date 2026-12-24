package com.chesy.atomworks.registry;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.platform.Services;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ModFluids {
    private static final Map<String, RegistryHandler<ChemicalFluid>> FLUIDS = new LinkedHashMap<>();

    private ModFluids() {
    }

    static void init() {
        for (FluidDefinition definition : FluidDefinition.ALL) {
            FLUIDS.put(definition.id(), Services.FLUIDS.register(definition));
        }
    }

    public static ChemicalFluid get(String id) {
        RegistryHandler<ChemicalFluid> fluid = FLUIDS.get(id);
        if (fluid == null) {
            throw new IllegalArgumentException("Unknown fluid " + id);
        }
        return fluid.get();
    }

    public static Collection<RegistryHandler<ChemicalFluid>> all() {
        return Collections.unmodifiableCollection(FLUIDS.values());
    }
}
