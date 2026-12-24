package com.chesy.atomworks.compat;

import com.chesy.atomworks.fluid.FluidAmount;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import io.github.fabricators_of_create.porting_lib.fluids.FluidStack;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;

import java.util.List;

public class FabricCreateFluids implements CreateFluids {
    private static final long DROPLETS = FluidConstants.BUCKET / 1000;

    @Override
    public List<List<FluidAmount>> inputs(ProcessingRecipe<?, ?> recipe) {
        return recipe.getFluidIngredients().stream().map(input -> input.getMatchingFluidStacks().stream()
            .map(stack -> new FluidAmount(stack.getFluid(), (int) (input.getRequiredAmount() / DROPLETS))).toList()).toList();
    }

    @Override
    public List<FluidAmount> results(ProcessingRecipe<?, ?> recipe) {
        return recipe.getFluidResults().stream().map(FabricCreateFluids::convert).toList();
    }

    private static FluidAmount convert(FluidStack stack) {
        return new FluidAmount(stack.getFluid(), (int) (stack.getAmount() / DROPLETS));
    }
}
