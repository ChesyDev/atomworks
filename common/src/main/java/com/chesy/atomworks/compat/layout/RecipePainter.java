package com.chesy.atomworks.compat.layout;

import com.chesy.atomworks.compat.layout.RecipeLayout.Arrow;
import com.chesy.atomworks.compat.layout.RecipeLayout.Label;
import com.chesy.atomworks.compat.layout.RecipeLayout.Link;
import com.chesy.atomworks.compat.layout.RecipeLayout.Stat;
import com.chesy.atomworks.content.knowledge.client.Colors;
import com.chesy.atomworks.content.knowledge.client.GuiCanvas;
import com.chesy.atomworks.content.knowledge.client.GuiCanvas.Face;
import com.chesy.atomworks.content.knowledge.client.HandbookSprites;
import com.chesy.atomworks.content.knowledge.client.Sprite;
import com.chesy.atomworks.recipe.MachineRecipe;
import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.Mth;

import java.lang.ref.SoftReference;
import java.util.List;

/**
 * Draws a {@link RecipeLayout}. A recipe viewer calls draw first, then it draws the ingredients at the slots, and drawLabels at the end.
 * The pose has to start at the upper left corner of the recipe.
 */
public final class RecipePainter {
    private static final int REMEMBERED = 24;
    private static final int LABEL_DEPTH = 260;
    private static final int STAT_GAP = 9;
    private static final int STAT_MARGIN = 5;
    private static final int LABEL_BACK = 0xB0101218;
    private static final int GLASS = 0x33FFFFFF;
    private static final Reference2ObjectLinkedOpenHashMap<MachineRecipe, RecipePainter> PAINTERS = new Reference2ObjectLinkedOpenHashMap<>();

    private final RecipeLayout layout;
    /** Soft, so a world that was left does not stay in memory. */
    private SoftReference<MachineStage> stage = new SoftReference<>(null);

    private RecipePainter(RecipeLayout layout) {
        this.layout = layout;
    }

    /** The last ones are kept, so machines go on running when a page is drawn again. */
    public static synchronized RecipePainter of(MachineRecipe recipe) {
        RecipePainter painter = PAINTERS.getAndMoveToLast(recipe);
        if (painter == null) {
            painter = new RecipePainter(RecipeLayout.of(recipe));
            PAINTERS.putAndMoveToLast(recipe, painter);
            if (PAINTERS.size() > REMEMBERED) {
                PAINTERS.removeFirst();
            }
        }
        return painter;
    }

    public RecipeLayout layout() {
        return layout;
    }

    /** Panel, slots, arrows, the running machine and the status line. */
    public void draw(GuiGraphics graphics) {
        MachineStage machine = stage();
        GuiCanvas canvas = new GuiCanvas(graphics);
        canvas.plate(HandbookSprites.INSET, 0, 0, layout.width(), layout.height());
        drawGround(canvas);
        layout.links().forEach(link -> drawLink(canvas, link));
        float progress = machine == null ? 0 : machine.progress();
        layout.arrows().forEach(arrow -> drawArrow(canvas, arrow, progress));
        for (LayoutSlot slot : layout.slots()) {
            Sprite sprite = slot.role() == LayoutSlot.Role.CATALYST ? HandbookSprites.SLOT_BRASS : slot.chance() < 1 ? HandbookSprites.SLOT_CHANCE : HandbookSprites.SLOT;
            canvas.sprite(sprite, slot.x() - 1, slot.y() - 1);
        }
        layout.labels().forEach(label -> drawLabel(canvas, label));
        drawStats(canvas);
        canvas.flush();
        if (machine != null) {
            machine.draw(graphics, layout.machine());
        }
    }

    /** Amounts and chances on top of the ingredients. */
    public void drawLabels(GuiGraphics graphics) {
        layout.slots().forEach(slot -> drawLabel(graphics, slot, slot.x(), slot.y()));
    }

    /** The label of a single slot, for viewers that draw every slot on its own. */
    public static void drawLabel(GuiGraphics graphics, LayoutSlot slot, int x, int y) {
        if (!slot.isFluid() && slot.chance() >= 1) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, LABEL_DEPTH);
        GuiCanvas canvas = new GuiCanvas(graphics);
        if (slot.isFluid()) {
            String amount = ViewerText.amount(slot.fluids().get(0).amount());
            corner(canvas, amount, x + 16 - canvas.inkWidth(Face.TINY, amount), y + 11, Colors.TEXT);
        }
        if (slot.chance() < 1) {
            corner(canvas, ViewerText.chance(slot.chance()), x, y, Colors.BRASS);
        }
        canvas.flush();
        graphics.pose().popPose();
    }

    /** Small text with a dark back, because some fluids are nearly white. */
    private static void corner(GuiCanvas canvas, String text, int x, int y, int color) {
        canvas.fill(x - 1, y - 1, canvas.inkWidth(Face.TINY, text) + 2, 7, LABEL_BACK);
        canvas.text(Face.TINY, text, x, y, color, false);
    }

    /** Explains the entry of the status line below the mouse. Empty everywhere else. */
    public List<Component> tooltip(double mouseX, double mouseY) {
        if (mouseY < layout.height() - RecipeLayout.STATUS || mouseY >= layout.height()) {
            return List.of();
        }
        int gap = statGap();
        int x = statStart(gap);
        for (Stat stat : layout.stats()) {
            int width = width(stat);
            if (mouseX >= x - 2 && mouseX < x + width + 2) {
                return stat.tooltip();
            }
            x += width + gap;
        }
        return List.of();
    }

    private MachineStage stage() {
        ClientLevel level = Minecraft.getInstance().level;
        MachineStage current = stage.get();
        if (level == null) {
            return null;
        }
        if (current == null || !current.belongsTo(level)) {
            current = new MachineStage(layout.recipe(), level);
            stage = new SoftReference<>(current);
        }
        return current;
    }

    /** Light and shadow below the machine. */
    private void drawGround(GuiCanvas canvas) {
        RecipeLayout.Machine machine = layout.machine();
        Sprite glow = HandbookSprites.DISC_GLOW;
        float size = Mth.clamp(machine.scale() * 1.9F, 40, 56);
        canvas.stretched(glow, machine.x() - size / 2, machine.floor() - size * 0.72F, size, size * 0.86F, GLASS);
        Sprite shadow = HandbookSprites.MACHINE_SHADOW;
        float width = machine.scale() * 1.7F;
        float height = width * 0.27F;
        canvas.stretched(shadow, machine.x() - width / 2, machine.floor() - height / 2, width, height, GuiCanvas.WHITE);
    }

    private static void drawLink(GuiCanvas canvas, Link link) {
        canvas.fill(link.fromX(), link.y(), link.toX() - link.fromX(), 1, Colors.FAINT);
        if (link.number() > 0) {
            canvas.text(Face.TINY, String.valueOf(link.number()), link.fromX() + 1, link.y() - 6, Colors.SOFT);
        }
    }

    private static void drawArrow(GuiCanvas canvas, Arrow arrow, float progress) {
        if (arrow.small()) {
            canvas.mirrored(HandbookSprites.ICON_ARROW, arrow.x(), arrow.y(), arrow.mirrored(), false);
            return;
        }
        canvas.sprite(HandbookSprites.PROGRESS, arrow.x(), arrow.y());
        float part = Mth.clamp((progress - arrow.from()) / (arrow.to() - arrow.from()), 0, 1);
        canvas.cropped(HandbookSprites.PROGRESS_FULL, arrow.x(), arrow.y(), Math.round(part * RecipeLayout.ARROW_WIDTH));
    }

    private static void drawLabel(GuiCanvas canvas, Label label) {
        String text = label.text().getString();
        canvas.centered(Face.NORMAL, text, label.x(), label.y(), color(label.text()));
    }

    private void drawStats(GuiCanvas canvas) {
        int top = layout.height() - RecipeLayout.STATUS;
        canvas.fill(3, top, layout.width() - 6, 1, Colors.LINE);
        int gap = statGap();
        int x = statStart(gap);
        for (Stat stat : layout.stats()) {
            Sprite icon = icon(stat);
            canvas.sprite(icon, x, top + 7 - icon.height() / 2);
            canvas.text(Face.NORMAL, stat.text().getString(), x + icon.width() + 2, top + 3, color(stat.text()));
            x += width(stat) + gap;
        }
    }

    private int statWidth() {
        return layout.stats().stream().mapToInt(RecipePainter::width).sum();
    }

    /** Long numbers move closer together. */
    private int statGap() {
        int gaps = layout.stats().size() - 1;
        return gaps < 1 ? 0 : Math.min(STAT_GAP, (layout.width() - 2 * STAT_MARGIN - statWidth()) / gaps);
    }

    private int statStart(int gap) {
        return (layout.width() - statWidth() - gap * (layout.stats().size() - 1)) / 2;
    }

    private static int width(Stat stat) {
        return icon(stat).width() + 2 + Minecraft.getInstance().font.width(stat.text().getString());
    }

    private static int color(Component text) {
        TextColor color = text.getStyle().getColor();
        return color == null ? Colors.TEXT : 0xFF000000 | color.getValue();
    }

    private static Sprite icon(Stat stat) {
        return switch (stat.icon()) {
            case TIME -> HandbookSprites.ICON_TIME;
            case SPEED -> HandbookSprites.ICON_SPEED;
            case HEAT -> HandbookSprites.ICON_FLAME;
            case ENERGY -> HandbookSprites.ICON_ENERGY;
            case BEAM -> HandbookSprites.ICON_BEAM;
            case FLUX -> HandbookSprites.ICON_FLUX;
        };
    }
}
