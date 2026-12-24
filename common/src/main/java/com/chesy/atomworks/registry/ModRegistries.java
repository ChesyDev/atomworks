package com.chesy.atomworks.registry;

import com.chesy.atomworks.recipe.MachineRecipeType;

public final class ModRegistries {
    private ModRegistries() {
    }

    /** Blocks have to come before the items that place them. */
    public static void init() {
        ModSounds.init();
        ModComponents.init();
        ModFluids.init();
        MachineRecipeType.init();
        ModItems.init();
        ModBlocks.init();
    }

    public static void initTabs() {
        Tab.init();
    }
}
