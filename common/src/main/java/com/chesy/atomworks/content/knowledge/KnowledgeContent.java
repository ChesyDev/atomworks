package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class KnowledgeContent {
    public static final RegistryHandler<ElementDisplayBlock> ELEMENT_DISPLAY = ModBlocks.register("element_display",
        () -> new ElementDisplayBlock(ModBlocks.machine().strength(1.5F, 6).lightLevel(state -> state.getValue(ElementDisplayBlock.LIT) ? 7 : 0)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<ElementDisplayBlockEntity>> ELEMENT_DISPLAY_ENTITY = ModBlocks.blockEntity("element_display", ElementDisplayBlockEntity::new, ELEMENT_DISPLAY);
    public static final RegistryHandler<ItemSubPredicate.Type<ContainsFluidPredicate>> CONTAINS_FLUID = Services.REGISTRY.register(Registries.ITEM_SUB_PREDICATE_TYPE, "contains_fluid",
        () -> new ItemSubPredicate.Type<>(ContainsFluidPredicate.CODEC));
    public static final RegistryHandler<ElementsFoundTrigger> ELEMENTS_FOUND = Services.REGISTRY.register(Registries.TRIGGER_TYPE, "elements_found", ElementsFoundTrigger::new);

    private KnowledgeContent() {
    }

    public static void init() {
        CommonEvents.PLAYER_TICK.add(Discoveries::tick);
        KnowledgeTests.init();
    }
}
