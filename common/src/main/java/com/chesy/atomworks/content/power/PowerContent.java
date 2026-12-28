package com.chesy.atomworks.content.power;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.List;

public final class PowerContent {
    public static final RegistryHandler<GasTurbineBlock> GAS_TURBINE = ModBlocks.register("gas_turbine", () -> new GasTurbineBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<GasTurbineBlockEntity>> GAS_TURBINE_ENTITY = ModBlocks.storageBlockEntity("gas_turbine", GasTurbineBlockEntity::new, GAS_TURBINE);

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
        Tab.MACHINES.addAll(() -> List.of(AccumulatorItem.charged()));
        CommonEvents.SETUP.add(() -> {
            BlockStressValues.IMPACTS.register(ACCUMULATOR.get(), () -> AccumulatorBlockEntity.LOAD);
            generator(ACCUMULATOR.get(), AccumulatorBlockEntity.LOAD, AccumulatorBlockEntity.SPEED, false);
            generator(GAS_TURBINE.get(), 64, 256, true);
            generator(SOLAR_ARRAY.get(), SolarArrayBlockEntity.STEPS * SolarArrayBlockEntity.STEP_OUTPUT / (double) SolarArrayBlockEntity.SPEED, SolarArrayBlockEntity.SPEED, true);
            generator(RADIOISOTOPE_GENERATOR.get(), 512, 128, true);
        });
        PowerTests.init();
    }

    /** These values are only for item tooltips and show the best fuel, the block entities know their real output. */
    private static void generator(Block block, double capacity, int rpm, boolean mayGenerateLess) {
        BlockStressValues.CAPACITIES.register(block, () -> capacity);
        BlockStressValues.RPM.register(block, new BlockStressValues.GeneratedRpm(rpm, mayGenerateLess));
    }
}
