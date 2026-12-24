package com.chesy.atomworks.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Tells whether any recipe of a type can use an item or fluid. Results are kept for a few seconds per level. */
public final class RecipeInputs {
    private static final int LIFETIME = 200;
    private static final Map<Level, Map<MachineRecipeType, Entry>> CACHE = new WeakHashMap<>();

    private record Entry(long time, List<MachineRecipe> recipes) {
    }

    private RecipeInputs() {
    }

    public static synchronized List<MachineRecipe> recipes(Level level, MachineRecipeType type) {
        Map<MachineRecipeType, Entry> entries = CACHE.computeIfAbsent(level, key -> new EnumMap<>(MachineRecipeType.class));
        Entry entry = entries.get(type);
        long now = level.getGameTime();
        if (entry == null || now - entry.time > LIFETIME || now < entry.time) {
            entry = new Entry(now, type.all(level).stream().map(RecipeHolder::value).toList());
            entries.put(type, entry);
        }
        return entry.recipes;
    }

    public static boolean usesItem(Level level, MachineRecipeType type, ItemStack stack) {
        return recipes(level, type).stream().anyMatch(recipe -> recipe.items().stream().anyMatch(item -> item.test(stack)));
    }

    public static boolean usesCatalyst(Level level, MachineRecipeType type, ItemStack stack) {
        return recipes(level, type).stream().anyMatch(recipe -> recipe.catalyst().map(item -> item.test(stack)).orElse(false));
    }

    public static boolean usesFluid(Level level, MachineRecipeType type, Fluid fluid) {
        return recipes(level, type).stream().anyMatch(recipe -> recipe.fluids().stream().anyMatch(requirement -> requirement.test(fluid)));
    }
}
