package com.chesy.atomworks.content.knowledge.client;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntConsumer;

/** Frame, buttons and signs that all pages of the handbook share. */
final class WindowFrame {
    static final int CONTROL = 15;
    private static final int GRID = 8;

    private WindowFrame() {
    }

    static void draw(GuiCanvas canvas, HandbookLayout layout) {
        int x = layout.x();
        int y = layout.y();
        int width = layout.width();
        int height = layout.height();
        canvas.fill(x + 3, y + height, width - 4, 2, 0x50000000);
        canvas.fill(x + width, y + 3, 2, height - 3, 0x50000000);
        canvas.plate(HandbookSprites.FRAME, x, y, width, height);
        Sprite frame = HandbookSprites.FRAME;
        int left = x + frame.left();
        int top = y + frame.top();
        int right = x + width - frame.right();
        int bottom = y + height - frame.bottom();
        for (int gx = left + GRID; gx < right; gx += GRID) {
            canvas.fill(gx, top, 1, bottom - top, Colors.GRID);
        }
        for (int gy = top + GRID; gy < bottom; gy += GRID) {
            canvas.fill(left, gy, right - left, 1, Colors.GRID);
        }
        int size = HandbookSprites.CORNER.width();
        canvas.mirrored(HandbookSprites.CORNER, x, y, false, false);
        canvas.mirrored(HandbookSprites.CORNER, x + width - size, y, true, false);
        canvas.mirrored(HandbookSprites.CORNER, x, y + height - size, false, true);
        canvas.mirrored(HandbookSprites.CORNER, x + width - size, y + height - size, true, true);
    }

    /** Brass sign as wide as its text. Returns the width. */
    static int nameplate(GuiCanvas canvas, String text, int x, int y, int space) {
        String shown = canvas.fit(GuiCanvas.Face.NORMAL, text, space - 14);
        int width = canvas.width(GuiCanvas.Face.NORMAL, shown) + 13;
        canvas.plate(HandbookSprites.NAMEPLATE, x, y, width, CONTROL);
        canvas.text(GuiCanvas.Face.NORMAL, shown, x + 7, y + 4, 0x80FFF3BD, false);
        canvas.text(GuiCanvas.Face.NORMAL, shown, x + 7, y + 3, Colors.ENGRAVED, false);
        return width;
    }

    /** Button with an icon, a short text or both. The icon stands left of the text, or right of it if iconLast is set. */
    static void button(GuiCanvas canvas, HitList hits, int x, int y, int width, @Nullable Sprite icon, boolean iconLast, String text, String tooltip, IntConsumer click) {
        boolean hovered = hits.add(x, y, width, CONTROL, click, tooltip.isEmpty() ? null : () -> List.of(Component.translatable(tooltip)));
        canvas.plate(hovered ? HandbookSprites.BUTTON_HOVER : HandbookSprites.BUTTON, x, y, width, CONTROL);
        int textWidth = text.isEmpty() ? 0 : canvas.inkWidth(GuiCanvas.Face.NORMAL, text);
        int iconWidth = icon == null ? 0 : icon.width() - 1;
        int total = textWidth + iconWidth + (icon != null && textWidth > 0 ? 4 : 0);
        int start = x + (width - total + 1) / 2;
        if (icon != null) {
            canvas.sprite(icon, iconLast ? start + total - iconWidth : start, y + (CONTROL - icon.height() + 2) / 2);
        }
        if (textWidth > 0) {
            canvas.text(GuiCanvas.Face.NORMAL, text, iconLast || icon == null ? start : start + iconWidth + 4, y + 4, Colors.TEXT);
        }
    }

    /** Glass tube that fills up with every found element. */
    static void tube(GuiCanvas canvas, int x, int y, int width, float fill, String text) {
        int inner = width - 14;
        canvas.stretched(HandbookSprites.TUBE_GLASS, x + 7, y, inner, CONTROL, GuiCanvas.WHITE);
        int filled = fill <= 0 ? 0 : Math.max(2, Math.round(inner * fill));
        if (filled > 0) {
            canvas.stretched(HandbookSprites.TUBE_FLUID, x + 7, y + 3, filled, 9, GuiCanvas.WHITE);
            if (filled < inner) {
                canvas.fill(x + 7 + filled - 1, y + 3, 1, 9, 0xFFB4FBFB);
            }
        }
        for (int i = 1; i < 10; i++) {
            canvas.fill(x + 7 + inner * i / 10, y + 10, 1, 2, 0x60FFFFFF);
        }
        canvas.stretched(HandbookSprites.TUBE_SHINE, x + 7, y + 3, inner, 9, GuiCanvas.WHITE);
        canvas.sprite(HandbookSprites.TUBE_LEFT, x, y);
        canvas.sprite(HandbookSprites.TUBE_RIGHT, x + width - 7, y);
        canvas.centered(GuiCanvas.Face.NORMAL, text, x + width / 2, y + 4, Colors.TEXT);
    }

    /** Title of a section with a thin line behind it. */
    static void heading(GuiCanvas canvas, String text, int x, int y, int width) {
        canvas.text(GuiCanvas.Face.NORMAL, text, x, y, Colors.BRASS);
        int end = x + canvas.width(GuiCanvas.Face.NORMAL, text) + 4;
        if (end < x + width) {
            canvas.fill(end, y + 4, x + width - end, 1, 0xFF6C3730);
            canvas.fill(end, y + 3, x + width - end, 1, 0xFFBA8144);
        }
    }

    static void scrollBar(GuiCanvas canvas, int x, int y, int height, int contents, float offset) {
        canvas.plate(HandbookSprites.TRACK, x, y, 5, height);
        int thumb = Math.max(10, height * height / contents);
        int top = Math.round((height - thumb) * offset / (contents - height));
        canvas.plate(HandbookSprites.THUMB, x, y + top, 5, thumb);
    }
}
