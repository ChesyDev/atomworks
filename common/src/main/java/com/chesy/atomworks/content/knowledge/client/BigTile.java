package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.element.Element;

/** Large version of a tile for the card, the element page and the toast. */
final class BigTile {
    private BigTile() {
    }

    static void draw(GuiCanvas canvas, Element element, int x, int y, int width, int height, boolean lit) {
        canvas.plate(HandbookSprites.tile(element.category, lit), x, y, width, height);
        if (lit) {
            int glow = Colors.alpha(Colors.light(element.category), 0.8F);
            canvas.stretched(HandbookSprites.SHINE, x + 2, y + 2, width - 4, height - 4, glow);
        }
        int symbolColor = lit ? Colors.TEXT : Colors.dim(element.category);
        int smallColor = lit ? Colors.light(element.category) : Colors.dim(element.category);
        int middle = x + width / 2;
        int scale = Math.min(3, (height - 32) / 14);
        GuiCanvas.Face face = width >= 34 && height >= 30 ? GuiCanvas.Face.SYMBOL : GuiCanvas.Face.SMALL_SYMBOL;
        if (width >= 62 && scale >= 2) {
            canvas.text(GuiCanvas.Face.NORMAL, Integer.toString(element.number), x + 5, y + 5, smallColor, lit);
            String mass = ElementTile.mass(element);
            canvas.text(GuiCanvas.Face.TINY, mass, x + width - 4 - canvas.width(GuiCanvas.Face.TINY, mass), y + 6, smallColor, lit);
            canvas.enlarged(face, element.symbol, middle - canvas.inkWidth(face, element.symbol) * scale / 2, y + (height - face.height * scale) / 2 + 1, scale, symbolColor);
            String name = TableView.name(element);
            GuiCanvas.Face nameFace = canvas.width(GuiCanvas.Face.NORMAL, name) <= width - 8 ? GuiCanvas.Face.NORMAL : GuiCanvas.Face.TINY;
            canvas.centered(nameFace, name, middle, y + height - (nameFace == GuiCanvas.Face.NORMAL ? 13 : 11), smallColor);
            return;
        }
        boolean footer = height >= 34;
        int edge = footer ? 4 : 3;
        canvas.text(GuiCanvas.Face.TINY, Integer.toString(element.number), x + edge, y + edge, smallColor, lit);
        int top = y + (footer ? 10 : 9);
        int bottom = y + height - (footer ? 11 : 3);
        canvas.centered(face, element.symbol, middle, top + Math.max(0, bottom - top - face.height) / 2, symbolColor);
        if (footer) {
            canvas.centered(GuiCanvas.Face.TINY, ElementTile.mass(element), middle, y + height - 9, smallColor);
        }
    }
}
