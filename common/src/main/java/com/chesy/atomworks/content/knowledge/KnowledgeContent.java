package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class KnowledgeContent {
    public static final RegistryHandler<ElementDisplayBlock> ELEMENT_DISPLAY = ModBlocks.register("element_display",
        () -> new ElementDisplayBlock(ModBlocks.machine().strength(1.5F, 6).lightLevel(state -> state.getValue(ElementDisplayBlock.LIT) ? 7 : 0)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<ElementDisplayBlockEntity>> ELEMENT_DISPLAY_ENTITY = ModBlocks.blockEntity("element_display", ElementDisplayBlockEntity::new, ELEMENT_DISPLAY);
    public static final ElementsFoundTrigger ELEMENTS_FOUND = CriteriaTriggers.register(new ElementsFoundTrigger());

    private KnowledgeContent() {
    }

    public static void init() {
        CommonEvents.PLAYER_TICK.add(Discoveries::tick);
        KnowledgeTests.init();
    }
}
