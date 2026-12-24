package com.chesy.atomworks.element;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class ElementBlockItem extends BlockItem implements ElementHolder {
    private final Element element;

    public ElementBlockItem(Element element, Block block, Properties properties) {
        super(block, properties);
        this.element = element;
    }

    @Override
    public Element getElement(ItemStack stack) {
        return element;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(ElementItem.describe(element));
    }
}
