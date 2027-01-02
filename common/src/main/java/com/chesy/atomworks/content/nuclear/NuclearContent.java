package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.decoration.encasing.CasingBlock;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;

public final class NuclearContent {
    /** Blocks that raise the flux of touching cores. */
    public static final TagKey<Block> MODERATORS = TagKey.create(Registries.BLOCK, Constants.id("moderators"));

    /** Everything that closes a reactor vessel. */
    public static final TagKey<Block> VESSEL_WALLS = TagKey.create(Registries.BLOCK, Constants.id("reactor_walls"));

    public static final RegistryHandler<FissionCoreBlock> FISSION_CORE = ModBlocks.register("fission_core",
        () -> new FissionCoreBlock(ModBlocks.machine().strength(5, 9).lightLevel(FissionCoreBlock::light)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<FissionCoreBlockEntity>> FISSION_CORE_ENTITY = ModBlocks.storageBlockEntity("fission_core", FissionCoreBlockEntity::new, FISSION_CORE);
    public static final RegistryHandler<ReactorBlock> GRAPHITE_MODERATOR = ModBlocks.register("graphite_moderator",
        () -> new ReactorBlock(ModBlocks.machine().mapColor(MapColor.COLOR_BLACK).sound(SoundType.DEEPSLATE_BRICKS)), Tab.MACHINES);
    public static final RegistryHandler<ControlRodDriveBlock> CONTROL_ROD_DRIVE = ModBlocks.register("control_rod_drive",
        () -> new ControlRodDriveBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<ControlRodDriveBlockEntity>> CONTROL_ROD_DRIVE_ENTITY = ModBlocks.blockEntity("control_rod_drive", ControlRodDriveBlockEntity::new, CONTROL_ROD_DRIVE);

    public static final RegistryHandler<SpentFuelRackBlock> SPENT_FUEL_RACK = ModBlocks.register("spent_fuel_rack",
        () -> new SpentFuelRackBlock(ModBlocks.machine().lightLevel(SpentFuelRackBlock::light)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<SpentFuelRackBlockEntity>> SPENT_FUEL_RACK_ENTITY = ModBlocks.storageBlockEntity("spent_fuel_rack", SpentFuelRackBlockEntity::new, SPENT_FUEL_RACK);
    public static final RegistryHandler<BreedingBlanketBlock> BREEDING_BLANKET = ModBlocks.register("breeding_blanket",
        () -> new BreedingBlanketBlock(ModBlocks.machine().strength(5, 30)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<BreedingBlanketBlockEntity>> BREEDING_BLANKET_ENTITY = ModBlocks.storageBlockEntity("breeding_blanket", BreedingBlanketBlockEntity::new, BREEDING_BLANKET);
    /** What is inside a sealed cask item. It does not count as a container, so nothing radiates through it. */
    public static final RegistryHandler<DataComponentType<ItemContainerContents>> SEALED_WASTE = Services.REGISTRY.register(Registries.DATA_COMPONENT_TYPE, "sealed_waste",
        () -> DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC).build());
    public static final RegistryHandler<WasteCaskBlock> WASTE_CASK = ModBlocks.register("waste_cask", () -> new WasteCaskBlock(ModBlocks.machine().strength(5, 1200)),
        block -> new WasteCaskItem(block, new Item.Properties().stacksTo(16)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<WasteCaskBlockEntity>> WASTE_CASK_ENTITY = ModBlocks.storageBlockEntity("waste_cask", WasteCaskBlockEntity::new, WASTE_CASK);
    public static final RegistryHandler<CasingBlock> REACTOR_CASING = ModBlocks.register("reactor_casing",
        () -> new CasingBlock(ModBlocks.metal().mapColor(MapColor.TERRACOTTA_LIGHT_GREEN).strength(5, 30).sound(SoundType.NETHERITE_BLOCK)), Tab.MACHINES);
    public static final RegistryHandler<ReactorControllerBlock> REACTOR_CONTROLLER = ModBlocks.register("reactor_controller",
        () -> new ReactorControllerBlock(ModBlocks.machine().strength(5, 30).lightLevel(state -> state.getValue(ReactorControllerBlock.FORMED) ? 7 : 0)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<ReactorControllerBlockEntity>> REACTOR_CONTROLLER_ENTITY = ModBlocks.blockEntity("reactor_controller", ReactorControllerBlockEntity::new, REACTOR_CONTROLLER);
    public static final RegistryHandler<ReactorPortBlock> REACTOR_PORT = ModBlocks.register("reactor_port",
        () -> new ReactorPortBlock(ModBlocks.machine().strength(5, 30)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<ReactorPortBlockEntity>> REACTOR_PORT_ENTITY = ModBlocks.storageBlockEntity("reactor_port", ReactorPortBlockEntity::new, REACTOR_PORT);

    public static final RegistryHandler<MobEffect> RADIATION_SICKNESS = Services.REGISTRY.<MobEffect, MobEffect>register(Registries.MOB_EFFECT, "radiation_sickness", RadiationSickness::new);

    private NuclearContent() {
    }

    public static void init() {
        ModConfig.init();
        Radiation.init();
        DecayTicker.init();
        CommonEvents.SETUP.add(() -> BoilerHeater.REGISTRY.register(FISSION_CORE.get(),
            (level, pos, state) -> level.getBlockEntity(pos) instanceof FissionCoreBlockEntity core ? core.boilerHeat() : BoilerHeater.NO_HEAT));
        NuclearTests.init();
        DecayTests.init();
        VesselTests.init();
        WasteTests.init();
    }
}
