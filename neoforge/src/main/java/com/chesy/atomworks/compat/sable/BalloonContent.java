package com.chesy.atomworks.compat.sable;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import dev.eriksonn.aeronautics.content.blocks.hot_air.lifting_gas.LiftingGasType;
import dev.eriksonn.aeronautics.index.AeroRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Helium and hydrogen for the balloons of Create Aeronautics. */
final class BalloonContent {
    /** Hot air and steam lift 1.5 by default. */
    record LightGas(String fluid, double strength) implements LiftingGasType {
        @Override
        public Component getName() {
            return ModFluids.get(fluid).getFluidType().getDescription();
        }

        @Override
        public double getFillingTime() {
            return 12 * 20;
        }

        @Override
        public double getEmptyingTime() {
            return 30 * 20;
        }

        @Override
        public double getLiftStrength() {
            return strength;
        }

        @Override
        public double getResponsivenessAdjustmentFactor() {
            return 5;
        }

        @Override
        public double getResponsivenessAdjustmentRange() {
            return 0.05;
        }
    }

    private static final DeferredRegister<LiftingGasType> GASES = DeferredRegister.create(AeroRegistries.Keys.LIFTING_GAS_TYPE, Constants.MOD_ID);
    static final DeferredHolder<LiftingGasType, LightGas> HELIUM = GASES.register("helium", () -> new LightGas("helium", 2.5));
    static final DeferredHolder<LiftingGasType, LightGas> HYDROGEN = GASES.register("hydrogen", () -> new LightGas("hydrogen", 2.75));

    static final RegistryHandler<LiftingGasValveBlock> LIFTING_GAS_VALVE = ModBlocks.register("lifting_gas_valve", () -> new LiftingGasValveBlock(ModBlocks.machine()), Tab.MACHINES);
    static final RegistryHandler<BlockEntityType<LiftingGasValveBlockEntity>> LIFTING_GAS_VALVE_ENTITY =
        ModBlocks.storageBlockEntity("lifting_gas_valve", LiftingGasValveBlockEntity::new, LIFTING_GAS_VALVE);

    private BalloonContent() {
    }

    static void init(IEventBus modBus) {
        GASES.register(modBus);
    }
}
