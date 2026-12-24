package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.machine.VerticalMachineBlock;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ChemistryContent {
    public static final RegistryHandler<VerticalMachineBlock<CentrifugeBlockEntity>> CENTRIFUGE = ModBlocks.register("centrifuge",
        () -> new VerticalMachineBlock<>(ModBlocks.machine(), CentrifugeBlockEntity.class, () -> ChemistryContent.CENTRIFUGE_ENTITY.get(), Block.box(1, 0, 1, 15, 16, 15)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<CentrifugeBlockEntity>> CENTRIFUGE_ENTITY = ModBlocks.storageBlockEntity("centrifuge", CentrifugeBlockEntity::new, CENTRIFUGE);

    private ChemistryContent() {
    }

    public static void init() {
        CommonEvents.SETUP.add(() -> BlockStressValues.IMPACTS.register(CENTRIFUGE.get(), () -> 4));
        MachineTests.addRecipeTests(CENTRIFUGE, Direction.DOWN);
    }
}
