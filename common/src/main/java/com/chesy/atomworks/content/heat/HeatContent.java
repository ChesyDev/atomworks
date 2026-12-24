package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class HeatContent {
    private static final VoxelShape FURNACE_LOWER = Shapes.or(Block.box(0, 0, 0, 16, 2, 16), Block.box(1.5, 2, 0, 14.5, 12, 16), Block.box(0, 2, 2, 2, 16, 14), Block.box(14, 2, 2, 16, 16, 14),
        Block.box(4, 12, 13, 12, 16, 16));
    private static final VoxelShape FURNACE_UPPER = Shapes.or(Block.box(0, 0, 6, 2, 4, 10), Block.box(14, 0, 6, 16, 4, 10), Block.box(0, 4, 3, 16, 7, 13), Block.box(3, 7, 3.5, 13, 15, 13),
        Block.box(4, 0, 13, 12, 14.5, 15.5));
    private static final VoxelShape PULLER_LOWER = Shapes.or(Block.box(0, 0, 0, 16, 2, 16), Block.box(1, 2, 0.5, 15, 13.5, 16), Block.box(2.5, 13.5, 2.5, 13.5, 16, 15.5));
    private static final VoxelShape PULLER_UPPER = Shapes.or(Block.box(2.75, 0, 2.75, 13.25, 9.5, 13.25), Block.box(2, 9.5, 2, 14, 16, 14), Block.box(5.5, 0, 12.5, 10.5, 14, 15.75));

    public static final RegistryHandler<GlowingMachineBlock<ArcFurnaceBlockEntity>> ARC_FURNACE = ModBlocks.register("arc_furnace",
        () -> new GlowingMachineBlock<>(ModBlocks.machine(), 13, ArcFurnaceBlockEntity.class, () -> HeatContent.ARC_FURNACE_ENTITY.get(), FURNACE_LOWER, FURNACE_UPPER), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<ArcFurnaceBlockEntity>> ARC_FURNACE_ENTITY = ModBlocks.storageBlockEntity("arc_furnace", ArcFurnaceBlockEntity::new, ARC_FURNACE);

    public static final RegistryHandler<GlowingMachineBlock<CrystalPullerBlockEntity>> CRYSTAL_PULLER = ModBlocks.register("crystal_puller",
        () -> new GlowingMachineBlock<>(ModBlocks.machine(), 7, CrystalPullerBlockEntity.class, () -> HeatContent.CRYSTAL_PULLER_ENTITY.get(), PULLER_LOWER, PULLER_UPPER), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<CrystalPullerBlockEntity>> CRYSTAL_PULLER_ENTITY = ModBlocks.storageBlockEntity("crystal_puller", CrystalPullerBlockEntity::new, CRYSTAL_PULLER);

    public static final RegistryHandler<LaserEtcherBlock> LASER_ETCHER = ModBlocks.register("laser_etcher", () -> new LaserEtcherBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<LaserEtcherBlockEntity>> LASER_ETCHER_ENTITY = ModBlocks.storageBlockEntity("laser_etcher", LaserEtcherBlockEntity::new, LASER_ETCHER);

    private HeatContent() {
    }

    public static void init() {
        Services.STORAGE.registerUpperHalf(ARC_FURNACE);
        Services.STORAGE.registerUpperHalf(CRYSTAL_PULLER);
        CommonEvents.SETUP.add(() -> {
            BlockStressValues.IMPACTS.register(ARC_FURNACE.get(), () -> 16);
            BlockStressValues.IMPACTS.register(CRYSTAL_PULLER.get(), () -> 8);
            BlockStressValues.IMPACTS.register(LASER_ETCHER.get(), () -> 8);
        });
        MachineTests.addRecipeTests(ARC_FURNACE, Direction.SOUTH);
        MachineTests.addRecipeTests(CRYSTAL_PULLER, Direction.SOUTH);
        HeatTests.add();
    }
}
