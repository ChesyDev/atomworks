package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.fluid.FluidKind;
import com.chesy.atomworks.registry.ModFluids;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Heat creeps into normal tanks and turns liquid gases back into gas. */
public final class BoilOff {
    static final int GAS_PER_LIQUID = 4;
    private static final int TICKS_PER_MINUTE = 1200;
    /** A single block has one side of surface for a sixth of its volume. */
    private static final float SINGLE_BLOCK = 6;

    private BoilOff() {
    }

    static boolean enabled() {
        return ModConfig.boilOff;
    }

    /** Minutes until half of the liquid is gone from a tank of one block, 0 for everything that does not boil. */
    public static int minutes(Fluid fluid) {
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        if (definition == null || definition.kind() != FluidKind.CRYO) {
            return 0;
        }
        return switch (definition.id()) {
            case "liquid_helium" -> 15;
            case "liquid_hydrogen" -> 20;
            default -> 40;
        };
    }

    /** Large tanks have less surface for their contents, so they stay cold much longer. */
    static int halfLife(Fluid fluid, int width, int height) {
        float surface = 2f * width * width + 4f * width * height;
        return Math.round(minutes(fluid) * TICKS_PER_MINUTE * SINGLE_BLOCK * width * width * height / surface);
    }

    @Nullable
    static Fluid gas(Fluid fluid) {
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        return definition == null ? null : ModFluids.get(definition.id().replace("liquid_", ""));
    }
}
