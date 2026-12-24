package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.element.Element;

/** Places the writing on an element display. All numbers are block pixels from the lower left corner of the tile. */
final class DisplayWriting {
    interface Pen {
        int width(GuiCanvas.Face face, String text);

        /** X and y are the upper left corner of the capitals, scale is block pixels per font pixel. */
        void write(GuiCanvas.Face face, String text, float x, float y, float scale, int color);
    }

    static final float SAMPLE_X = 11.35F;
    static final float SAMPLE_Y = 11.3F;
    static final float SAMPLE_SIZE = 4.6F;
    private static final float LEFT = 2.8F;
    private static final float ROOM = 10.4F;

    private DisplayWriting() {
    }

    static void symbol(Pen pen, Element element, float flash) {
        boolean tail = element.symbol.matches(".*[gpy]");
        pen.write(GuiCanvas.Face.SYMBOL, element.symbol, LEFT, 10.9F, tail ? 0.305F : 0.355F, Colors.mix(Colors.TEXT, GuiCanvas.WHITE, flash));
    }

    static void details(Pen pen, Element element, String name) {
        int color = Colors.light(element.category);
        pen.write(GuiCanvas.Face.NORMAL, Integer.toString(element.number), LEFT, 13.4F, 0.23F, color);
        float scale = Math.min(0.2F, ROOM / pen.width(GuiCanvas.Face.NORMAL, name));
        pen.write(GuiCanvas.Face.NORMAL, name, LEFT, 5.3F, scale, color);
        pen.write(GuiCanvas.Face.TINY, ElementTile.mass(element), LEFT, 3.5F, 0.19F, Colors.alpha(color, 0.8F));
    }
}
