package com.chesy.atomworks.content.power;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.machine.HorizontalMachineBlock;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.shapes.Shapes;

import java.util.List;

public final class PowerContent {
    /** Charge of an accumulator item in stress units times ticks. */
    public static final RegistryHandler<DataComponentType<Integer>> STORED_ROTATION = Services.REGISTRY.register(Registries.DATA_COMPONENT_TYPE, "stored_rotation",
        () -> DataComponentType.<Integer>builder().persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final RegistryHandler<GasTurbineBlock> GAS_TURBINE = ModBlocks.register("gas_turbine", () -> new GasTurbineBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<GasTurbineBlockEntity>> GAS_TURBINE_ENTITY = ModBlocks.storageBlockEntity("gas_turbine", GasTurbineBlockEntity::new, GAS_TURBINE);

    public static final RegistryHandler<SteamTurbineBlock> STEAM_TURBINE = ModBlocks.register("steam_turbine", () -> new SteamTurbineBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<SteamTurbineBlockEntity>> STEAM_TURBINE_ENTITY = ModBlocks.storageBlockEntity("steam_turbine", SteamTurbineBlockEntity::new, STEAM_TURBINE);

    public static final RegistryHandler<HorizontalMachineBlock<CoolingTowerBlockEntity>> COOLING_TOWER = ModBlocks.register("cooling_tower",
        () -> new HorizontalMachineBlock<>(ModBlocks.machine(), CoolingTowerBlockEntity.class, () -> PowerContent.COOLING_TOWER_ENTITY.get(), Shapes.block()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<CoolingTowerBlockEntity>> COOLING_TOWER_ENTITY = ModBlocks.storageBlockEntity("cooling_tower", CoolingTowerBlockEntity::new, COOLING_TOWER);

    public static final RegistryHandler<AccumulatorBlock> ACCUMULATOR = ModBlocks.register("accumulator", () -> new AccumulatorBlock(ModBlocks.machine()),
        block -> new AccumulatorItem(block, new Item.Properties()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<AccumulatorBlockEntity>> ACCUMULATOR_ENTITY = ModBlocks.blockEntity("accumulator", AccumulatorBlockEntity::new, ACCUMULATOR);

    public static final RegistryHandler<SolarArrayBlock> SOLAR_ARRAY = ModBlocks.register("solar_array", () -> new SolarArrayBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<SolarArrayBlockEntity>> SOLAR_ARRAY_ENTITY = ModBlocks.blockEntity("solar_array", SolarArrayBlockEntity::new, SOLAR_ARRAY);

    public static final RegistryHandler<RadioisotopeGeneratorBlock> RADIOISOTOPE_GENERATOR = ModBlocks.register("radioisotope_generator",
        () -> new RadioisotopeGeneratorBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<RadioisotopeGeneratorBlockEntity>> RADIOISOTOPE_GENERATOR_ENTITY =
        ModBlocks.storageBlockEntity("radioisotope_generator", RadioisotopeGeneratorBlockEntity::new, RADIOISOTOPE_GENERATOR);

    private PowerContent() {
    }

    public static void init() {
        Readouts.init();
        Tab.MACHINES.addAll(() -> List.of(AccumulatorItem.charged()));
        CommonEvents.SETUP.add(() -> {
            BlockStressValues.IMPACTS.register(ACCUMULATOR.get(), () -> AccumulatorBlockEntity.LOAD);
            generator(ACCUMULATOR.get(), AccumulatorBlockEntity.LOAD, AccumulatorBlockEntity.SPEED, false);
            generator(GAS_TURBINE.get(), 64, 256, true);
            BlockStressValues.IMPACTS.register(COOLING_TOWER.get(), () -> 4);
            generator(STEAM_TURBINE.get(), SteamTurbineBlockEntity.MAX_FLOW * SteamTurbineBlockEntity.UNITS_PER_FLOW / (double) SteamTurbineBlockEntity.RPM / SteamTurbineBlockEntity.MAX_STAGES,
                SteamTurbineBlockEntity.RPM, true);
            generator(SOLAR_ARRAY.get(), SolarArrayBlockEntity.STEPS * SolarArrayBlockEntity.STEP_OUTPUT / (double) SolarArrayBlockEntity.SPEED, SolarArrayBlockEntity.SPEED, true);
            generator(RADIOISOTOPE_GENERATOR.get(), 512, 128, true);
        });
        MachineTests.addRecipeTests(COOLING_TOWER, Direction.SOUTH);
        PowerTests.init();
        SteamTests.init();
    }

    /** These values are only for item tooltips and show the best fuel, the block entities know their real output. */
    private static void generator(Block block, double capacity, int rpm, boolean mayGenerateLess) {
        BlockStressValues.CAPACITIES.register(block, () -> capacity);
        BlockStressValues.RPM.register(block, new BlockStressValues.GeneratedRpm(rpm, mayGenerateLess));
    }
}
