package com.chesy.atomworks.content.decor;

import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.RegistryHandler;
import com.chesy.atomworks.registry.Tab;
import com.simibubi.create.content.decoration.encasing.CasingBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class DecorContent {
    /** Every block of this package, for tests. */
    static final List<RegistryHandler<? extends Block>> ALL = new ArrayList<>();
    static final List<RegistryHandler<? extends Block>> LAMPS = new ArrayList<>();

    public static final RegistryHandler<BunsenBurnerBlock> BUNSEN_BURNER = add("bunsen_burner", BunsenBurnerBlock::new,
        ModBlocks.machine().strength(1.5f, 3).sound(SoundType.LANTERN).lightLevel(state -> state.getValue(BunsenBurnerBlock.LIT) ? 12 : 0), Tab.MACHINES);
    public static final RegistryHandler<BlockEntityType<BunsenBurnerBlockEntity>> BUNSEN_BURNER_ENTITY = ModBlocks.blockEntity("bunsen_burner", BunsenBurnerBlockEntity::new, BUNSEN_BURNER);

    public static final RegistryHandler<CasingBlock> STAINLESS_STEEL_CASING = add("stainless_steel_casing", CasingBlock::new, metal(MapColor.METAL, 8), Tab.MACHINES);
    public static final RegistryHandler<CasingBlock> TITANIUM_CASING = add("titanium_casing", CasingBlock::new, metal(MapColor.CLAY, 12), Tab.MACHINES);
    public static final RegistryHandler<CasingBlock> LEAD_LINED_CASING = add("lead_lined_casing", CasingBlock::new, metal(MapColor.DEEPSLATE, 12).sound(SoundType.LODESTONE), Tab.MACHINES);
    public static final RegistryHandler<Block> HAZARD_BLOCK = add("hazard_block", Block::new, metal(MapColor.COLOR_YELLOW, 8), Tab.MACHINES);
    public static final RegistryHandler<Block> LAB_TILES = add("lab_tiles", Block::new, tiles(MapColor.QUARTZ), Tab.MACHINES);
    public static final RegistryHandler<Block> DARK_LAB_TILES = add("dark_lab_tiles", Block::new, tiles(MapColor.COLOR_GRAY), Tab.MACHINES);
    public static final RegistryHandler<TransparentBlock> REINFORCED_GLASS = add("reinforced_glass", ClearGlass::new, glass(20), Tab.MACHINES);
    public static final RegistryHandler<TransparentBlock> LEAD_GLASS = add("lead_glass", ClearGlass::new, glass(12), Tab.MACHINES);
    public static final RegistryHandler<VentGrateBlock> VENT_GRATE = add("vent_grate", VentGrateBlock::new,
        seeThrough(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3, 6).sound(SoundType.COPPER_GRATE).requiresCorrectToolForDrops()), Tab.MACHINES);
    public static final RegistryHandler<ServerRackBlock> SERVER_RACK = add("server_rack", ServerRackBlock::new, metal(MapColor.COLOR_BLACK, 6).strength(3, 6).lightLevel(state -> 3), Tab.MACHINES);

    static {
        panel("white_led_panel", MapColor.SNOW, 15);
        panel("red_led_panel", MapColor.COLOR_RED, 12);
        panel("green_led_panel", MapColor.COLOR_LIGHT_GREEN, 13);
        panel("blue_led_panel", MapColor.COLOR_BLUE, 12);
        LAMPS.add(add("empty_lamp", LampBlock::new, lamp(), Tab.MACHINES));
        gasLamp("helium_lamp", 14);
        gasLamp("neon_lamp", 14);
        gasLamp("argon_lamp", 13);
        gasLamp("krypton_lamp", 14);
        gasLamp("xenon_lamp", 15);
        gasLamp("radon_lamp", 13);
        gasLamp("hydrogen_lamp", 13);
        gasLamp("nitrogen_lamp", 13);
        gasLamp("mercury_lamp", 15);
        gasLamp("sodium_lamp", 15);
    }

    public static final RegistryHandler<ManganeseNoduleBlock> MANGANESE_NODULE = add("manganese_nodule", ManganeseNoduleBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(0.6f, 3).sound(SoundType.BASALT).noOcclusion().pushReaction(PushReaction.DESTROY), Tab.MATERIALS);

    private DecorContent() {
    }

    public static void init() {
        DecorTests.init();
    }

    private static <T extends Block> RegistryHandler<T> add(String id, Function<BlockBehaviour.Properties, T> block, BlockBehaviour.Properties properties, Tab tab) {
        RegistryHandler<T> handler = ModBlocks.register(id, () -> block.apply(properties), tab);
        ALL.add(handler);
        return handler;
    }

    private static void panel(String id, MapColor color, int light) {
        add(id, Block::new, BlockBehaviour.Properties.of().mapColor(color).strength(1, 3).sound(SoundType.GLASS)
            .lightLevel(state -> light).emissiveRendering((state, level, pos) -> true), Tab.MACHINES);
    }

    private static void gasLamp(String id, int light) {
        LAMPS.add(add(id, GasLampBlock::new, lamp().lightLevel(state -> state.getValue(GasLampBlock.LIT) ? light : 0)
            .emissiveRendering((state, level, pos) -> state.getValue(GasLampBlock.LIT)), Tab.MACHINES));
    }

    private static BlockBehaviour.Properties metal(MapColor color, float resistance) {
        return ModBlocks.metal().mapColor(color).strength(4, resistance).sound(SoundType.NETHERITE_BLOCK);
    }

    private static BlockBehaviour.Properties tiles(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1.5f, 6).sound(SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties glass(float resistance) {
        return seeThrough(BlockBehaviour.Properties.of().strength(1.5f, resistance).sound(SoundType.GLASS));
    }

    private static BlockBehaviour.Properties lamp() {
        return BlockBehaviour.Properties.of().strength(0.5f).sound(SoundType.GLASS).noOcclusion();
    }

    private static BlockBehaviour.Properties seeThrough(BlockBehaviour.Properties properties) {
        return properties.noOcclusion().isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false);
    }

    /** Vanilla keeps the constructor protected. */
    private static class ClearGlass extends TransparentBlock {
        ClearGlass(Properties properties) {
            super(properties);
        }
    }
}
