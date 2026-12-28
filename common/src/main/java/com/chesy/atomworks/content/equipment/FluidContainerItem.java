package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.fluid.ItemFluid;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/** Item with its own tank. The contents are in the fluid_contents component. */
public interface FluidContainerItem {
    String[] HAZARDS = {"flammable", "toxic", "corrosive", "oxidizer", "cryogenic", "radioactive"};
    int[] HAZARD_COLORS = {0xFF8A3C, 0x9BE05A, 0xE8D84C, 0xFF5C6C, 0x8FD8FF, 0xC8F04A};

    int capacity();

    default boolean accepts(Fluid fluid) {
        return true;
    }

    static float fill(ItemStack stack) {
        return stack.getItem() instanceof FluidContainerItem item ? Mth.clamp(ItemFluid.get(stack).amount() / (float) item.capacity(), 0, 1) : 0;
    }

    static int amount(ItemStack stack) {
        return ItemFluid.get(stack).amount();
    }

    /** Color of the contents without alpha, works on both sides. */
    static int color(ItemStack stack) {
        return GasParticleOptions.of(ItemFluid.get(stack).fluid()).color();
    }

    /** Takes fluid out of the stack, players in creative mode never run dry. */
    static void drain(ItemStack stack, int amount, @org.jetbrains.annotations.Nullable Player player) {
        FluidAmount contents = ItemFluid.get(stack);
        if (!contents.isEmpty() && (player == null || !player.getAbilities().instabuild)) {
            ItemFluid.set(stack, new FluidAmount(contents.fluid(), contents.amount() - amount));
        }
    }

    static ItemStack filled(ItemStack stack, Fluid fluid) {
        ItemFluid.set(stack, new FluidAmount(fluid, ((FluidContainerItem) stack.getItem()).capacity()));
        return stack;
    }

    static int barWidth(ItemStack stack) {
        return Mth.clamp(Math.round(fill(stack) * 13), amount(stack) > 0 ? 1 : 0, 13);
    }

    /** Contents, amount and formula in one line, then the hazards. */
    static void describe(ItemStack stack, List<Component> tooltip, boolean withName) {
        FluidAmount contents = ItemFluid.get(stack);
        int capacity = ((FluidContainerItem) stack.getItem()).capacity();
        if (contents.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.atomworks.tank_empty", capacity).withStyle(ChatFormatting.GRAY));
            return;
        }
        FluidDefinition definition = ChemicalFluid.definitionOf(contents.fluid());
        MutableComponent line = Component.empty();
        if (withName) {
            line.append(Services.FLUIDS.name(contents.fluid()).copy().withStyle(style -> style.withColor(color(stack)))).append(" ");
        }
        line.append(Component.translatable("tooltip.atomworks.tank", contents.amount(), capacity).withStyle(ChatFormatting.GRAY));
        if (definition != null && !definition.formula().isEmpty()) {
            line.append(Component.literal("  " + Formula.pretty(definition.formula())).withStyle(ChatFormatting.DARK_AQUA));
        }
        tooltip.add(line);
        if (definition == null || definition.hazards().isEmpty()) {
            return;
        }
        MutableComponent hazards = Component.empty();
        for (int i = 0; i < HAZARDS.length; i++) {
            int color = HAZARD_COLORS[i];
            if (definition.hazards().contains(HAZARDS[i])) {
                hazards.append(hazards.getSiblings().isEmpty() ? "" : "  ").append(Component.translatable("hazard.atomworks." + HAZARDS[i]).withStyle(style -> style.withColor(color)));
            }
        }
        tooltip.add(hazards);
    }
}
