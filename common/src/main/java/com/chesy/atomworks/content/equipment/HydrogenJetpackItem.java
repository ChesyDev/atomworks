package com.chesy.atomworks.content.equipment;

import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/** Chest item with two hydrogen tanks. {@link JetpackFlight} burns the gas, the client moves its own player. */
public class HydrogenJetpackItem extends ArmorItem implements FluidContainerItem {
    public static final int CAPACITY = 4000;

    public HydrogenJetpackItem(ArmorMaterial material, Properties properties) {
        super(material, Type.CHESTPLATE, properties);
    }

    public static boolean isFuel(Fluid fluid) {
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        return definition != null && definition.id().equals("hydrogen");
    }

    /** The jetpack on the back or an empty stack. */
    public static ItemStack worn(LivingEntity entity) {
        ItemStack stack = entity.getItemBySlot(EquipmentSlot.CHEST);
        return stack.getItem() instanceof HydrogenJetpackItem ? stack : ItemStack.EMPTY;
    }

    @Override
    public int capacity() {
        return CAPACITY;
    }

    @Override
    public boolean accepts(Fluid fluid) {
        return isFuel(fluid);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return FluidContainerItem.amount(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return FluidContainerItem.barWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return FluidContainerItem.color(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        FluidContainerItem.describe(stack, tooltip, true);
    }
}
