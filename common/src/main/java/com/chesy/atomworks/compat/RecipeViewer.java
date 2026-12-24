package com.chesy.atomworks.compat;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Door to an installed recipe viewer. The plugins register themselves, so nothing here loads their classes. */
public final class RecipeViewer {
    public interface Lookup {
        /** Shows how to make the item, or what it is used for. */
        void showItem(ItemStack stack, boolean uses);

        void showFluid(Fluid fluid, boolean uses);

        /** Shows one recipe. False if the viewer does not know it. */
        boolean showRecipe(RecipeHolder<?> recipe);
    }

    @Nullable
    private static Lookup lookup;

    private RecipeViewer() {
    }

    /** Pass null when the viewer shuts down. */
    public static void register(@Nullable Lookup viewer) {
        lookup = viewer;
    }

    public static boolean isPresent() {
        return lookup != null;
    }

    public static void showItem(ItemStack stack, boolean uses) {
        if (lookup != null && !stack.isEmpty()) {
            lookup.showItem(stack, uses);
        }
    }

    public static void showFluid(Fluid fluid, boolean uses) {
        if (lookup != null) {
            lookup.showFluid(fluid, uses);
        }
    }

    public static boolean showRecipe(RecipeHolder<?> recipe) {
        return lookup != null && lookup.showRecipe(recipe);
    }
}
