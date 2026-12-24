package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.recipe.RecipeInputs;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Goggle lines that tell what a machine is waiting for. */
final class Hints {
    private Hints() {
    }

    /** The recipe a fluid belongs to, no matter if there is enough of it. Works on both sides. */
    @Nullable
    static MachineRecipe recipeFor(@Nullable Level level, MachineRecipeType type, Fluid fluid) {
        if (level == null || fluid == Fluids.EMPTY) {
            return null;
        }
        for (MachineRecipe recipe : RecipeInputs.recipes(level, type)) {
            if (!recipe.fluids().isEmpty() && recipe.fluids().get(0).test(fluid)) {
                return recipe;
            }
        }
        return null;
    }

    static void speed(List<Component> tooltip, MachineRecipe recipe, float speed) {
        if (Math.abs(speed) < recipe.minSpeed()) {
            GoggleText.line(tooltip, "hint_speed", ChatFormatting.GOLD, recipe.minSpeed());
        }
    }

    static void heat(List<Component> tooltip, MachineRecipe recipe, HeatLevel heat) {
        if (!recipe.heat().test(heat)) {
            GoggleText.line(tooltip, "hint_heat", ChatFormatting.GOLD, recipe.heat().displayName());
        }
    }
}
