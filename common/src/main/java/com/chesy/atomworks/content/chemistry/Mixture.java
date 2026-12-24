package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.storage.MachineTank;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.List;

/** Amount and mean colour of all liquids or all gases in a vessel. Both change smoothly, so it is only useful on the client. */
final class Mixture {
    private static final int WATER = 0x3F76E4;
    private static final int LAVA = 0xE8651C;
    private static final float BLEND = 0.12f;

    private final boolean gases;
    private final LerpedFloat amount = LerpedFloat.linear();
    private Fluid main = Fluids.EMPTY;
    private float red;
    private float green;
    private float blue;

    Mixture(boolean gases) {
        this.gases = gases;
    }

    void tick(List<MachineTank> tanks) {
        int total = 0;
        int most = 0;
        float r = 0;
        float g = 0;
        float b = 0;
        Fluid largest = Fluids.EMPTY;
        for (MachineTank tank : tanks) {
            if (tank.isEmpty() || ChemicalFluid.isGas(tank.fluid()) != gases) {
                continue;
            }
            int color = color(tank.fluid());
            total += tank.amount();
            r += tank.amount() * Mth.square(color >> 16 & 255);
            g += tank.amount() * Mth.square(color >> 8 & 255);
            b += tank.amount() * Mth.square(color & 255);
            if (tank.amount() > most) {
                most = tank.amount();
                largest = tank.fluid();
            }
        }
        if (total > 0) {
            float blend = main == Fluids.EMPTY ? 1 : BLEND;
            red = Mth.lerp(blend, red, Mth.sqrt(r / total));
            green = Mth.lerp(blend, green, Mth.sqrt(g / total));
            blue = Mth.lerp(blend, blue, Mth.sqrt(b / total));
            main = largest;
        }
        amount.chase(total, 0.15, LerpedFloat.Chaser.EXP);
        amount.tickChaser();
        if (total == 0 && amount.getValue() < 1) {
            main = Fluids.EMPTY;
        }
    }

    static int color(Fluid fluid) {
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        if (definition != null) {
            return definition.color();
        }
        return fluid.isSame(Fluids.WATER) ? WATER : fluid.isSame(Fluids.LAVA) ? LAVA : 0xFFFFFF;
    }

    /** The fluid with the largest share, it gives the texture. Empty when nothing is inside. */
    Fluid main() {
        return main;
    }

    int color() {
        return Math.round(red) << 16 | Math.round(green) << 8 | Math.round(blue);
    }

    /** Smooth sum of all amounts in mB. */
    float amount(float partialTicks) {
        return amount.getValue(partialTicks);
    }
}
