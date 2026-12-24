package com.chesy.atomworks.compat.rei;

import com.chesy.atomworks.compat.RecipeViewer;
import com.chesy.atomworks.compat.layout.InfoPages;
import com.chesy.atomworks.compat.layout.MachineCategories;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModComponents;
import com.chesy.atomworks.registry.ModItems;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializerRegistry;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.comparison.ItemComparatorRegistry;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.plugin.client.BuiltinClientPlugin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;

import java.util.ArrayList;
import java.util.List;

/** Only loaded by REI, through its entrypoint on Fabric and an annotated subclass on NeoForge. */
public class AtomworksReiPlugin implements REIClientPlugin {
    private static class Lookup implements RecipeViewer.Lookup {
        @Override
        public void showItem(ItemStack stack, boolean uses) {
            show(EntryStacks.of(stack), uses);
        }

        @Override
        public void showFluid(Fluid fluid, boolean uses) {
            show(EntryStacks.of(fluid), uses);
        }

        private static void show(EntryStack<?> stack, boolean uses) {
            ViewSearchBuilder search = ViewSearchBuilder.builder();
            (uses ? search.addUsagesFor(stack) : search.addRecipesFor(stack)).open();
        }

        /** REI can not open a single recipe, so all recipes of this machine for the same product are shown. */
        @Override
        public boolean showRecipe(RecipeHolder<?> holder) {
            if (!(holder.value() instanceof MachineRecipe recipe)) {
                return false;
            }
            EntryStack<?> product = recipe.results().isEmpty() ? recipe.fluidResults().isEmpty() ? null : EntryStacks.of(recipe.fluidResults().get(0).fluid()) : EntryStacks.of(recipe.results().get(0).stack());
            return product != null && ViewSearchBuilder.builder().addRecipesFor(product).filterCategory(id(recipe.kind())).open();
        }
    }

    static CategoryIdentifier<MachineDisplay> id(MachineRecipeType type) {
        return CategoryIdentifier.of(MachineCategories.id(type));
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        for (MachineRecipeType type : MachineRecipeType.values()) {
            registry.add(new MachineCategory(type));
            MachineCategories.workstations(type).forEach(stack -> registry.addWorkstations(id(type), EntryStacks.of(stack)));
        }
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (MachineRecipeType type : MachineRecipeType.values()) {
            registry.<MachineRecipe, MachineDisplay>registerRecipeFiller(MachineRecipe.class, type.type(), MachineDisplay::new);
        }
        InfoPages.all().forEach(AtomworksReiPlugin::addInfo);
        RecipeViewer.register(new Lookup());
    }

    private static void addInfo(InfoPages.Page page) {
        List<EntryIngredient> subjects = new ArrayList<>();
        page.fluids().forEach(fluid -> subjects.add(EntryIngredients.of(fluid)));
        page.items().forEach(stack -> subjects.add(EntryIngredients.of(stack)));
        subjects.forEach(subject -> BuiltinClientPlugin.getInstance().registerInformation(subject, subject.get(0).asFormattedText(), lines -> {
            lines.add(page.text());
            return lines;
        }));
    }

    @Override
    public void registerDisplaySerializer(DisplaySerializerRegistry registry) {
        for (MachineRecipeType type : MachineRecipeType.values()) {
            registry.registerNotSerializable(id(type));
        }
    }

    /** Canisters with different fluids are different entries. */
    @Override
    public void registerItemComparators(ItemComparatorRegistry registry) {
        registry.register((context, stack) -> BuiltInRegistries.FLUID.getKey(ModComponents.fluid(stack).fluid()).hashCode(), ModItems.get("canister"));
    }
}
