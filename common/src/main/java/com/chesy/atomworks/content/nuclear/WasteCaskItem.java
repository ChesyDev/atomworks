package com.chesy.atomworks.content.nuclear;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** A sealed cask keeps what is inside when it is moved. */
public class WasteCaskItem extends BlockItem {
    public WasteCaskItem(Block block, Properties properties) {
        super(block, properties);
    }

    static ItemStack contents(ItemStack cask) {
        return cask.getOrDefault(NuclearContent.SEALED_WASTE.get(), ItemContainerContents.EMPTY).copyOne();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        ItemStack inside = contents(stack);
        if (!inside.isEmpty()) {
            tooltip.add(Component.translatable("item.atomworks.waste_cask.contents", inside.getHoverName(), inside.getCount()).withStyle(ChatFormatting.GRAY));
        }
    }
}
