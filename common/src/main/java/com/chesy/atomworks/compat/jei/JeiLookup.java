package com.chesy.atomworks.compat.jei;

import com.chesy.atomworks.compat.RecipeViewer;
import com.chesy.atomworks.recipe.MachineRecipe;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IPlatformFluidHelper;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/** Opens JEI from the handbook. */
record JeiLookup(IJeiRuntime runtime) implements RecipeViewer.Lookup {
    @Override
    public void showItem(ItemStack stack, boolean uses) {
        show(VanillaTypes.ITEM_STACK, stack, uses);
    }

    @Override
    public void showFluid(Fluid fluid, boolean uses) {
        showFluid(runtime.getJeiHelpers().getPlatformFluidHelper(), fluid, uses);
    }

    private <T> void showFluid(IPlatformFluidHelper<T> helper, Fluid fluid, boolean uses) {
        show(helper.getFluidIngredientType(), AtomworksJei.fluidStack(helper, fluid), uses);
    }

    private <T> void show(IIngredientType<T> type, T ingredient, boolean uses) {
        RecipeIngredientRole role = uses ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT;
        runtime.getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory().createFocus(role, type, ingredient));
    }

    /** Only our own machine recipes have a category we know, for all others the caller shows the result. */
    @Override
    @SuppressWarnings("unchecked")
    public boolean showRecipe(RecipeHolder<?> recipe) {
        if (!(recipe.value() instanceof MachineRecipe machine)) {
            return false;
        }
        IRecipeCategory<RecipeHolder<MachineRecipe>> category = runtime.getRecipeManager().getRecipeCategory(AtomworksJei.type(machine.kind()));
        runtime.getRecipesGui().showRecipes(category, List.of((RecipeHolder<MachineRecipe>) recipe), List.of());
        return true;
    }
}
