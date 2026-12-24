package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

public final class FusionContent {
    /** Stress units per RPM while the plasma gets heated. */
    private static final int HEATING_IMPACT = 128;

    public static final RegistryHandler<FusionControllerBlock> CONTROLLER = ModBlocks.register("fusion_controller", () -> new FusionControllerBlock(fixed(ModBlocks.machine())), Tab.MACHINES);
    public static final RegistryHandler<FusionVesselBlock> VESSEL = ModBlocks.register("fusion_vessel", () -> new FusionVesselBlock(fixed(ModBlocks.metal())), Tab.MACHINES);
    public static final RegistryHandler<FusionCoilBlock> COIL = ModBlocks.register("fusion_coil", () -> new FusionCoilBlock(fixed(ModBlocks.machine())), Tab.MACHINES);
    public static final RegistryHandler<FusionGlassBlock> GLASS = ModBlocks.register("fusion_glass", () -> new FusionGlassBlock(glass()), Tab.MACHINES);

    public static final RegistryHandler<BlockEntityType<FusionControllerBlockEntity>> CONTROLLER_ENTITY = ModBlocks.storageBlockEntity("fusion_controller", FusionControllerBlockEntity::new, CONTROLLER);
    public static final RegistryHandler<BlockEntityType<FusionVesselBlockEntity>> VESSEL_ENTITY = ModBlocks.storageBlockEntity("fusion_vessel", FusionVesselBlockEntity::new, VESSEL);
    public static final RegistryHandler<BlockEntityType<FusionOutputBlockEntity>> OUTPUT_ENTITY = ModBlocks.blockEntity("fusion_output", FusionOutputBlockEntity::new, COIL);

    private FusionContent() {
    }

    public static void init() {
        CommonEvents.SETUP.add(() -> BlockStressValues.IMPACTS.register(CONTROLLER.get(), () -> HEATING_IMPACT));
        FusionTests.init();
    }

    /** Pistons and contraptions would tear single blocks out of the finished ring. */
    private static BlockBehaviour.Properties fixed(BlockBehaviour.Properties properties) {
        return properties.strength(5, 12).pushReaction(PushReaction.BLOCK);
    }

    private static BlockBehaviour.Properties glass() {
        return fixed(BlockBehaviour.Properties.of()).requiresCorrectToolForDrops().sound(SoundType.GLASS).noOcclusion()
            .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)
            .lightLevel(state -> state.getValue(FusionGlassBlock.GLOW) * 5);
    }
}
