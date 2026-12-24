package com.chesy.atomworks.compat.emi;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.compat.RecipeViewer;
import com.chesy.atomworks.compat.layout.InfoPages;
import com.chesy.atomworks.compat.layout.MachineCategories;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModComponents;
import com.chesy.atomworks.registry.ModItems;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.EmiRecipeSorting;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;

import java.util.ArrayList;
import java.util.List;

/** Only loaded by EMI, through the annotation on NeoForge and the entrypoint on Fabric. */
@EmiEntrypoint
public class AtomworksEmiPlugin implements EmiPlugin {
    private static class Category extends EmiRecipeCategory {
        private final MachineRecipeType type;

        Category(MachineRecipeType type, EmiStack icon) {
            super(MachineCategories.id(type), icon, icon, EmiRecipeSorting.compareOutputThenInput());
            this.type = type;
        }

        @Override
        public Component getName() {
            return type.displayName();
        }
    }

    private static class Lookup implements RecipeViewer.Lookup {
        @Override
        public void showItem(ItemStack stack, boolean uses) {
            show(EmiStack.of(stack), uses);
        }

        @Override
        public void showFluid(Fluid fluid, boolean uses) {
            show(EmiStack.of(fluid), uses);
        }

        private static void show(EmiStack stack, boolean uses) {
            if (uses) {
                EmiApi.displayUses(stack);
            } else {
                EmiApi.displayRecipes(stack);
            }
        }

        @Override
        public boolean showRecipe(RecipeHolder<?> holder) {
            EmiRecipe recipe = EmiApi.getRecipeManager().getRecipe(holder.id());
            if (recipe != null) {
                EmiApi.displayRecipe(recipe);
            }
            return recipe != null;
        }
    }

    @Override
    public void register(EmiRegistry registry) {
        for (MachineRecipeType type : MachineRecipeType.values()) {
            EmiRecipeCategory category = new Category(type, EmiStack.of(MachineCategories.machine(type)));
            registry.addCategory(category);
            MachineCategories.workstations(type).forEach(stack -> registry.addWorkstation(category, EmiStack.of(stack)));
            for (RecipeHolder<MachineRecipe> holder : registry.getRecipeManager().getAllRecipesFor(type.type())) {
                registry.addRecipe(new MachineEmiRecipe(category, holder.id(), holder.value()));
            }
        }
        // With JEI installed EMI takes over the same pages from there.
        if (!Services.PLATFORM.isModLoaded("jei")) {
            InfoPages.all().forEach(page -> addInfo(registry, page));
        }
        registry.setDefaultComparison(ModItems.get("canister"), Comparison.compareData(AtomworksEmiPlugin::contents));
        RecipeViewer.register(new Lookup());
    }

    private static Fluid contents(EmiStack stack) {
        return stack.getOrDefault(ModComponents.FLUID_CONTENTS.get(), FluidAmount.EMPTY).fluid();
    }

    private static void addInfo(EmiRegistry registry, InfoPages.Page page) {
        List<EmiIngredient> stacks = new ArrayList<>();
        page.fluids().forEach(fluid -> stacks.add(EmiStack.of(fluid)));
        page.items().forEach(stack -> stacks.add(EmiStack.of(stack)));
        registry.addRecipe(new EmiInfoRecipe(stacks, List.of(page.text()), Constants.id("/info/" + page.id())));
    }
}
