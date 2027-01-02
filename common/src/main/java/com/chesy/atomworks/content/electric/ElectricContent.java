package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.List;

/** Rotation to FE and back, cables and batteries. Everything here works together with the cables and machines of other mods. */
public final class ElectricContent {
    public static final int COPPER_LIMIT = 1024;
    public static final int ALUMINUM_LIMIT = 8192;
    public static final int SUPERCONDUCTING_LIMIT = 262144;

    /** Charge of a battery item in FE. */
    public static final RegistryHandler<DataComponentType<Integer>> STORED_ENERGY = Services.REGISTRY.register(Registries.DATA_COMPONENT_TYPE, "stored_energy",
        () -> DataComponentType.<Integer>builder().persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final RegistryHandler<ElectricBlock<GeneratorBlockEntity>> GENERATOR = ModBlocks.register("electric_generator",
        () -> new ElectricBlock<>(ModBlocks.machine(), GeneratorBlockEntity.class, () -> ElectricContent.GENERATOR_ENTITY.get()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<GeneratorBlockEntity>> GENERATOR_ENTITY = ModBlocks.blockEntity("electric_generator", GeneratorBlockEntity::new, GENERATOR);

    public static final RegistryHandler<ElectricBlock<MotorBlockEntity>> MOTOR = ModBlocks.register("electric_motor",
        () -> new ElectricBlock<>(ModBlocks.machine(), MotorBlockEntity.class, () -> ElectricContent.MOTOR_ENTITY.get()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<MotorBlockEntity>> MOTOR_ENTITY = ModBlocks.blockEntity("electric_motor", MotorBlockEntity::new, MOTOR);

    public static final RegistryHandler<CableBlock> COPPER_CABLE = ModBlocks.register("copper_cable", () -> new CableBlock(cable(), COPPER_LIMIT, false, 4), Tab.MACHINES);
    public static final RegistryHandler<CableBlock> ALUMINUM_CABLE = ModBlocks.register("aluminum_cable", () -> new CableBlock(cable(), ALUMINUM_LIMIT, false, 6), Tab.MACHINES);
    public static final RegistryHandler<CableBlock> SUPERCONDUCTING_CABLE = ModBlocks.register("superconducting_cable",
        () -> new CableBlock(cable().sound(SoundType.COPPER).lightLevel(state -> state.getValue(CableBlock.COLD) ? 4 : 0), SUPERCONDUCTING_LIMIT, true, 8), Tab.MACHINES);

    public static final RegistryHandler<BatteryBlock> BATTERY = ModBlocks.register("lithium_battery", () -> new BatteryBlock(ModBlocks.machine()),
        block -> new BatteryItem(block, new Item.Properties()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<BatteryBlockEntity>> BATTERY_ENTITY = ModBlocks.blockEntity("lithium_battery", BatteryBlockEntity::new, BATTERY);

    private ElectricContent() {
    }

    private static BlockBehaviour.Properties cable() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.8f, 3).sound(SoundType.WOOL).noOcclusion();
    }

    public static void init() {
        Services.STORAGE.registerEnergy(GENERATOR_ENTITY);
        Services.STORAGE.registerEnergy(MOTOR_ENTITY);
        Services.STORAGE.registerEnergy(BATTERY_ENTITY);
        Services.STORAGE.registerCables(List.of(COPPER_CABLE, ALUMINUM_CABLE, SUPERCONDUCTING_CABLE));
        Tab.MACHINES.addAll(() -> List.of(BatteryItem.charged()));
        CableNetwork.init();
        CommonEvents.SETUP.add(() -> {
            BlockStressValues.IMPACTS.register(GENERATOR.get(), () -> Electricity.LOAD);
            BlockStressValues.CAPACITIES.register(MOTOR.get(), () -> Electricity.LOAD);
            BlockStressValues.RPM.register(MOTOR.get(), new BlockStressValues.GeneratedRpm(MotorBlockEntity.MAX_SPEED, true));
        });
        ElectricTests.init();
    }
}
