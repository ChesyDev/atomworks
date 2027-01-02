package com.chesy.atomworks.compat.sable;

import com.chesy.atomworks.compat.Ships;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;

/** Engines for the ships of Sable and the gas for the balloons of Create Aeronautics. Only loaded together with these mods. */
public final class SableContent {
    public static final RegistryHandler<EngineBlock> ROCKET_ENGINE = ModBlocks.register("rocket_engine",
        () -> new EngineBlock(ModBlocks.machine().lightLevel(EngineBlock::light), () -> SableContent.ROCKET_ENGINE_ENTITY.get()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<EngineBlockEntity>> ROCKET_ENGINE_ENTITY =
        ModBlocks.storageBlockEntity("rocket_engine", RocketEngineBlockEntity::new, ROCKET_ENGINE);

    public static final RegistryHandler<EngineBlock> NUCLEAR_ENGINE = ModBlocks.register("nuclear_thermal_engine",
        () -> new EngineBlock(ModBlocks.machine().lightLevel(EngineBlock::light), () -> SableContent.NUCLEAR_ENGINE_ENTITY.get()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<EngineBlockEntity>> NUCLEAR_ENGINE_ENTITY =
        ModBlocks.storageBlockEntity("nuclear_thermal_engine", NuclearEngineBlockEntity::new, NUCLEAR_ENGINE);

    private SableContent() {
    }

    public static void init(IEventBus modBus) {
        Ships.instance = new SableShips();
        EngineTests.init();
        if (ModList.get().isLoaded("aeronautics")) {
            BalloonContent.init(modBus);
        }
    }
}
