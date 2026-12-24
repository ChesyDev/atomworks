package com.chesy.atomworks.content.power;

import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Turns with the heat of a decaying isotope. The sample stays in the input slot until it has become its daughter product. */
public class RadioisotopeGeneratorBlockEntity extends RecipeGeneratorBlockEntity {
    @Nullable
    private Item sampleItem;
    @Nullable
    private Element sample;
    private int glowColor = 0xFF9C2A;
    private float glow;
    private float previousGlow;

    public RadioisotopeGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.DECAY;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of();
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(1, 0, 1);
    }

    @Override
    protected float defaultSpeed() {
        return 16;
    }

    @Override
    protected void serverTick() {
        super.serverTick();
        int heat = running ? heat() : 0;
        if (getBlockState().getValue(RadioisotopeGeneratorBlock.HEAT) != heat) {
            level.setBlock(worldPosition, getBlockState().setValue(RadioisotopeGeneratorBlock.HEAT, heat), Block.UPDATE_CLIENTS);
        }
    }

    /** Element in the input slot. The search through all tags only runs when the item changes. */
    @Nullable
    private Element sample() {
        ItemStack stack = inventory.getItem(0);
        if (stack.getItem() != sampleItem) {
            sampleItem = stack.getItem();
            sample = Element.of(stack);
        }
        return sample;
    }

    private int heat() {
        Element element = sample();
        return element == null ? 2 : Mth.clamp(element.radioactivity, 1, RadioisotopeGeneratorBlock.MAX_HEAT);
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        previousGlow = glow;
        glow = Mth.lerp(0.05f, glow, running ? 0.4f + 0.15f * heat() : 0);
        if (sample() != null) {
            glowColor = sample().color;
        }
        PowerEffects.tick(this);
    }

    /** Strength of the light in the window, 0 is dark and 1 is the strongest isotope. */
    public float glow(float partialTicks) {
        return Mth.lerp(partialTicks, previousGlow, glow);
    }

    /** Colour of the last decaying element as RGB. */
    public int glowColor() {
        return glowColor;
    }

    @Override
    protected void addStatus(List<Component> tooltip) {
        super.addStatus(tooltip);
        if (running && duration > 0) {
            int ticks = Math.round(duration - progress);
            GoggleText.line(tooltip, "decays_in", ChatFormatting.GRAY, Component.literal(StringUtil.formatTickDuration(ticks, 20)).withStyle(ChatFormatting.AQUA));
        }
    }
}
