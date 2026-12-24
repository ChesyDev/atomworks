package com.chesy.atomworks.compat.jade;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.storage.MachineInventory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import snownee.jade.api.Accessor;
import snownee.jade.api.view.ClientViewGroup;
import snownee.jade.api.view.IClientExtensionProvider;
import snownee.jade.api.view.IServerExtensionProvider;
import snownee.jade.api.view.ItemView;
import snownee.jade.api.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Shows ingredients and results of a machine in two boxes instead of one mixed list. Runs on the server, the client only adds the titles. */
enum MachineSlots implements IServerExtensionProvider<ItemStack>, IClientExtensionProvider<ItemStack, ItemView> {
    INSTANCE;

    private static final ResourceLocation ID = Constants.id("machine_slots");

    @Override
    @Nullable
    public List<ViewGroup<ItemStack>> getGroups(Accessor<?> accessor) {
        if (!(accessor.getTarget() instanceof MachineBlockEntity machine)) {
            return null;
        }
        List<ItemStack> inputs = new ArrayList<>();
        List<ItemStack> outputs = new ArrayList<>();
        MachineInventory slots = machine.inventory();
        for (int slot = 0; slot < slots.getContainerSize(); slot++) {
            ItemStack stack = slots.getItem(slot);
            if (!stack.isEmpty()) {
                (slots.role(slot) == MachineInventory.Role.OUTPUT ? outputs : inputs).add(stack.copy());
            }
        }
        List<ViewGroup<ItemStack>> groups = new ArrayList<>();
        if (!inputs.isEmpty()) {
            groups.add(new ViewGroup<>(inputs, Optional.of("input"), Optional.empty()));
        }
        if (!outputs.isEmpty()) {
            groups.add(new ViewGroup<>(outputs, Optional.of("output"), Optional.empty()));
        }
        return groups;
    }

    @Override
    public List<ClientViewGroup<ItemView>> getClientGroups(Accessor<?> accessor, List<ViewGroup<ItemStack>> groups) {
        return ClientViewGroup.map(groups, ItemView::new, (group, shown) -> {
            if (groups.size() > 1) {
                shown.title = Component.translatable("jade.atomworks." + group.id);
            }
        });
    }

    @Override
    public ResourceLocation getUid() {
        return ID;
    }
}
