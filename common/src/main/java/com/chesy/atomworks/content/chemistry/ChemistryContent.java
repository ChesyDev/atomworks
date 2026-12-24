package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.machine.UpperHalfBlockEntity;
import com.chesy.atomworks.machine.VerticalMachineBlock;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ChemistryContent {
    public static final RegistryHandler<ElectrolyzerBlock> ELECTROLYZER = ModBlocks.register("electrolyzer", () -> new ElectrolyzerBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<ElectrolyzerBlockEntity>> ELECTROLYZER_ENTITY = ModBlocks.storageBlockEntity("electrolyzer", ElectrolyzerBlockEntity::new, ELECTROLYZER);

    public static final RegistryHandler<ChemicalReactorBlock> CHEMICAL_REACTOR = ModBlocks.register("chemical_reactor", () -> new ChemicalReactorBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<ChemicalReactorBlockEntity>> CHEMICAL_REACTOR_ENTITY = ModBlocks.storageBlockEntity("chemical_reactor", ChemicalReactorBlockEntity::new, CHEMICAL_REACTOR);

    public static final RegistryHandler<VerticalMachineBlock<CentrifugeBlockEntity>> CENTRIFUGE = ModBlocks.register("centrifuge",
        () -> new VerticalMachineBlock<>(ModBlocks.machine(), CentrifugeBlockEntity.class, () -> ChemistryContent.CENTRIFUGE_ENTITY.get(), Block.box(1, 0, 1, 15, 16, 15)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<CentrifugeBlockEntity>> CENTRIFUGE_ENTITY = ModBlocks.storageBlockEntity("centrifuge", CentrifugeBlockEntity::new, CENTRIFUGE);

    private ChemistryContent() {
    }

    public static void init() {
        UpperHalfBlockEntity.add(CHEMICAL_REACTOR);
        CommonEvents.SETUP.add(() -> {
            BlockStressValues.IMPACTS.register(ELECTROLYZER.get(), () -> 8);
            BlockStressValues.IMPACTS.register(CHEMICAL_REACTOR.get(), () -> 8);
            BlockStressValues.IMPACTS.register(CENTRIFUGE.get(), () -> 4);
        });
        ChemistryTests.init();
    }
}
