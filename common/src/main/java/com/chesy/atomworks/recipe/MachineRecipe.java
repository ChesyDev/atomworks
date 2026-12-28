package com.chesy.atomworks.recipe;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.fluid.FluidRequirement;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * One recipe class for every machine. Fluid amounts are in mB, the duration is in ticks at 64 RPM. The catalyst stays, the container is an
 * extra consumed item such as an empty ion trap.
 */
public record MachineRecipe(ResourceLocation id, MachineRecipeType kind, List<CountedIngredient> items, Optional<CountedIngredient> catalyst, Optional<CountedIngredient> container,
                            List<FluidRequirement> fluids, List<ItemResult> results, List<FluidAmount> fluidResults,
                            int duration, HeatRequirement heat, int minSpeed, int energy, int speed) implements Recipe<MachineRecipe.Input> {

    public record Input(MachineInventory inventory, List<MachineTank> tanks) implements Container {
        @Override
        public ItemStack getItem(int slot) {
            return inventory.getItem(slot);
        }

        @Override
        public int getContainerSize() {
            return inventory.getContainerSize();
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return inventory.removeItem(slot, amount);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return inventory.removeItemNoUpdate(slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            inventory.setItem(slot, stack);
        }

        @Override
        public void setChanged() {
            inventory.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            inventory.clearContent();
        }

        @Override
        public boolean isEmpty() {
            return inventory.isEmpty() && tanks.stream().allMatch(MachineTank::isEmpty);
        }
    }

    /** What a machine has to take out of its slots and tanks to run the recipe once. */
    public record Match(int[] items, int[] fluids) {
        public void consume(Input input) {
            for (int slot = 0; slot < items.length; slot++) {
                if (items[slot] > 0) {
                    input.inventory.removeItem(slot, items[slot]);
                }
            }
            for (int tank = 0; tank < fluids.length; tank++) {
                if (fluids[tank] > 0) {
                    input.tanks.get(tank).remove(fluids[tank], false);
                }
            }
        }
    }

    /** Checks slots and tanks. Heat, speed and free output space are checked by the machine. */
    @Nullable
    public Match match(Input input) {
        return hasCatalyst(input.inventory) ? matchInputs(input) : null;
    }

    /** True if everything is there except the catalyst. */
    public boolean lacksCatalyst(Input input) {
        return !hasCatalyst(input.inventory) && matchInputs(input) != null;
    }

    private boolean hasCatalyst(MachineInventory inventory) {
        if (catalyst.isEmpty()) {
            return true;
        }
        for (int slot : inventory.slots(MachineInventory.Role.CATALYST)) {
            if (catalyst.get().test(inventory.getItem(slot))) {
                return true;
            }
        }
        return false;
    }

    /** Name of the first item that works as the catalyst. */
    public Component catalystName() {
        return catalyst.map(CountedIngredient::displayStacks).filter(stacks -> !stacks.isEmpty()).map(stacks -> stacks.get(0).getHoverName()).orElse(Component.empty());
    }

    @Nullable
    private Match matchInputs(Input input) {
        MachineInventory inventory = input.inventory;
        int[] taken = new int[inventory.getContainerSize()];
        if (!assignItems(inventory, inventory.slots(MachineInventory.Role.INPUT), taken, 0)) {
            return null;
        }
        int[] drained = new int[input.tanks.size()];
        for (FluidRequirement fluid : fluids) {
            boolean found = false;
            for (int i = 0; i < drained.length && !found; i++) {
                MachineTank tank = input.tanks.get(i);
                if (tank.isInput() && drained[i] == 0 && tank.amount() >= fluid.amount() && fluid.test(tank.fluid())) {
                    drained[i] = fluid.amount();
                    found = true;
                }
            }
            if (!found) {
                return null;
            }
        }
        return new Match(taken, drained);
    }

    private boolean assignItems(MachineInventory inventory, int[] slots, int[] taken, int index) {
        if (index == items.size()) {
            return true;
        }
        CountedIngredient wanted = items.get(index);
        for (int slot : slots) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getCount() - taken[slot] >= wanted.count() && wanted.test(stack)) {
                taken[slot] += wanted.count();
                if (assignItems(inventory, slots, taken, index + 1)) {
                    return true;
                }
                taken[slot] -= wanted.count();
            }
        }
        return false;
    }

    /** More inputs win when several recipes match. */
    public int specificity() {
        return items.size() * 2 + fluids.size() * 2 + (catalyst.isPresent() ? 1 : 0);
    }

    @Override
    public boolean matches(Input input, Level level) {
        return match(input) != null;
    }

    @Override
    public ItemStack assemble(Input input, RegistryAccess registries) {
        return getResultItem(registries).copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return results.isEmpty() ? ItemStack.EMPTY : results.get(0).stack();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        items.forEach(item -> list.add(item.ingredient()));
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return kind.serializer();
    }

    @Override
    public RecipeType<?> getType() {
        return kind.type();
    }
}
