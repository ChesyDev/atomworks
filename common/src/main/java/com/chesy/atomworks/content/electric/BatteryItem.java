package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.content.power.AccumulatorItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Keeps its charge like the accumulator does. */
public class BatteryItem extends BlockItem {
    public BatteryItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static float fill(ItemStack stack) {
        return Mth.clamp(stack.getOrDefault(ElectricContent.STORED_ENERGY.get(), 0) / (float) BatteryBlockEntity.CAPACITY, 0, 1);
    }

    public static ItemStack charged() {
        ItemStack stack = new ItemStack(ElectricContent.BATTERY.get());
        stack.set(ElectricContent.STORED_ENERGY.get(), BatteryBlockEntity.CAPACITY);
        return stack;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return fill(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.max(1, Math.round(13 * fill(stack)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return AccumulatorItem.color(fill(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        int stored = stack.getOrDefault(ElectricContent.STORED_ENERGY.get(), 0);
        if (stored > 0) {
            tooltip.add(Component.translatable("item.atomworks.accumulator.charge", Component.literal(Electricity.format(stored)).withStyle(ChatFormatting.GREEN)).withStyle(ChatFormatting.GRAY));
        }
    }
}
