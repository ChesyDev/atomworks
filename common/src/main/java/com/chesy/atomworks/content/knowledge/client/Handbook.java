package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.content.knowledge.PeriodicTable;
import com.chesy.atomworks.element.Element;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** The book without the screen around it: which page is open, how it looks and what a click does. */
final class Handbook {
    private static final int PEN = 0xFF262832;

    final HitList hits = new HitList();
    final TableView table = new TableView();
    final ElementView page = new ElementView(hits);
    private final Runnable close;
    private final Runnable turned;
    private HandbookLayout layout;
    private boolean onPage;

    /** Turned is called whenever another page shows up. */
    Handbook(Runnable close, Runnable turned) {
        this.close = close;
        this.turned = turned;
    }

    void resize(int width, int height) {
        layout = HandbookLayout.of(width, height);
        table.resize(layout);
        page.resize(layout);
    }

    boolean onPage() {
        return onPage;
    }

    void open(Element element) {
        page.show(element);
        table.select(element);
        onPage = true;
        turned.run();
    }

    void openTable() {
        onPage = false;
        turned.run();
    }

    /** Next or previous element, the last one is followed by the first. */
    void turn(int steps) {
        open(Element.ALL.get(Math.floorMod(page.element().number - 1 + steps, Element.ALL.size())));
    }

    /** Moves the selection of the table, or turns the page. */
    void move(int columns, int rows) {
        if (onPage) {
            turn(columns + rows);
        } else {
            Element from = table.selected();
            table.select(from == null ? Element.of(1) : PeriodicTable.step(from, columns, rows));
        }
    }

    int searchX() {
        return tubeX() - 4 - searchWidth();
    }

    int searchY() {
        return layout.headY();
    }

    int searchWidth() {
        return Mth.clamp(layout.width() * 24 / 100, 74, 130);
    }

    private int closeX() {
        return layout.x() + layout.width() - 7 - WindowFrame.CONTROL;
    }

    private int tubeWidth() {
        return Mth.clamp(layout.width() * 26 / 100, 84, 150);
    }

    private int tubeX() {
        return closeX() - 4 - tubeWidth();
    }

    /** Seconds run since the book was opened. */
    void draw(GuiCanvas canvas, double mouseX, double mouseY, float seconds, boolean searching) {
        hits.start(mouseX, mouseY);
        WindowFrame.draw(canvas, layout);
        WindowFrame.button(canvas, hits, closeX(), layout.headY(), WindowFrame.CONTROL, HandbookSprites.ICON_CLOSE, false, "", "handbook.atomworks.close", button -> close.run());
        if (onPage) {
            drawPageHead(canvas);
            page.draw(canvas, seconds);
        } else {
            drawTableHead(canvas, searching);
            table.draw(canvas, mouseX, mouseY, seconds * 1000);
        }
    }

    private void drawTableHead(GuiCanvas canvas, boolean searching) {
        int x = layout.x() + 11;
        int y = layout.headY();
        WindowFrame.nameplate(canvas, I18n.get("handbook.atomworks.title"), x, y, searchX() - 6 - x);
        canvas.plate(searching ? HandbookSprites.FIELD_FOCUS : HandbookSprites.FIELD, searchX(), y, searchWidth(), WindowFrame.CONTROL);
        canvas.sprite(HandbookSprites.ICON_SEARCH, searchX() + 4, y + 3);
        int all = Element.ALL.size();
        int found = Discovery.count();
        WindowFrame.tube(canvas, tubeX(), y, tubeWidth(), found / (float) all, I18n.get("handbook.atomworks.progress", found, all));
    }

    private void drawPageHead(GuiCanvas canvas) {
        int y = layout.headY();
        int x = layout.x() + 11;
        WindowFrame.button(canvas, hits, x, y, 19, HandbookSprites.ICON_TABLE, false, "", "handbook.atomworks.back", button -> openTable());
        Element element = page.element();
        int right = closeX() - 4;
        right -= pageButton(canvas, right, y, 1, HandbookSprites.ICON_NEXT) + 2;
        right -= pageButton(canvas, right, y, -1, HandbookSprites.ICON_PREV) + 6;
        WindowFrame.nameplate(canvas, TableView.name(element), x + 23, y, right - x - 23);
        String hint = canvas.fit(GuiCanvas.Face.NORMAL, I18n.get("handbook.atomworks.turn"), layout.width() - 90);
        canvas.text(GuiCanvas.Face.NORMAL, hint, layout.x() + 13, layout.footY() + 3, PEN, false);
        String count = I18n.get("handbook.atomworks.progress", element.number, Element.ALL.size());
        canvas.text(GuiCanvas.Face.NORMAL, count, layout.x() + layout.width() - 12 - canvas.width(GuiCanvas.Face.NORMAL, count), layout.footY() + 3, PEN, false);
    }

    /** Button to a neighbour, right aligned. Returns its width. */
    private int pageButton(GuiCanvas canvas, int right, int y, int steps, Sprite icon) {
        Element neighbour = Element.ALL.get(Math.floorMod(page.element().number - 1 + steps, Element.ALL.size()));
        int width = 32;
        WindowFrame.button(canvas, hits, right - width, y, width, icon, steps > 0, neighbour.symbol, steps > 0 ? "handbook.atomworks.next" : "handbook.atomworks.previous", button -> turn(steps));
        return width;
    }

    /** Returns true if the click was used. */
    boolean click(double mouseX, double mouseY, int button) {
        HitList.Area area = hits.at(mouseX, mouseY);
        if (area != null && area.click() != null) {
            area.click().accept(button);
            return true;
        }
        if (onPage) {
            return false;
        }
        Element.Category lens = table.lensAt(mouseX, mouseY);
        if (lens != null) {
            table.toggle(lens);
            return true;
        }
        Element element = table.elementAt(mouseX, mouseY);
        if (element != null) {
            open(element);
            return true;
        }
        return false;
    }

    boolean scroll(double mouseX, double mouseY, double amount) {
        if (!onPage) {
            return false;
        }
        if (!page.scroll(mouseX, mouseY, amount)) {
            turn(amount > 0 ? -1 : 1);
        }
        return true;
    }

    @Nullable
    HitList.Area areaAt(double mouseX, double mouseY) {
        return hits.at(mouseX, mouseY);
    }
}
