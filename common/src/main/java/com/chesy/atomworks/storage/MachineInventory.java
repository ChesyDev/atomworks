package com.chesy.atomworks.storage;

import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiPredicate;
import java.util.stream.IntStream;

/** Item slots of a machine. Automation can only fill input and catalyst slots and only empty output slots. */
public class MachineInventory extends SimpleContainer implements WorldlyContainer {
    public enum Role { INPUT, CATALYST, OUTPUT }

    private final Role[] roles;
    private final int[] slots;
    private final Runnable onChange;
    private boolean loading;
    private BiPredicate<Role, ItemStack> validator = (role, stack) -> true;

    public MachineInventory(int inputs, int catalysts, int outputs, Runnable onChange) {
        super(inputs + catalysts + outputs);
        this.onChange = onChange;
        roles = new Role[getContainerSize()];
        for (int i = 0; i < roles.length; i++) {
            roles[i] = i < inputs ? Role.INPUT : i < inputs + catalysts ? Role.CATALYST : Role.OUTPUT;
        }
        slots = IntStream.range(0, roles.length).toArray();
    }

    public MachineInventory validator(BiPredicate<Role, ItemStack> validator) {
        this.validator = validator;
        return this;
    }

    public Role role(int slot) {
        return roles[slot];
    }

    public int[] slots(Role role) {
        return IntStream.of(slots).filter(slot -> roles[slot] == role).toArray();
    }

    /** Adds to output slots only. Returns what did not fit. */
    public ItemStack addOutput(ItemStack stack, boolean simulate) {
        ItemStack rest = stack.copy();
        for (boolean merge : new boolean[]{true, false}) {
            for (int slot = 0; slot < roles.length && !rest.isEmpty(); slot++) {
                if (roles[slot] == Role.OUTPUT) {
                    rest = put(slot, rest, merge, simulate);
                }
            }
        }
        return rest;
    }

    /** Adds to valid input and catalyst slots like a player would. Returns what did not fit. */
    public ItemStack addInput(ItemStack stack, boolean simulate) {
        ItemStack rest = stack.copy();
        for (boolean merge : new boolean[]{true, false}) {
            for (int slot = 0; slot < roles.length && !rest.isEmpty(); slot++) {
                if (canPlaceItem(slot, rest)) {
                    rest = put(slot, rest, merge, simulate);
                }
            }
        }
        return rest;
    }

    private ItemStack put(int slot, ItemStack stack, boolean merge, boolean simulate) {
        ItemStack present = getItem(slot);
        if (present.isEmpty() == merge || !present.isEmpty() && !ItemStack.isSameItemSameTags(present, stack)) {
            return stack;
        }
        int limit = roles[slot] == Role.CATALYST ? 1 : Math.min(getMaxStackSize(), stack.getMaxStackSize());
        int moved = Math.min(stack.getCount(), limit - present.getCount());
        if (moved <= 0) {
            return stack;
        }
        if (!simulate) {
            setItem(slot, stack.copyWithCount(present.getCount() + moved));
        }
        return stack.copyWithCount(stack.getCount() - moved);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (roles[slot] == Role.OUTPUT || !validator.test(roles[slot], stack)) {
            return false;
        }
        if (roles[slot] == Role.CATALYST) {
            return getItem(slot).isEmpty();
        }
        // The same item may only take one input slot, otherwise a full belt would block the other ingredients.
        for (int other : slots) {
            if (other != slot && roles[other] == Role.INPUT && ItemStack.isSameItemSameTags(getItem(other), stack)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return roles[slot] == Role.OUTPUT;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (!loading) {
            onChange.run();
        }
    }

    public CompoundTag save() {
        NonNullList<ItemStack> items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, getItem(i));
        }
        return ContainerHelper.saveAllItems(new CompoundTag(), items);
    }

    public void load(CompoundTag tag) {
        NonNullList<ItemStack> items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        loading = true;
        for (int i = 0; i < items.size(); i++) {
            setItem(i, items.get(i));
        }
        loading = false;
    }
}
