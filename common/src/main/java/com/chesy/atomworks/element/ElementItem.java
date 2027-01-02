package com.chesy.atomworks.element;

import com.chesy.atomworks.content.nuclear.Decay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class ElementItem extends Item implements ElementHolder {
    private final Element element;

    public ElementItem(Element element, Properties properties) {
        super(properties);
        this.element = element;
    }

    @Override
    public Element getElement(ItemStack stack) {
        return element;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(describe(element));
        Decay.describe(stack, tooltip);
    }

    public static Component describe(Element element) {
        return Component.literal(element.symbol).withStyle(style -> style.withColor(element.category.color))
            .append(Component.literal(" " + element.number + " ").withStyle(ChatFormatting.GRAY))
            .append(element.category.displayName().withStyle(ChatFormatting.DARK_GRAY));
    }
}
