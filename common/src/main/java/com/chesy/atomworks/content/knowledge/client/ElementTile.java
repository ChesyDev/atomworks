package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.element.Element;
import net.minecraft.client.resources.language.I18n;

import java.util.Locale;

/** Draws one tile of the table. The amount of writing depends on its size. */
final class ElementTile {
    private final Element element;
    private final String number;
    private final String mass;

    ElementTile(Element element) {
        this.element = element;
        number = Integer.toString(element.number);
        mass = mass(element);
    }

    static String mass(Element element) {
        if (element.radioactivity > 1 || element.mass == Math.rint(element.mass)) {
            return "[" + Math.round(element.mass) + "]";
        }
        String text = String.format(Locale.ROOT, element.mass < 100 ? "%.3f" : "%.2f", element.mass);
        return text.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    /** Turns the short unit of the data file into words. */
    static String halfLife(Element element) {
        if (element.halfLife == null) {
            return I18n.get("handbook.atomworks.stable");
        }
        String[] parts = element.halfLife.split(" ");
        String key = "handbook.atomworks.time." + parts[1];
        String value = parts[1].equals("ky") ? Long.toString(Math.round(Double.parseDouble(parts[0]) * 1000)) : parts[0];
        return I18n.exists(key) ? I18n.get(key, value) : element.halfLife;
    }

    void drawPlate(GuiCanvas canvas, int x, int y, int width, int height, boolean lit, float strength) {
        int shade = Math.round(255 * (0.32F + 0.68F * strength));
        canvas.plate(HandbookSprites.tile(element.category, lit), x, y, width, height, 0xFF000000 | shade << 16 | shade << 8 | shade);
    }

    void drawWriting(GuiCanvas canvas, int x, int y, int width, int height, boolean lit, float strength) {
        float alpha = 0.25F + 0.75F * strength;
        int symbolColor = Colors.alpha(lit ? Colors.TEXT : Colors.dim(element.category), alpha);
        int smallColor = Colors.alpha(lit ? Colors.light(element.category) : Colors.dim(element.category), lit ? alpha : alpha * 0.8F);
        int middle = x + width / 2;
        boolean large = width >= 26 && height >= 23;
        boolean huge = width >= 35 && height >= 34;
        GuiCanvas.Face face = huge ? GuiCanvas.Face.SYMBOL : large ? GuiCanvas.Face.SMALL_SYMBOL : GuiCanvas.Face.NORMAL;
        boolean footer = huge || height >= 29 && large;
        int top = y + (large ? 8 : 9);
        int bottom = y + height - (footer ? 9 : large ? 3 : 2);
        canvas.text(GuiCanvas.Face.TINY, number, x + 3, y + 3, smallColor, lit);
        canvas.centered(face, element.symbol, middle, top + Math.max(0, bottom - top - face.height) / (footer ? 3 : 2), symbolColor);
        if (footer) {
            canvas.centered(GuiCanvas.Face.TINY, mass, middle, y + height - 9, smallColor);
        }
    }
}
