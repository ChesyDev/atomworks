package com.chesy.atomworks.content.control;

import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/** Gauges, warning light, siren and emergency button for a room far away from the reactor. */
public final class ControlContent {
    public static final RegistryHandler<DataComponentType<GlobalPos>> TARGET = Services.REGISTRY.register(Registries.DATA_COMPONENT_TYPE, "control_target",
        () -> DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC).build());

    public static final RegistryHandler<ControlBlock.Gauge> GAUGE = block("control_gauge", () -> new ControlBlock.Gauge(ModBlocks.machine().lightLevel(state -> 5)));
    public static final RegistryHandler<BlockEntityType<GaugeBlockEntity>> GAUGE_ENTITY = ModBlocks.blockEntity("control_gauge", GaugeBlockEntity::new, GAUGE);
    public static final RegistryHandler<ControlBlock<AlarmBlockEntity>> LIGHT = block("warning_light", () -> new ControlBlock<>(
        ModBlocks.machine().lightLevel(state -> state.getValue(ControlBlock.ACTIVE) ? 12 : 0), AlarmBlockEntity.class, () -> ControlContent.ALARM_ENTITY.get(), Block.box(3, 0, 3, 13, 12, 13)));
    public static final RegistryHandler<ControlBlock<AlarmBlockEntity>> SIREN = block("alarm_siren", () -> new ControlBlock<>(
        ModBlocks.machine(), AlarmBlockEntity.class, () -> ControlContent.ALARM_ENTITY.get(), Block.box(2, 0, 2, 14, 13, 14)));
    public static final RegistryHandler<BlockEntityType<AlarmBlockEntity>> ALARM_ENTITY = ModBlocks.blockEntity("alarm", AlarmBlockEntity::new, LIGHT, SIREN);
    public static final RegistryHandler<ControlBlock.Button> BUTTON = block("emergency_button", () -> new ControlBlock.Button(ModBlocks.machine()));
    public static final RegistryHandler<BlockEntityType<EmergencyButtonBlockEntity>> BUTTON_ENTITY = ModBlocks.blockEntity("emergency_button", EmergencyButtonBlockEntity::new, BUTTON);

    private ControlContent() {
    }

    private static <T extends Block> RegistryHandler<T> block(String id, Supplier<? extends T> block) {
        return ModBlocks.register(id, block, made -> new ControlItem(made, new Item.Properties()), Tab.MACHINES);
    }

    public static void init() {
        ControlTests.init();
    }
}
