package com.chesy.atomworks.compat.jei;

import com.chesy.atomworks.compat.layout.LayoutSlot;
import com.chesy.atomworks.compat.layout.MachineCategories;
import com.chesy.atomworks.compat.layout.RecipeLayout;
import com.chesy.atomworks.compat.layout.RecipePainter;
import com.chesy.atomworks.compat.layout.ViewerText;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.crafting.RecipeHolder;

/** One category per machine. Slots and drawing come from the layout that all recipe viewers share. */
class MachineCategory extends AbstractRecipeCategory<RecipeHolder<MachineRecipe>> {
    private static final int SLOT = 16;

    /** Amount or chance on top of an ingredient. */
    private record SlotLabel(LayoutSlot slot) implements IDrawable {
        @Override
        public int getWidth() {
            return SLOT;
        }

        @Override
        public int getHeight() {
            return SLOT;
        }

        @Override
        public void draw(GuiGraphics graphics, int x, int y) {
            RecipePainter.drawLabel(graphics, slot, x, y);
        }
    }

    private final long bucket;

    MachineCategory(IJeiHelpers helpers, MachineRecipeType kind) {
        super(AtomworksJei.type(kind), kind.displayName(), helpers.getGuiHelper().createDrawableItemStack(MachineCategories.machine(kind)), RecipeLayout.WIDTH, RecipeLayout.height(kind));
        bucket = helpers.getPlatformFluidHelper().bucketVolume();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<MachineRecipe> holder, IFocusGroup focuses) {
        for (LayoutSlot slot : RecipePainter.of(holder.value()).layout().slots()) {
            IRecipeSlotBuilder target = builder.addSlot(role(slot.role()), slot.x(), slot.y());
            if (slot.isFluid()) {
                long amount = slot.fluids().get(0).amount() * bucket / 1000;
                for (FluidAmount fluid : slot.fluids()) {
                    target.addFluidStack(fluid.fluid(), amount);
                }
                target.setFluidRenderer(amount, false, SLOT, SLOT);
            } else {
                target.addItemStacks(slot.items());
            }
            target.setOverlay(new SlotLabel(slot), 0, 0);
            target.addRichTooltipCallback((view, tooltip) -> {
                if (slot.chance() < 1) {
                    tooltip.add(ViewerText.of("chance", ViewerText.chance(slot.chance())).withStyle(ChatFormatting.GOLD));
                }
                tooltip.addAll(slot.notes());
            });
        }
    }

    private static RecipeIngredientRole role(LayoutSlot.Role role) {
        return switch (role) {
            case INPUT, CONTAINER -> RecipeIngredientRole.INPUT;
            case CATALYST -> RecipeIngredientRole.CATALYST;
            case OUTPUT -> RecipeIngredientRole.OUTPUT;
        };
    }

    @Override
    public void draw(RecipeHolder<MachineRecipe> holder, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        RecipePainter.of(holder.value()).draw(graphics);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<MachineRecipe> holder, IRecipeSlotsView slots, double mouseX, double mouseY) {
        tooltip.addAll(RecipePainter.of(holder.value()).tooltip(mouseX, mouseY));
    }
}
