package com.chesy.atomworks.compat.rei;

import com.chesy.atomworks.compat.layout.LayoutSlot;
import com.chesy.atomworks.compat.layout.MachineCategories;
import com.chesy.atomworks.compat.layout.RecipeLayout;
import com.chesy.atomworks.compat.layout.RecipePainter;
import com.chesy.atomworks.recipe.MachineRecipeType;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Slot;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class MachineCategory implements DisplayCategory<MachineDisplay> {
    /** Edge of the recipe frame around the panel. */
    private static final int MARGIN = 4;

    private final MachineRecipeType type;

    MachineCategory(MachineRecipeType type) {
        this.type = type;
    }

    @Override
    public CategoryIdentifier<? extends MachineDisplay> getCategoryIdentifier() {
        return AtomworksReiPlugin.id(type);
    }

    @Override
    public Component getTitle() {
        return type.displayName();
    }

    @Override
    public Renderer getIcon() {
        return EntryStacks.of(MachineCategories.machine(type));
    }

    @Override
    public int getDisplayWidth(MachineDisplay display) {
        return RecipeLayout.WIDTH + 2 * MARGIN;
    }

    @Override
    public int getDisplayHeight() {
        return RecipeLayout.height(type) + 2 * MARGIN;
    }

    @Override
    public List<Widget> setupDisplay(MachineDisplay display, Rectangle bounds) {
        RecipePainter painter = RecipePainter.of(display.recipe());
        int left = bounds.x + MARGIN;
        int top = bounds.y + MARGIN;
        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createRecipeBase(bounds));
        widgets.add(drawing(left, top, painter::draw));
        widgets.add(Widgets.createTooltip(mouse -> {
            List<Component> lines = painter.tooltip(mouse.x - left, mouse.y - top);
            return lines.isEmpty() ? null : Tooltip.create(mouse, lines);
        }));
        for (LayoutSlot slot : painter.layout().slots()) {
            Slot widget = Widgets.createSlot(new Point(left + slot.x(), top + slot.y())).entries(MachineDisplay.ingredient(slot)).disableBackground();
            widgets.add(slot.isOutput() ? widget.markOutput() : widget.markInput());
        }
        widgets.add(drawing(left, top, painter::drawLabels));
        return widgets;
    }

    private static Widget drawing(int left, int top, Consumer<GuiGraphics> content) {
        return Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
            graphics.pose().pushPose();
            graphics.pose().translate(left, top, 0);
            content.accept(graphics);
            graphics.pose().popPose();
        });
    }
}
