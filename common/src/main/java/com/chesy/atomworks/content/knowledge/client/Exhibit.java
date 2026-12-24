package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.compat.RecipeViewer;
import com.chesy.atomworks.content.knowledge.Samples;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.platform.ClientServices;
import com.chesy.atomworks.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Something shown in a slot: stacks or fluids that take turns, with a chance if it is a result. */
public final class Exhibit {
    private static final long TURN = 1200;

    private final List<ItemStack> stacks;
    private final List<FluidAmount> fluids;
    private final float chance;

    private Exhibit(List<ItemStack> stacks, List<FluidAmount> fluids, float chance) {
        this.stacks = stacks;
        this.fluids = fluids;
        this.chance = chance;
    }

    public static Exhibit of(ItemStack stack) {
        return items(List.of(stack), 1);
    }

    public static Exhibit items(List<ItemStack> stacks, float chance) {
        return new Exhibit(stacks, List.of(), chance);
    }

    public static Exhibit fluids(List<FluidAmount> fluids) {
        return new Exhibit(List.of(), fluids, 1);
    }

    public boolean isEmpty() {
        return stacks.isEmpty() && fluids.isEmpty();
    }

    public float chance() {
        return chance;
    }

    public List<ItemStack> stacks() {
        return stacks;
    }

    public List<FluidAmount> fluids() {
        return fluids;
    }

    private static <T> T turn(List<T> options) {
        return options.get((int) (Util.getMillis() / TURN % options.size()));
    }

    /** Element of what is shown right now. */
    @Nullable
    public Element element() {
        return !stacks.isEmpty() ? Samples.elementOf(turn(stacks)) : fluids.isEmpty() ? null : Samples.elementOf(turn(fluids).fluid());
    }

    void draw(GuiGraphics graphics, Font font, int x, int y) {
        if (!stacks.isEmpty()) {
            ItemStack stack = turn(stacks);
            graphics.renderItem(stack, x, y);
            graphics.renderItemDecorations(font, stack, x, y);
        } else if (!fluids.isEmpty()) {
            Fluid fluid = turn(fluids).fluid();
            TextureAtlasSprite sprite = ClientServices.CLIENT.fluidSprite(fluid, false);
            int color = ClientServices.CLIENT.fluidColor(fluid);
            graphics.blit(x, y, 0, 16, 16, sprite, (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
        }
    }

    public List<Component> tooltip() {
        List<Component> lines = new ArrayList<>();
        if (!stacks.isEmpty()) {
            lines.addAll(Screen.getTooltipFromItem(Minecraft.getInstance(), turn(stacks)));
        } else if (!fluids.isEmpty()) {
            FluidAmount fluid = turn(fluids);
            lines.add(Services.FLUIDS.name(fluid.fluid()));
            if (fluid.amount() > 0) {
                lines.add(Component.translatable("handbook.atomworks.amount", fluid.amount()).withStyle(ChatFormatting.GRAY));
            }
        }
        if (chance < 1) {
            lines.add(Component.translatable("handbook.atomworks.chance", Math.max(1, Math.round(chance * 100))).withStyle(ChatFormatting.GOLD));
        }
        if (RecipeViewer.isPresent() && !isEmpty()) {
            lines.add(Component.translatable("handbook.atomworks.click").withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    /** Opens the recipe viewer. */
    public void open(boolean uses) {
        if (!stacks.isEmpty()) {
            RecipeViewer.showItem(turn(stacks), uses);
        } else if (!fluids.isEmpty()) {
            RecipeViewer.showFluid(turn(fluids).fluid(), uses);
        }
    }
}
