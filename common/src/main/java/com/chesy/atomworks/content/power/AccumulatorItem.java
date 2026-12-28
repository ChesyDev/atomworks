package com.chesy.atomworks.content.power;

import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Keeps the charge of a broken accumulator and shows it as a bar below the icon. */
public class AccumulatorItem extends BlockItem {
    private static final String CHARGE = "Charge";

    public AccumulatorItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static float fill(ItemStack stack) {
        return Mth.clamp(charge(stack) / (float) AccumulatorBlockEntity.CAPACITY, 0, 1);
    }

    public static ItemStack charged() {
        ItemStack stack = new ItemStack(PowerContent.ACCUMULATOR.get());
        setCharge(stack, AccumulatorBlockEntity.CAPACITY);
        return stack;
    }

    /** Charge in stress units times ticks. */
    public static int charge(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(CHARGE);
    }

    public static void setCharge(ItemStack stack, int charge) {
        stack.getOrCreateTag().putInt(CHARGE, charge);
    }

    /** Red when almost empty, then amber, then green. */
    public static int color(float fill) {
        return fill <= 0.25f ? 0xFF5E41 : fill <= 0.5f ? 0xFFC93F : 0x8FE645;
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
        return color(fill(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        float fill = fill(stack);
        if (fill > 0) {
            tooltip.add(Component.translatable("item.atomworks.accumulator.charge", Component.literal(Mth.ceil(fill * 100) + "%").withStyle(ChatFormatting.GREEN)).withStyle(ChatFormatting.GRAY));
        }
    }
}
