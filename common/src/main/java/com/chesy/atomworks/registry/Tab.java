package com.chesy.atomworks.registry;

import com.chesy.atomworks.platform.Services;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Creative tabs. Items appear in the order they are registered. */
public enum Tab {
    MACHINES("machines", () -> ModItems.stack("electrolyzer")),
    ELEMENTS("elements", () -> ModItems.stack("titanium_ingot")),
    MATERIALS("materials", () -> ModItems.stack("processor")),
    FLUIDS("fluids", () -> ModItems.stack("canister"));

    private final String id;
    private final Supplier<ItemStack> icon;
    private final List<Consumer<CreativeModeTab.Output>> entries = new ArrayList<>();

    Tab(String id, Supplier<ItemStack> icon) {
        this.id = id;
        this.icon = icon;
    }

    public void add(Supplier<? extends ItemLike> item) {
        entries.add(output -> output.accept(item.get()));
    }

    /** For stacks with components, such as filled canisters. */
    public void addAll(Supplier<List<ItemStack>> stacks) {
        entries.add(output -> output.acceptAll(stacks.get()));
    }

    static void init() {
        for (Tab tab : values()) {
            Services.REGISTRY.register(Registries.CREATIVE_MODE_TAB, tab.id, () -> Services.REGISTRY.tabBuilder()
                .title(Component.translatable("itemGroup.atomworks." + tab.id))
                .icon(tab.icon)
                .displayItems((parameters, output) -> tab.entries.forEach(entry -> entry.accept(output)))
                .build());
        }
    }
}
