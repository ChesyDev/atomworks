package com.chesy.atomworks.machine;

import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Lines for the engineer's goggles in the style of Create. */
public final class GoggleText {
    private static final int BAR = 20;

    private GoggleText() {
    }

    public static LangBuilder lang() {
        return new LangBuilder("atomworks");
    }

    public static void header(List<Component> tooltip, Component title) {
        lang().add(title.copy()).forGoggles(tooltip);
    }

    public static void line(List<Component> tooltip, String key, ChatFormatting style, Object... args) {
        lang().add(Component.translatable("goggles.atomworks." + key, args).withStyle(style)).forGoggles(tooltip, 1);
    }

    /** Text for a machine that waits for something, see MachineBlockEntity.addWaitReasons. */
    public static Component reason(String key, Object... args) {
        return Component.translatable("goggles.atomworks." + key, args).withStyle(ChatFormatting.GOLD);
    }

    public static void line(List<Component> tooltip, Component text) {
        lang().add(text.copy()).forGoggles(tooltip, 1);
    }

    public static void contents(List<Component> tooltip, List<MachineTank> tanks, MachineInventory inventory) {
        boolean empty = true;
        for (MachineTank tank : tanks) {
            if (!tank.isEmpty()) {
                tank(tooltip, tank);
                empty = false;
            }
        }
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && inventory.role(slot) == MachineInventory.Role.CATALYST) {
                line(tooltip, "catalyst", ChatFormatting.GRAY, stack.getHoverName().copy().withStyle(ChatFormatting.AQUA));
                empty = false;
            } else if (!stack.isEmpty()) {
                line(tooltip, stack.getHoverName().copy().withStyle(ChatFormatting.GRAY).append(Component.literal(" x" + stack.getCount()).withStyle(ChatFormatting.GREEN)));
                empty = false;
            }
        }
        if (empty) {
            line(tooltip, "empty", ChatFormatting.DARK_GRAY);
        }
    }

    public static void tank(List<Component> tooltip, MachineTank tank) {
        line(tooltip, Services.FLUIDS.name(tank.fluid()).copy().withStyle(ChatFormatting.GRAY)
            .append(Component.literal(" " + tank.amount()).withStyle(ChatFormatting.GOLD))
            .append(Component.literal(" / " + tank.capacity() + " mB").withStyle(ChatFormatting.DARK_GRAY)));
    }

    public static void progress(List<Component> tooltip, float fraction) {
        int filled = Math.round(fraction * BAR);
        line(tooltip, Component.literal("|".repeat(filled)).withStyle(ChatFormatting.AQUA)
            .append(Component.literal("|".repeat(BAR - filled)).withStyle(ChatFormatting.DARK_GRAY))
            .append(Component.literal(" " + Math.round(fraction * 100) + "%").withStyle(ChatFormatting.GRAY)));
    }
}
