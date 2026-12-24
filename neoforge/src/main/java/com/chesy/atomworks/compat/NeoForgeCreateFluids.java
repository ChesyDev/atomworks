package com.chesy.atomworks.compat;

import com.chesy.atomworks.fluid.FluidAmount;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;
import java.util.stream.Stream;

public class NeoForgeCreateFluids implements CreateFluids {
    @Override
    public List<List<FluidAmount>> inputs(ProcessingRecipe<?, ?> recipe) {
        return recipe.getFluidIngredients().stream().map(input -> Stream.of(input.getFluids()).map(NeoForgeCreateFluids::convert).toList()).toList();
    }

    @Override
    public List<FluidAmount> results(ProcessingRecipe<?, ?> recipe) {
        return recipe.getFluidResults().stream().map(NeoForgeCreateFluids::convert).toList();
    }

    private static FluidAmount convert(FluidStack stack) {
        return new FluidAmount(stack.getFluid(), stack.getAmount());
    }
}
