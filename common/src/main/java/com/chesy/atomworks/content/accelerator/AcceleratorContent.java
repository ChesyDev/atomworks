package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class AcceleratorContent {
    public static final RegistryHandler<IonInjectorBlock> ION_INJECTOR = ModBlocks.register("ion_injector",
        () -> new IonInjectorBlock(ModBlocks.machine().lightLevel(AcceleratorContent::light)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<IonInjectorBlockEntity>> ION_INJECTOR_ENTITY =
        ModBlocks.storageBlockEntity("ion_injector", IonInjectorBlockEntity::new, ION_INJECTOR);
    public static final RegistryHandler<BeamPipeBlock> BEAM_PIPE = ModBlocks.register("beam_pipe", () -> new BeamPipeBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<SuperconductingMagnetBlock> SUPERCONDUCTING_MAGNET = ModBlocks.register("superconducting_magnet",
        () -> new SuperconductingMagnetBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<SuperconductingMagnetBlockEntity>> SUPERCONDUCTING_MAGNET_ENTITY =
        ModBlocks.storageBlockEntity("superconducting_magnet", SuperconductingMagnetBlockEntity::new, SUPERCONDUCTING_MAGNET);
    public static final RegistryHandler<CollisionChamberBlock> COLLISION_CHAMBER = ModBlocks.register("collision_chamber",
        () -> new CollisionChamberBlock(ModBlocks.machine().lightLevel(AcceleratorContent::light)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<CollisionChamberBlockEntity>> COLLISION_CHAMBER_ENTITY =
        ModBlocks.storageBlockEntity("collision_chamber", CollisionChamberBlockEntity::new, COLLISION_CHAMBER);

    private AcceleratorContent() {
    }

    private static int light(BlockState state) {
        return state.getValue(BlockStateProperties.LIT) ? 10 : 0;
    }

    public static void init() {
        CommonEvents.SETUP.add(() -> BlockStressValues.IMPACTS.register(ION_INJECTOR.get(), () -> 32));
        AcceleratorTests.add();
    }
}
