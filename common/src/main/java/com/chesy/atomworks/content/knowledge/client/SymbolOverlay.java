package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.content.equipment.FluidContainerItem;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.element.ElementHolder;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.registry.ModComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Small element symbol in the lower left corner of element items and of canisters that hold an element. It moves to the upper corner when a count of two digits needs the space. */
public final class SymbolOverlay {
    private static final int OUTLINE = 0xFF14161D;
    private static final Map<Element, FormattedCharSequence> SYMBOLS = new HashMap<>();

    private SymbolOverlay() {
    }

    public static void draw(GuiGraphics graphics, Font font, ItemStack stack, int x, int y, @Nullable String text) {
        Element element = ModConfig.symbolsOnItems ? element(stack) : null;
        if (element == null) {
            return;
        }
        boolean crowded = text == null ? stack.getCount() > 9 : text.length() > 1;
        float scale = scale(Minecraft.getInstance().getWindow().getGuiScale());
        GuiCanvas.Face face = GuiCanvas.Face.TINY;
        FormattedCharSequence symbol = SYMBOLS.computeIfAbsent(element, key -> face.apply(key.symbol).getVisualOrderText());
        graphics.pose().pushPose();
        graphics.pose().translate(x, crowded ? y : y + 16 - 5 * scale, 200);
        graphics.pose().scale(scale, scale, 1);
        font.drawInBatch8xOutline(symbol, 0, face.shift, 0xFF000000 | Colors.light(element.category), OUTLINE, graphics.pose().last().pose(), graphics.bufferSource(), LightTexture.FULL_BRIGHT);
        graphics.flush();
        graphics.pose().popPose();
    }

    @Nullable
    private static Element element(ItemStack stack) {
        if (stack.getItem() instanceof ElementHolder holder) {
            return holder.getElement(stack);
        }
        if (stack.getItem() instanceof FluidContainerItem) {
            FluidDefinition definition = ChemicalFluid.definitionOf(ModComponents.fluid(stack).fluid());
            return definition == null ? null : Element.find(definition.id());
        }
        return null;
    }

    /** About two thirds of the normal size, but every pixel of a letter still covers whole pixels of the screen. */
    private static float scale(double guiScale) {
        return (float) (Math.ceil(guiScale * 0.6) / guiScale);
    }
}
