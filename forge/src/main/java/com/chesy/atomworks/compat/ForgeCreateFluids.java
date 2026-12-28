package com.chesy.atomworks.compat;

import com.chesy.atomworks.fluid.FluidAmount;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

public class ForgeCreateFluids implements CreateFluids {
    @Override
    public List<List<FluidAmount>> inputs(ProcessingRecipe<?> recipe) {
        return recipe.getFluidIngredients().stream().map(input -> input.getMatchingFluidStacks().stream()
            .map(stack -> new FluidAmount(stack.getFluid(), input.getRequiredAmount())).toList()).toList();
    }

    @Override
    public List<FluidAmount> results(ProcessingRecipe<?> recipe) {
        return recipe.getFluidResults().stream().map(ForgeCreateFluids::convert).toList();
    }

    private static FluidAmount convert(FluidStack stack) {
        return new FluidAmount(stack.getFluid(), stack.getAmount());
    }
}
