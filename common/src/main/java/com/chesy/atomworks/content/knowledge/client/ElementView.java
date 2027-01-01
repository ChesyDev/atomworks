package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.content.knowledge.ElectronShells;
import com.chesy.atomworks.content.knowledge.PeriodicTable;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.fluid.FluidDefinition;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.minecraft.util.Mth;

/** Page of one element: tile, atom, facts, sources and uses. On narrow windows the right side turns into tabs. */
final class ElementView {
    private static final int GAP = 6;
    private static final int ROW = 21;
    private static final int CELL = 19;
    private static final int HEADING = 12;
    private static final int BAR = 7;
    private static final double KELVIN = 273.15;
    private static final String[] TABS = {"handbook.atomworks.tab.facts", "handbook.atomworks.tab.sources", "handbook.atomworks.tab.uses"};

    /** Scroll position of one list. */
    private static final class Scroll {
        private float offset;
        private int x;
        private int y;
        private int width;
        private int height;
        private int contents;

        void place(int x, int y, int width, int height, int contents) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.contents = contents;
            offset = Mth.clamp(offset, 0, Math.max(0, contents - height));
        }

        boolean active() {
            return contents > height;
        }

        boolean move(double mouseX, double mouseY, double amount) {
            if (!active() || mouseX < x || mouseX >= x + width || mouseY < y || mouseY >= y + height) {
                return false;
            }
            offset = Mth.clamp((float) (offset - amount * ROW), 0, contents - height);
            return true;
        }
    }

    private final HitList hits;
    private final AtomPicture atom = new AtomPicture();
    private final Scroll sourceScroll = new Scroll();
    private final Scroll useScroll = new Scroll();
    private HandbookLayout layout;
    private Element element = Element.ALL.get(0);
    private List<Exhibit> forms = List.of();
    private int tab;
    private static boolean celsius = true;

    ElementView(HitList hits) {
        this.hits = hits;
    }

    void resize(HandbookLayout layout) {
        this.layout = layout;
    }

    void show(Element element) {
        this.element = element;
        forms = ElementGuide.forms(element);
        sourceScroll.offset = 0;
        useScroll.offset = 0;
    }

    Element element() {
        return element;
    }

    boolean scroll(double mouseX, double mouseY, double amount) {
        return sourceScroll.move(mouseX, mouseY, amount) || useScroll.move(mouseX, mouseY, amount);
    }

    void draw(GuiCanvas canvas, float seconds) {
        int x = layout.left();
        int y = layout.top() + 1;
        int width = layout.innerWidth();
        int height = layout.innerHeight() - 2;
        sourceScroll.height = 0;
        useScroll.height = 0;
        boolean wide = width >= 380;
        int first = Mth.clamp(width * 26 / 100, 92, 160);
        drawPicture(canvas, x, y, first, height, seconds);
        int next = x + first + GAP;
        if (wide) {
            int second = Mth.clamp(width * 33 / 100, 128, 210);
            drawFacts(canvas, next, y, second, height);
            int third = next + second + GAP;
            int thirdWidth = x + width - third;
            int half = splitHeight(thirdWidth, height);
            drawSources(canvas, third, y, thirdWidth, half);
            drawUses(canvas, third, y + half + 4, thirdWidth, height - half - 4);
            return;
        }
        int rest = x + width - next;
        int tabWidth = (rest - 4) / 3;
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            drawTab(canvas, next + i * (tabWidth + 2), y, tabWidth, I18n.get(TABS[i]), i == tab, button -> tab = index);
        }
        int below = y + WindowFrame.CONTROL + 4;
        int left = height - WindowFrame.CONTROL - 4;
        switch (tab) {
            case 0 -> drawFacts(canvas, next, below, rest, left);
            case 1 -> drawSources(canvas, next, below, rest, left);
            default -> drawUses(canvas, next, below, rest, left);
        }
    }

    /** The sources get what they need, the uses keep at least two rows. */
    private int splitHeight(int width, int height) {
        int cells = Math.max(1, (width - 4 - BAR) / CELL);
        int useRows = Mth.clamp((ElementGuide.uses(element).size() + cells - 1) / cells, 1, 3);
        int uses = HEADING + 6 + useRows * CELL;
        int sources = HEADING + 5 + Math.max(2, ElementGuide.sources(element).size()) * ROW;
        return Math.max(height * 2 / 5, Math.min(height - uses - 4, sources));
    }

    private void drawTab(GuiCanvas canvas, int x, int y, int width, String text, boolean active, IntConsumer click) {
        boolean hovered = hits.add(x, y, width, WindowFrame.CONTROL, click, null);
        canvas.plate(active ? HandbookSprites.NAMEPLATE : hovered ? HandbookSprites.BUTTON_HOVER : HandbookSprites.BUTTON_OFF, x, y, width, WindowFrame.CONTROL);
        String shown = canvas.fit(GuiCanvas.Face.NORMAL, text, width - 4);
        if (active) {
            canvas.text(GuiCanvas.Face.NORMAL, shown, x + (width - canvas.width(GuiCanvas.Face.NORMAL, shown) + 1) / 2, y + 4, Colors.ENGRAVED, false);
        } else {
            canvas.centered(GuiCanvas.Face.NORMAL, shown, x + width / 2, y + 4, Colors.SOFT);
        }
    }

    private void drawPicture(GuiCanvas canvas, int x, int y, int width, int height, float seconds) {
        int tileHeight = Mth.clamp(height * 42 / 100, 66, 110);
        BigTile.draw(canvas, element, x, y, width, tileHeight, Discovery.isFound(element));
        int atomY = y + tileHeight + 4;
        int atomHeight = height - tileHeight - 4;
        canvas.plate(HandbookSprites.INSET, x, atomY, width, atomHeight);
        atom.draw(canvas, element, x + 2, atomY + 2, width - 4, atomHeight - 4, seconds);
        hits.add(x, atomY, width, atomHeight, null, () -> List.of(Component.translatable("handbook.atomworks.shells", shells())));
    }

    private String shells() {
        int[] shells = ElectronShells.of(element.number);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < ElectronShells.count(shells); i++) {
            text.append(i == 0 ? "" : ", ").append(shells[i]);
        }
        return text.toString();
    }

    private void drawFacts(GuiCanvas canvas, int x, int y, int width, int height) {
        int step = Mth.clamp((height - 92) / 7, 11, 16);
        canvas.text(GuiCanvas.Face.NORMAL, canvas.fit(GuiCanvas.Face.NORMAL, element.category.displayName().getString(), width), x, y + 1, Colors.of(element.category));
        int group = PeriodicTable.group(element);
        String place = group == 0 ? I18n.get("handbook.atomworks.period", PeriodicTable.period(element.number)) : I18n.get("handbook.atomworks.group_period", group, PeriodicTable.period(element.number));
        canvas.text(GuiCanvas.Face.NORMAL, place, x, y + 12, Colors.FAINT);
        int rowY = y + 25;
        fact(canvas, x, rowY, width, HandbookSprites.ICON_MASS, "handbook.atomworks.mass", ElementTile.mass(element) + " u");
        rowY += step;
        Sprite state = switch (element.state) {
            case SOLID -> HandbookSprites.ICON_SOLID;
            case LIQUID -> HandbookSprites.ICON_LIQUID;
            case GAS -> HandbookSprites.ICON_GAS;
            case UNKNOWN -> HandbookSprites.ICON_UNKNOWN;
        };
        fact(canvas, x, rowY, width, state, "handbook.atomworks.state", element.state.displayName().getString());
        String danger = danger();
        if (danger != null) {
            hits.add(x, rowY - 2, width, 11, null, () -> List.of(Component.translatable(danger)));
        }
        rowY += step;
        boolean hovered = hits.add(x - 2, rowY - 2, width + 4, step * 2, button -> celsius = !celsius, () -> List.of(Component.translatable("handbook.atomworks.unit")));
        if (hovered) {
            canvas.fill(x - 2, rowY - 2, width + 4, step * 2, 0x24FFFFFF);
        }
        fact(canvas, x, rowY, width, HandbookSprites.ICON_MELTING, "handbook.atomworks.melting", temperature(element.melting));
        rowY += step;
        fact(canvas, x, rowY, width, HandbookSprites.ICON_BOILING, "handbook.atomworks.boiling", temperature(element.boiling));
        rowY += step;
        fact(canvas, x, rowY, width, HandbookSprites.ICON_HALF_LIFE, "handbook.atomworks.half_life", ElementTile.halfLife(element));
        rowY += step;
        drawRadiation(canvas, x, rowY, width);
        rowY += step;
        int formRows = drawForms(canvas, x, y, width, height);
        int factTop = rowY + 2;
        int factBottom = y + height - formRows * CELL - HEADING - 4;
        List<String> lines = canvas.wrap(I18n.get("element.atomworks." + element.id + ".fact"), width);
        for (int i = 0; i < lines.size() && factTop + (i + 1) * 10 <= factBottom; i++) {
            canvas.text(GuiCanvas.Face.NORMAL, lines.get(i), x, factTop + i * 10, Colors.SOFT);
        }
        int dangerTop = factTop + lines.size() * 10 + 4;
        List<String> warning = danger == null ? List.of() : canvas.wrap(I18n.get(danger), width);
        if (dangerTop + warning.size() * 10 <= factBottom) {
            for (int i = 0; i < warning.size(); i++) {
                canvas.text(GuiCanvas.Face.NORMAL, warning.get(i), x, dangerTop + i * 10, Colors.BRASS);
            }
        }
    }

    /** What the pure element does when it leaks, null when it is harmless. */
    private String danger() {
        for (FluidDefinition fluid : FluidDefinition.ALL) {
            if (fluid.id().equals(element.id)) {
                return fluid.flammable() ? "handbook.atomworks.danger.flammable" : fluid.toxic() ? "handbook.atomworks.danger.toxic" : null;
            }
        }
        return null;
    }

    private void fact(GuiCanvas canvas, int x, int y, int width, Sprite icon, String label, String value) {
        canvas.sprite(icon, x, y - 1);
        int valueWidth = canvas.width(GuiCanvas.Face.NORMAL, value) - 1;
        canvas.text(GuiCanvas.Face.NORMAL, canvas.fit(GuiCanvas.Face.NORMAL, I18n.get(label), width - 16 - valueWidth), x + 13, y, Colors.SOFT);
        canvas.text(GuiCanvas.Face.NORMAL, value, x + width - valueWidth, y, Colors.TEXT);
    }

    private static String temperature(double kelvin) {
        if (Double.isNaN(kelvin)) {
            return I18n.get("state.atomworks.unknown");
        }
        double value = celsius ? kelvin - KELVIN : kelvin;
        String number = String.format(Locale.ROOT, Math.abs(value) < 100 ? "%.1f" : "%.0f", value);
        return number + (celsius ? " \u00b0C" : " K");
    }

    private void drawRadiation(GuiCanvas canvas, int x, int y, int width) {
        int level = element.radioactivity;
        canvas.sprite(level > 0 ? HandbookSprites.ICON_RADIATION : HandbookSprites.ICON_RADIATION_OFF, x, y - 1);
        canvas.text(GuiCanvas.Face.NORMAL, I18n.get("handbook.atomworks.radiation"), x + 13, y, Colors.SOFT);
        int bars = 4;
        for (int i = 0; i < bars; i++) {
            int barX = x + width - (bars - i) * 9 + 1;
            canvas.fill(barX, y, 8, 7, 0xFF0E0F14);
            int color = i < level ? Colors.mix(0xFF8FE645, 0xFFFF5E41, i / 3F) : 0xFF2A2F3C;
            canvas.fill(barX + 1, y + 1, 6, 5, color);
            if (i < level) {
                canvas.fill(barX + 1, y + 1, 6, 1, 0x80FFFFFF);
            }
        }
        hits.add(x, y - 2, width, 11, null, () -> List.of(Component.translatable("handbook.atomworks.radiation." + level)));
    }

    /** Samples at the lower end of the facts. Returns the number of rows. */
    private int drawForms(GuiCanvas canvas, int x, int y, int width, int height) {
        int columns = Math.max(1, (width + 1) / CELL);
        int rows = Mth.clamp((forms.size() + columns - 1) / columns, 1, height > 200 ? 3 : 2);
        int top = y + height - rows * CELL + 1;
        WindowFrame.heading(canvas, I18n.get("handbook.atomworks.forms"), x, top - HEADING, width);
        for (int i = 0; i < Math.min(forms.size(), rows * columns); i++) {
            drawSlot(canvas, forms.get(i), x + i % columns * CELL, top + i / columns * CELL);
        }
        return rows;
    }

    private void drawSlot(GuiCanvas canvas, Exhibit exhibit, int x, int y) {
        boolean hovered = hits.add(x, y, exhibit);
        canvas.sprite(exhibit.chance() < 1 ? HandbookSprites.SLOT_CHANCE : HandbookSprites.SLOT, x, y);
        canvas.exhibit(exhibit, x + 1, y + 1);
        if (hovered) {
            canvas.fill(x + 1, y + 1, 16, 16, 0x50FFFFFF);
        }
    }

    private void drawSources(GuiCanvas canvas, int x, int y, int width, int height) {
        WindowFrame.heading(canvas, I18n.get("handbook.atomworks.sources"), x, y + 1, width);
        int top = y + HEADING;
        int space = height - HEADING;
        canvas.plate(HandbookSprites.INSET, x, top, width, space);
        List<ElementGuide.Source> sources = ElementGuide.sources(element);
        if (sources.isEmpty()) {
            empty(canvas, "handbook.atomworks.no_source", x, top, width, space);
            return;
        }
        sourceScroll.place(x + 2, top + 2, width - 4, space - 4, sources.size() * ROW - 1);
        int rowWidth = width - 4 - (sourceScroll.active() ? BAR : 0);
        startList(canvas, sourceScroll);
        for (int i = 0; i < sources.size(); i++) {
            drawSource(canvas, sources.get(i), x + 2, top + 2 + i * ROW - Math.round(sourceScroll.offset), rowWidth);
        }
        endList(canvas, sourceScroll);
    }

    private void drawSource(GuiCanvas canvas, ElementGuide.Source source, int x, int y, int width) {
        boolean hovered = hits.add(x, y, width, ROW - 1, source::open, () -> List.of(Component.literal(source.title())));
        canvas.plate(hovered ? HandbookSprites.ROW_HOVER : HandbookSprites.ROW, x, y, width, ROW - 1);
        canvas.exhibit(source.machine(), x + 2, y + 2);
        if (source.result() == null) {
            hits.add(x + 1, y + 1, source.machine());
            canvas.text(GuiCanvas.Face.NORMAL, canvas.fit(GuiCanvas.Face.NORMAL, source.title(), width - 24), x + 22, y + 2, Colors.TEXT);
            canvas.text(GuiCanvas.Face.NORMAL, canvas.fit(GuiCanvas.Face.NORMAL, source.note(), width - 24), x + 22, y + 11, Colors.FAINT);
            return;
        }
        int resultX = x + width - 18;
        int arrowX = resultX - 14;
        int start = x + 21;
        int space = arrowX - start - 1;
        int shown = Math.min(source.inputs().size(), space / 17);
        boolean more = shown < source.inputs().size();
        if (more) {
            shown = Math.min(shown, (space - 8) / 17);
        }
        int inputX = arrowX - 1 - shown * 17 - (more ? 8 : 0);
        String title = source.title();
        if (inputX - start >= 50) {
            canvas.text(GuiCanvas.Face.NORMAL, canvas.fit(GuiCanvas.Face.NORMAL, title, inputX - start - 3), start + 1, y + 6, Colors.SOFT);
        }
        for (int i = 0; i < shown; i++) {
            Exhibit input = source.inputs().get(i);
            canvas.exhibit(input, inputX + i * 17, y + 2);
            hits.add(inputX + i * 17 - 1, y + 1, input);
        }
        if (more) {
            canvas.text(GuiCanvas.Face.TINY, "+" + (source.inputs().size() - shown), arrowX - 9, y + 8, Colors.SOFT);
        }
        canvas.sprite(HandbookSprites.ICON_ARROW, arrowX + 1, y + 6);
        canvas.exhibit(source.result(), resultX, y + 2);
        hits.add(resultX - 1, y + 1, source.result());
        if (source.result().chance() < 1) {
            canvas.centered(GuiCanvas.Face.TINY, Math.max(1, Math.round(source.result().chance() * 100)) + "%", arrowX + 6, y + 1, Colors.BRASS);
        }
    }

    private void drawUses(GuiCanvas canvas, int x, int y, int width, int height) {
        WindowFrame.heading(canvas, I18n.get("handbook.atomworks.uses"), x, y + 1, width);
        int top = y + HEADING;
        int space = height - HEADING;
        canvas.plate(HandbookSprites.INSET, x, top, width, space);
        List<ElementGuide.Use> uses = ElementGuide.uses(element);
        if (uses.isEmpty()) {
            empty(canvas, "handbook.atomworks.no_use", x, top, width, space);
            return;
        }
        int columns = Math.max(1, (width - 5) / CELL);
        int rows = (uses.size() + columns - 1) / columns;
        if (rows * CELL - 1 > space - 4) {
            columns = Math.max(1, (width - 5 - BAR) / CELL);
            rows = (uses.size() + columns - 1) / columns;
        }
        useScroll.place(x + 2, top + 2, width - 4, space - 4, rows * CELL - 1);
        startList(canvas, useScroll);
        for (int i = 0; i < uses.size(); i++) {
            ElementGuide.Use use = uses.get(i);
            int slotX = x + 2 + i % columns * CELL;
            int slotY = top + 2 + i / columns * CELL - Math.round(useScroll.offset);
            if (slotY + CELL < top || slotY > top + space) {
                continue;
            }
            boolean hovered = hits.add(slotX, slotY, 18, 18, use::open, () -> useTooltip(use));
            canvas.sprite(HandbookSprites.SLOT, slotX, slotY);
            canvas.exhibit(use.result(), slotX + 1, slotY + 1);
            if (hovered) {
                canvas.fill(slotX + 1, slotY + 1, 16, 16, 0x50FFFFFF);
            }
        }
        endList(canvas, useScroll);
    }

    private static List<Component> useTooltip(ElementGuide.Use use) {
        List<Component> lines = new ArrayList<>(use.result().tooltip());
        lines.add(Math.min(1, lines.size()), Component.literal(use.title()).withStyle(style -> style.withColor(Colors.BRASS & 0xFFFFFF)));
        return lines;
    }

    private void empty(GuiCanvas canvas, String key, int x, int y, int width, int height) {
        List<String> lines = canvas.wrap(I18n.get(key), width - 12);
        for (int i = 0; i < lines.size(); i++) {
            canvas.centered(GuiCanvas.Face.NORMAL, lines.get(i), x + width / 2, y + (height - lines.size() * 10) / 2 + i * 10 + 1, Colors.FAINT);
        }
    }

    private void startList(GuiCanvas canvas, Scroll scroll) {
        canvas.clip(scroll.x, scroll.y, scroll.width, scroll.height);
        hits.clip(scroll.y, scroll.y + scroll.height);
    }

    private void endList(GuiCanvas canvas, Scroll scroll) {
        canvas.unclip();
        hits.unclip();
        if (scroll.active()) {
            WindowFrame.scrollBar(canvas, scroll.x + scroll.width - 5, scroll.y, scroll.height, scroll.contents, scroll.offset);
        }
    }
}
