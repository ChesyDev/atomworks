package com.chesy.atomworks.compat.rei;

import com.chesy.atomworks.compat.layout.LayoutSlot;
import com.chesy.atomworks.compat.layout.RecipeLayout;
import com.chesy.atomworks.compat.layout.ViewerText;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.recipe.MachineRecipe;
import dev.architectury.fluid.FluidStack;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class MachineDisplay extends BasicDisplay {
    private final MachineRecipe recipe;

    MachineDisplay(RecipeHolder<MachineRecipe> holder) {
        super(new ArrayList<>(), new ArrayList<>(), Optional.of(holder.id()));
        recipe = holder.value();
        RecipeLayout.of(recipe).slots().forEach(slot -> (slot.isOutput() ? outputs : inputs).add(ingredient(slot)));
    }

    MachineRecipe recipe() {
        return recipe;
    }

    /** Entries with the notes of the slot in their tooltip. REI would show fluids in the unit of the loader, so the amount is a note too. */
    static EntryIngredient ingredient(LayoutSlot slot) {
        EntryIngredient.Builder result = EntryIngredient.builder();
        List<Component> notes = new ArrayList<>();
        slot.fluids().stream().limit(1).forEach(fluid -> notes.add(ViewerText.of("mb", ViewerText.number(fluid.amount())).withStyle(ChatFormatting.GRAY)));
        if (slot.chance() < 1) {
            notes.add(ViewerText.of("chance", ViewerText.chance(slot.chance())).withStyle(ChatFormatting.GOLD));
        }
        notes.addAll(slot.notes());
        for (ItemStack stack : slot.items()) {
            result.add(EntryStacks.of(stack).tooltip(notes));
        }
        for (FluidAmount fluid : slot.fluids()) {
            result.add(EntryStacks.of(fluid.fluid(), fluid.amount() * FluidStack.bucketAmount() / 1000).setting(EntryStack.Settings.FLUID_AMOUNT_VISIBLE, false).tooltip(notes));
        }
        return result.build();
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
        return AtomworksReiPlugin.id(recipe.kind());
    }
}
