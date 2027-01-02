package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.machine.HorizontalMachineBlock;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.Shapes;

/** Air intake, cryocooler, distillation column, natural gas vents and what gases do when they leave a pipe. */
public final class GasContent {
    private static final int BRIMSTONE_LIGHT = 9;

    public static final RegistryHandler<AtmosphericIntakeBlock> ATMOSPHERIC_INTAKE = ModBlocks.register("atmospheric_intake",
        () -> new AtmosphericIntakeBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<AtmosphericIntakeBlockEntity>> ATMOSPHERIC_INTAKE_ENTITY =
        ModBlocks.storageBlockEntity("atmospheric_intake", AtmosphericIntakeBlockEntity::new, ATMOSPHERIC_INTAKE);

    public static final RegistryHandler<HorizontalMachineBlock<CryocoolerBlockEntity>> CRYOCOOLER = ModBlocks.register("cryocooler",
        () -> new HorizontalMachineBlock<>(ModBlocks.machine(), CryocoolerBlockEntity.class, () -> GasContent.CRYOCOOLER_ENTITY.get(),
            Shapes.or(Block.box(0, 0, 0, 16, 2, 16), Block.box(1, 2, 1, 15, 13, 15))), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<CryocoolerBlockEntity>> CRYOCOOLER_ENTITY =
        ModBlocks.storageBlockEntity("cryocooler", CryocoolerBlockEntity::new, CRYOCOOLER);

    public static final RegistryHandler<HorizontalMachineBlock<DistillationBaseBlockEntity>> DISTILLATION_BASE = ModBlocks.register("distillation_base",
        () -> new HorizontalMachineBlock<>(ModBlocks.machine(), DistillationBaseBlockEntity.class, () -> GasContent.DISTILLATION_BASE_ENTITY.get(),
            Shapes.or(Block.box(0, 0, 0, 16, 2, 16), Block.box(1, 2, 1, 15, 16, 15))), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<DistillationBaseBlockEntity>> DISTILLATION_BASE_ENTITY =
        ModBlocks.storageBlockEntity("distillation_base", DistillationBaseBlockEntity::new, DISTILLATION_BASE);

    public static final RegistryHandler<DistillationTrayBlock> DISTILLATION_TRAY = ModBlocks.register("distillation_tray",
        () -> new DistillationTrayBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<DistillationTrayBlockEntity>> DISTILLATION_TRAY_ENTITY =
        ModBlocks.storageBlockEntity("distillation_tray", DistillationTrayBlockEntity::new, DISTILLATION_TRAY);

    public static final RegistryHandler<CryogenicTankBlock> CRYOGENIC_TANK = ModBlocks.register("cryogenic_tank",
        () -> new CryogenicTankBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<CryogenicTankBlockEntity>> CRYOGENIC_TANK_ENTITY =
        ModBlocks.storageBlockEntity("cryogenic_tank", CryogenicTankBlockEntity::new, CRYOGENIC_TANK);

    public static final RegistryHandler<GasVentBlock> NATURAL_GAS_VENT = ModBlocks.register("natural_gas_vent",
        () -> new GasVentBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(2.5f, 6).noOcclusion(), "natural_gas", false), Tab.MATERIALS);
    public static final RegistryHandler<GasVentBlock> BRIMSTONE_VENT = ModBlocks.register("brimstone_vent",
        () -> new GasVentBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BLACKSTONE).strength(2.5f, 6).noOcclusion().lightLevel(state -> BRIMSTONE_LIGHT),
            "sulfur_dioxide", true), Tab.MATERIALS);

    private GasContent() {
    }

    public static void init() {
        CommonEvents.SETUP.add(() -> {
            BlockStressValues.IMPACTS.register(ATMOSPHERIC_INTAKE.get(), () -> 4);
            BlockStressValues.IMPACTS.register(CRYOCOOLER.get(), () -> 8);
            BlockStressValues.IMPACTS.register(DISTILLATION_BASE.get(), () -> 4);
            OpenPipeEffects.register();
        });
        MachineTests.addRecipeTests(CRYOCOOLER, Direction.SOUTH);
        GasTests.init();
    }
}
