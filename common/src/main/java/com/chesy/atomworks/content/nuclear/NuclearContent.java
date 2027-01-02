package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.api.boiler.BoilerHeater;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;

public final class NuclearContent {
    /** Blocks that raise the flux of touching cores. */
    public static final TagKey<Block> MODERATORS = TagKey.create(Registries.BLOCK, Constants.id("moderators"));

    public static final RegistryHandler<FissionCoreBlock> FISSION_CORE = ModBlocks.register("fission_core",
        () -> new FissionCoreBlock(ModBlocks.machine().strength(5, 9).lightLevel(FissionCoreBlock::light)), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<FissionCoreBlockEntity>> FISSION_CORE_ENTITY = ModBlocks.storageBlockEntity("fission_core", FissionCoreBlockEntity::new, FISSION_CORE);
    public static final RegistryHandler<ReactorBlock> GRAPHITE_MODERATOR = ModBlocks.register("graphite_moderator",
        () -> new ReactorBlock(ModBlocks.machine().mapColor(MapColor.COLOR_BLACK).sound(SoundType.DEEPSLATE_BRICKS)), Tab.MACHINES);
    public static final RegistryHandler<ControlRodDriveBlock> CONTROL_ROD_DRIVE = ModBlocks.register("control_rod_drive",
        () -> new ControlRodDriveBlock(ModBlocks.machine()), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<ControlRodDriveBlockEntity>> CONTROL_ROD_DRIVE_ENTITY = ModBlocks.blockEntity("control_rod_drive", ControlRodDriveBlockEntity::new, CONTROL_ROD_DRIVE);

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
    }
}
