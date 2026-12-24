package com.chesy.atomworks.compat.emi;

import com.chesy.atomworks.compat.layout.LayoutSlot;
import com.chesy.atomworks.compat.layout.RecipeLayout;
import com.chesy.atomworks.compat.layout.RecipePainter;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.recipe.MachineRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

final class MachineEmiRecipe implements EmiRecipe {
    /** EMI counts fluids in the unit of the loader. */
    private static final long UNITS_PER_MB = Services.PLATFORM.getPlatformName().equals("Fabric") ? 81 : 1;

    private final EmiRecipeCategory category;
    private final ResourceLocation id;
    private final MachineRecipe recipe;
    private final List<EmiIngredient> inputs = new ArrayList<>();
    private final List<EmiIngredient> catalysts = new ArrayList<>();
    private final List<EmiStack> outputs = new ArrayList<>();

    MachineEmiRecipe(EmiRecipeCategory category, ResourceLocation id, MachineRecipe recipe) {
        this.category = category;
        this.id = id;
        this.recipe = recipe;
        for (LayoutSlot slot : RecipeLayout.of(recipe).slots()) {
            EmiIngredient ingredient = ingredient(slot);
            switch (slot.role()) {
                case CATALYST -> catalysts.add(ingredient);
                case OUTPUT -> outputs.addAll(ingredient.getEmiStacks());
                default -> inputs.add(ingredient);
            }
        }
    }

    private static EmiIngredient ingredient(LayoutSlot slot) {
        List<EmiStack> stacks = new ArrayList<>();
        slot.items().forEach(stack -> stacks.add(EmiStack.of(stack)));
        long amount = 1;
        for (FluidAmount fluid : slot.fluids()) {
            amount = fluid.amount() * UNITS_PER_MB;
            stacks.add(EmiStack.of(fluid.fluid(), amount));
        }
        return EmiIngredient.of(stacks, amount).setChance(slot.chance());
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return category;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiIngredient> getCatalysts() {
        return catalysts;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return RecipeLayout.WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return RecipeLayout.height(recipe.kind());
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        RecipePainter painter = RecipePainter.of(recipe);
        widgets.addDrawable(0, 0, widgets.getWidth(), widgets.getHeight(), (graphics, mouseX, mouseY, delta) -> painter.draw(graphics))
            .tooltipText((mouseX, mouseY) -> painter.tooltip(mouseX, mouseY));
        for (LayoutSlot slot : painter.layout().slots()) {
            SlotWidget widget = widgets.addSlot(ingredient(slot), slot.x() - 1, slot.y() - 1).drawBack(false).catalyst(slot.role() == LayoutSlot.Role.CATALYST);
            slot.notes().forEach(widget::appendTooltip);
            if (slot.isOutput()) {
                widget.recipeContext(this);
            }
        }
        widgets.addDrawable(0, 0, 0, 0, (graphics, mouseX, mouseY, delta) -> painter.drawLabels(graphics));
    }
}
