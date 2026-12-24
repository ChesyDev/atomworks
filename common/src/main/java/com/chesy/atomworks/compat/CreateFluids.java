package com.chesy.atomworks.compat;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.platform.Services;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import java.util.List;

/** Fluids of Create recipes in mB. The two loaders use different classes and units for them. */
public interface CreateFluids {
    CreateFluids INSTANCE = Services.load(CreateFluids.class);

    /** All options of every fluid input. */
    List<List<FluidAmount>> inputs(ProcessingRecipe<?, ?> recipe);

    List<FluidAmount> results(ProcessingRecipe<?, ?> recipe);
}
