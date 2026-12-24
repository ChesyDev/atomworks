package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.element.ElementHolder;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Small element symbol in the lower left corner of element items. It moves to the upper corner when a count of two digits needs the space. */
public final class SymbolOverlay {
    private static final int OUTLINE = 0xFF14161D;
    private static final Map<Element, FormattedCharSequence> SYMBOLS = new HashMap<>();

    private SymbolOverlay() {
    }

    public static void draw(GuiGraphics graphics, Font font, ItemStack stack, int x, int y, @Nullable String text) {
        if (!ModConfig.symbolsOnItems || !(stack.getItem() instanceof ElementHolder holder)) {
            return;
        }
        Element element = holder.getElement(stack);
        if (element == null) {
            return;
        }
        boolean crowded = text == null ? stack.getCount() > 9 : text.length() > 1;
        int top = crowded ? y : y + 11;
        GuiCanvas.Face face = GuiCanvas.Face.TINY;
        FormattedCharSequence symbol = SYMBOLS.computeIfAbsent(element, key -> face.apply(key.symbol).getVisualOrderText());
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        font.drawInBatch8xOutline(symbol, x, top + face.shift, 0xFF000000 | Colors.light(element.category), OUTLINE, graphics.pose().last().pose(), graphics.bufferSource(), LightTexture.FULL_BRIGHT);
        graphics.flush();
        graphics.pose().popPose();
    }
}
