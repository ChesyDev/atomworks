package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.content.knowledge.PeriodicTable;
import com.chesy.atomworks.element.Element;
import net.minecraft.client.resources.language.I18n;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The whole periodic table with its info card and the row of category lenses. */
final class TableView {
    private static final int LENS_STEP = 15;
    /** Milliseconds between two tiles when the lights go on. */
    private static final float WAVE = 4;

    private final List<ElementTile> tiles = new ArrayList<>();
    private HandbookLayout layout;
    @Nullable
    private Element.Category filter;
    @Nullable
    private Element selected;
    private String search = "";

    TableView() {
        Element.ALL.forEach(element -> tiles.add(new ElementTile(element)));
    }

    void resize(HandbookLayout layout) {
        this.layout = layout;
    }

    void search(String text) {
        search = text.trim().toLowerCase(Locale.ROOT);
    }

    void select(@Nullable Element element) {
        selected = element;
    }

    @Nullable
    Element selected() {
        return selected;
    }

    @Nullable
    Element.Category filter() {
        return filter;
    }

    void toggle(@Nullable Element.Category category) {
        filter = filter == category ? null : category;
    }

    /** Best hit of the search, exact symbols and numbers win. */
    @Nullable
    Element firstMatch() {
        if (search.isEmpty()) {
            return null;
        }
        Element best = null;
        for (Element element : Element.ALL) {
            if (element.symbol.toLowerCase(Locale.ROOT).equals(search) || Integer.toString(element.number).equals(search)) {
                return element;
            }
            if (best == null && matches(element)) {
                best = element;
            }
        }
        return best;
    }

    private boolean matches(Element element) {
        return search.isEmpty() || name(element).toLowerCase(Locale.ROOT).contains(search) || element.id.contains(search)
            || element.symbol.toLowerCase(Locale.ROOT).startsWith(search) || Integer.toString(element.number).startsWith(search);
    }

    static String name(Element element) {
        return element.displayName().getString();
    }

    @Nullable
    Element elementAt(double mouseX, double mouseY) {
        return layout.elementAt(mouseX, mouseY);
    }

    @Nullable
    Element.Category lensAt(double mouseX, double mouseY) {
        double dx = mouseX - lensX(0);
        int index = (int) Math.floor(dx / LENS_STEP);
        boolean inside = mouseY >= layout.footY() - 1 && mouseY < layout.footY() + 14 && index >= 0 && index < Element.Category.values().length;
        return inside ? Element.Category.values()[index] : null;
    }

    private int lensX(int index) {
        return layout.x() + 9 + index * LENS_STEP;
    }

    /** Millis is the time since the book was opened. */
    void draw(GuiCanvas canvas, double mouseX, double mouseY, float millis) {
        Element hovered = elementAt(mouseX, mouseY);
        Element marked = search.isEmpty() ? selected : firstMatch();
        Element.Category lens = lensAt(mouseX, mouseY);
        Element.Category active = lens != null ? lens : filter;
        drawTiles(canvas, active, millis);
        drawPlaceholders(canvas);
        if (marked != null) {
            drawRing(canvas, HandbookSprites.RING_SELECT, marked);
        }
        if (hovered != null) {
            drawRing(canvas, HandbookSprites.RING_HOVER, hovered);
        }
        drawCard(canvas, hovered != null ? hovered : lens != null ? null : marked, active);
        drawLenses(canvas, lens, active);
    }

    private void drawTiles(GuiCanvas canvas, @Nullable Element.Category active, float millis) {
        int width = layout.tileWidth() - 1;
        int height = layout.tileHeight() - 1;
        float[] strength = new float[tiles.size()];
        boolean[] lit = new boolean[tiles.size()];
        for (Element element : Element.ALL) {
            int i = element.number - 1;
            strength[i] = matches(element) && (active == null || active == element.category) ? 1 : 0;
            lit[i] = Discovery.isFound(element) && millis >= element.number * WAVE;
            PeriodicTable.Cell cell = PeriodicTable.cell(element);
            int x = layout.column(cell.column());
            int y = layout.row(cell.row());
            tiles.get(i).drawPlate(canvas, x, y, width, height, lit[i], strength[i]);
            float age = (millis - element.number * WAVE) / 260;
            if (lit[i] && age < 1) {
                canvas.fill(x + 1, y + 1, width - 2, height - 2, Colors.alpha(0xFFFFFFFF, 0.6F * (1 - age)));
            }
        }
        for (Element element : Element.ALL) {
            int i = element.number - 1;
            PeriodicTable.Cell cell = PeriodicTable.cell(element);
            tiles.get(i).drawWriting(canvas, layout.column(cell.column()), layout.row(cell.row()), width, height, lit[i], strength[i]);
        }
    }

    /** Marks the two places where the extra rows belong. */
    private void drawPlaceholders(GuiCanvas canvas) {
        int width = layout.tileWidth() - 1;
        int height = layout.tileHeight() - 1;
        boolean full = canvas.inkWidth(GuiCanvas.Face.TINY, "89-103") <= width - 4;
        String[] ranges = full ? new String[]{"57-71", "89-103"} : new String[]{"57+", "89+"};
        for (int i = 0; i < 2; i++) {
            int x = layout.column(2);
            int y = layout.row(5 + i);
            Element.Category category = i == 0 ? Element.Category.LANTHANIDE : Element.Category.ACTINIDE;
            canvas.plate(HandbookSprites.INSET, x + 1, y + 1, width - 2, height - 2);
            canvas.centered(GuiCanvas.Face.TINY, ranges[i], x + width / 2, y + (height - 5) / 2, Colors.dim(category));
        }
    }

    private void drawRing(GuiCanvas canvas, Sprite ring, Element element) {
        PeriodicTable.Cell cell = PeriodicTable.cell(element);
        canvas.plate(ring, layout.column(cell.column()) - 1, layout.row(cell.row()) - 1, layout.tileWidth() + 1, layout.tileHeight() + 1);
    }

    /** Card in the empty middle of the first three periods. */
    private void drawCard(GuiCanvas canvas, @Nullable Element element, @Nullable Element.Category active) {
        int x = layout.column(2) + 5;
        int y = layout.row(0) + 1;
        int width = layout.column(12) - 6 - x;
        int height = layout.row(3) - 5 - y;
        canvas.plate(HandbookSprites.INSET, x, y, width, height);
        if (element == null) {
            drawHint(canvas, x, y, width, height, active);
            return;
        }
        boolean found = Discovery.isFound(element);
        int tileHeight = height - 8;
        int tileWidth = Math.min(tileHeight, width / 3);
        BigTile.draw(canvas, element, x + 4, y + 4, tileWidth, tileHeight, found);
        int textX = x + tileWidth + 11;
        int space = x + width - 4 - textX;
        int step = Math.min(13, (height - 8) / 4);
        int textY = y + 1 + (height - step * 4 + step - 8) / 2;
        canvas.text(GuiCanvas.Face.NORMAL, canvas.fit(GuiCanvas.Face.NORMAL, name(element), space), textX, textY, Colors.TEXT);
        canvas.text(GuiCanvas.Face.NORMAL, canvas.fit(GuiCanvas.Face.NORMAL, element.category.displayName().getString(), space), textX, textY + step, Colors.of(element.category));
        String facts = I18n.get("handbook.atomworks.card", element.state.displayName().getString(), ElementTile.mass(element));
        canvas.text(GuiCanvas.Face.NORMAL, canvas.fit(GuiCanvas.Face.NORMAL, facts, space), textX, textY + step * 2, Colors.SOFT);
        canvas.sprite(found ? HandbookSprites.ICON_FOUND : HandbookSprites.ICON_MISSING, textX, textY + step * 3);
        String state = I18n.get(found ? "handbook.atomworks.found" : "handbook.atomworks.missing");
        canvas.text(GuiCanvas.Face.NORMAL, canvas.fit(GuiCanvas.Face.NORMAL, state, space - 11), textX + 11, textY + step * 3, found ? Colors.GREEN : Colors.FAINT);
    }

    private void drawHint(GuiCanvas canvas, int x, int y, int width, int height, @Nullable Element.Category active) {
        List<String> lines = new ArrayList<>();
        int color = Colors.BRASS;
        if (active != null) {
            lines.add(active.displayName().getString());
            lines.addAll(canvas.wrap(I18n.get("handbook.atomworks.about." + active.name().toLowerCase(Locale.ROOT)), width - 14));
            color = Colors.of(active);
        } else {
            boolean complete = Discovery.count() == Element.ALL.size();
            lines.add(I18n.get(complete ? "handbook.atomworks.complete" : "handbook.atomworks.welcome"));
            lines.addAll(canvas.wrap(I18n.get(complete ? "handbook.atomworks.complete.text" : "handbook.atomworks.welcome.text"), width - 14));
        }
        int step = 10;
        int lineY = y + (height - lines.size() * step - 1) / 2 + 1;
        for (int i = 0; i < lines.size(); i++) {
            canvas.centered(GuiCanvas.Face.NORMAL, lines.get(i), x + width / 2, lineY + i * step + (i > 0 ? 1 : 0), i == 0 ? color : Colors.SOFT);
        }
    }

    private void drawLenses(GuiCanvas canvas, @Nullable Element.Category hovered, @Nullable Element.Category active) {
        int y = layout.footY();
        for (Element.Category category : Element.Category.values()) {
            boolean on = category == active || active == null;
            canvas.sprite(HandbookSprites.gem(category, category == hovered || category == filter), lensX(category.ordinal()), y, on ? GuiCanvas.WHITE : 0xFF7A7F88);
        }
        int textX = lensX(Element.Category.values().length) + 6;
        int right = layout.x() + layout.width() - 17;
        int space = right - textX;
        int found = 0;
        int all = 0;
        for (Element element : Element.ALL) {
            if (active == null || element.category == active) {
                all++;
                found += Discovery.isFound(element) ? 1 : 0;
            }
        }
        String name = active == null ? I18n.get("handbook.atomworks.all") : active.displayName().getString();
        String text = I18n.get("handbook.atomworks.group", name, found, all);
        text = canvas.fit(GuiCanvas.Face.NORMAL, text, space);
        canvas.text(GuiCanvas.Face.NORMAL, text, right - canvas.width(GuiCanvas.Face.NORMAL, text), y + 3, 0xFF262832, false);
    }
}
