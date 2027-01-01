package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.element.DataFiles;
import com.chesy.atomworks.element.Element;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** What the spectrometer knows about blocks and creatures. The values are rounded real ones. */
public final class Compositions {
    private static final String ROCK = "72 SiO2, 14 Al2O3, 4 K2O, 4 Na2O, 3 FeO, 2 CaO, 1 MgO";
    private static final String DEEP_ROCK = "58 SiO2, 16 Al2O3, 9 FeO, 7 MgO, 6 CaO, 3 Na2O, 1 TiO2";
    private static final String WOOD = "95 C6H10O5, 4 H2O, 1 CaCO3";
    private static final String PLANT = "75 H2O, 22 C6H10O5, 2 C5H9NO, 1 K2O";
    private static final String LEAF = "60 H2O, 32 C6H10O5, 4 C5H9NO, 1.5 K2O, 1.5 CaO, 0.5 MgO, 0.3 P2O5, 0.2 S";
    private static final String SOIL = "50 SiO2, 15 Al2O3, 12 H2O, 10 C6H10O5, 6 Fe2O3, 4 CaO, 2 K2O, 1 P2O5";
    private static final String FLESH = "65 O, 18.5 C, 9.5 H, 3.2 N, 1.5 Ca, 1 P, 0.4 K, 0.3 S, 0.2 Na, 0.2 Cl, 0.1 Mg";
    private static final String BONE = "70 Ca5(PO4)3OH, 20 C5H9NO, 10 H2O";
    private static final String STEEL = "98.2 Fe, 1 C, 0.8 Mn";
    private static final String BRASS = "65 Cu, 35 Zn";
    private static final String WOOL = "51 C, 22 O, 17 N, 7 H, 3 S";

    /** Parts of block ids in the order they are tried, more special words come first. */
    private static final Map<String, String> BLOCKS = new LinkedHashMap<>();
    /** Mineral part of ores from Minecraft and Create in percent, the rest is rock. */
    private static final Map<String, String> ORES = new HashMap<>();
    private static final Map<String, String> ENTITIES = new HashMap<>();
    private static final Map<String, Composition> PARSED = new HashMap<>();
    private static final Map<String, Composition> MINERALS = new HashMap<>();

    static {
        ore("60 Fe2O3", "iron");
        ore("55 CuFeS2", "copper");
        ore("8 Au", "gold");
        ore("65 C", "coal");
        ore("10 C", "diamond");
        ore("15 Al2Be3Si6O18", "emerald");
        ore("30 Na7Ca(Al6Si6O24)(SO4)S3", "lapis");
        ore("35 Cu2O, 10 HgS", "redstone");
        ore("70 SiO2", "quartz");
        ore("60 ZnS", "zinc");

        block("40 W, 30 Fe, 20 C, 10 Au", "netherite", "ancient_debris");
        block("50 SiO2, 14 Al2O3, 12 FeO, 10 CaO, 8 MgO, 6 HgS", "netherrack", "nether_brick", "nylium");
        block("48 SiO2, 20 C, 12 S, 12 Al2O3, 8 FeO", "soul_sand", "soul_soil");
        block("62 SiO2, 20 MgO, 10 CaO, 5 TiO2, 3 Ir", "end_stone", "purpur", "chorus", "end_rod");
        block("50 SiO2, 16 Al2O3, 11 FeO, 10 CaO, 8 MgO, 3 Na2O, 2 TiO2", "basalt", "blackstone", "magma", "lava");
        block(DEEP_ROCK, "deepslate", "bedrock");
        block("60 SiO2, 20 CaCO3, 12 MgO, 8 Cu", "prismarine");
        block("70 SiO2, 14 Al2O3, 8 FeO, 5 CaO, 3 Na2O", "obsidian");
        block("50 SiO2, 20 Fe3O4, 15 Al2O3, 15 C", "sculk");
        block("60 SiO2, 17 Al2O3, 7 FeO, 6 CaO, 4 Na2O, 3 MgO, 3 K2O", "andesite", "tuff");
        block("57 SiO2, 18 Al2O3, 8 FeO, 8 CaO, 5 MgO, 4 Na2O", "diorite");
        block("55 P2O5, 30 SrAl2O4, 15 SiO2", "glowstone", "shroomlight", "froglight", "sea_lantern");
        block("92 H2O, 7 C6H12O6, 1 C5H9NO", "melon", "pumpkin", "jack_o_lantern", "cactus", "slime", "honey");
        block(PLANT, "moss");
        block(LEAF, "leaves", "azalea", "vine");
        block(SOIL, "dirt", "mud", "farmland", "podzol", "mycelium", "grass_block");
        block("60 Cu, 40 CuCO3", "exposed_", "weathered_", "oxidized_");
        block("Fe", "iron_", "heavy_weighted", "chain", "cauldron", "hopper", "anvil", "rail");
        block("Au", "gold", "light_weighted");
        block("Cu", "copper");
        block(BRASS, "brass");
        block("Zn", "zinc");
        block(STEEL, "steel", "train", "track");
        block("60 Fe, 25 Ni, 15 Au", "bell", "lantern");
        block("C", "coal_block", "diamond");
        block("Al2Be3Si6O18", "emerald");
        block("Na7Ca(Al6Si6O24)(SO4)S3", "lapis");
        block("70 Cu2O, 30 HgS", "redstone");
        block("60 C7H5N3O6, 30 SiO2, 10 KNO3", "tnt");
        block(WOOL, "wool", "carpet", "_bed", "banner", "cobweb");
        block("60 C6H12O6, 30 C5H9NO, 10 H2O", "cake");
        block("Ca5(PO4)3OH", "bone_block", "skull");
        block("CaCO3", "calcite", "dripstone", "coral", "turtle_egg");
        block("H2O", "ice", "snow", "water");
        block("SiO2", "quartz", "sandstone", "glass");
        block("98 SiO2, 2 Fe2O3", "amethyst", "sand", "gravel");
        block("45 SiO2, 35 Al2O3, 20 H2O", "clay");
        block(ROCK, "stone");
        block("60 SiO2, 25 Al2O3, 8 Fe2O3, 7 CaO", "brick", "terracotta", "pot", "concrete");

        entity(FLESH, "player", "villager", "wandering_trader", "witch", "pillager", "vindicator", "evoker", "illusioner", "piglin", "piglin_brute");
        entity("55 O, 21 C, 8 H, 5 N, 6 Ca, 3 P, 1 S, 1 Fe", "zombie", "husk", "drowned", "zombie_villager", "zombified_piglin", "zoglin", "giant", "phantom");
        entity("35 Ca5(PO4)3OH, 30 H2O, 20 C5H9NO, 10 Fe3O4, 5 C", "warden");
        entity(BONE, "skeleton", "stray", "bogged", "skeleton_horse");
        entity("60 Ca5(PO4)3OH, 30 C, 10 S", "wither_skeleton", "wither");
        entity("80 Fe, 12 C, 8 O", "iron_golem");
        entity("H2O", "snow_golem");
        entity("97 H2O, 2 C6H10O5, 1 C5H9NO", "slime", "squid", "glow_squid", "tadpole");
        entity("50 SiO2, 20 FeO, 20 MgO, 10 S", "magma_cube", "strider");
        entity("60 C6H10O5, 20 KNO3, 12 S, 8 H2O", "creeper");
        entity("50 S, 30 C, 12 Au, 8 P", "blaze");
        entity("55 N, 30 O, 15 S", "breeze", "vex", "allay");
        entity("40 Ir, 30 C, 20 O, 10 He", "enderman", "endermite", "ender_dragon", "shulker", "end_crystal");
        entity("55 O, 20 C, 9 H, 8 Ca, 5 N, 3 Cu", "guardian", "elder_guardian");
        entity("Cu", "copper_golem");
        entity("75 C5H9NO, 15 H2O, 6 CaCO3, 4 K2O", "spider", "cave_spider", "silverfish", "bee");
        entity("60 C6H10O5, 40 Fe", "minecart", "chest_minecart", "hopper_minecart", "furnace_minecart", "tnt_minecart");
        entity(WOOD, "boat", "chest_boat", "armor_stand", "item_frame", "painting");

        for (JsonElement entry : DataFiles.array("minerals")) {
            JsonObject mineral = entry.getAsJsonObject();
            Composition.Builder builder = new Composition.Builder().add(1, mineral.get("formula").getAsString());
            mineral.getAsJsonArray("contains").forEach(element -> builder.trace(Element.of(element.getAsString())));
            MINERALS.put(mineral.get("id").getAsString().replace("native_", ""), builder.build());
        }
    }

    private Compositions() {
    }

    private static void ore(String mineral, String name) {
        ORES.put(name + "_ore", mineral);
    }

    private static void block(String composition, String... words) {
        for (String word : words) {
            BLOCKS.put(word, composition);
        }
    }

    private static void entity(String composition, String... ids) {
        for (String id : ids) {
            ENTITIES.put(id, composition);
        }
    }

    private static Composition parsed(String text) {
        return PARSED.computeIfAbsent(text, Composition::parse);
    }

    /** Null for things without mass such as portals. */
    @Nullable
    public static Composition of(BlockState state) {
        if (state.isAir() || state.is(BlockTags.PORTALS)) {
            return null;
        }
        Element element = Element.of(new ItemStack(state.getBlock()));
        if (element != null) {
            return Composition.pure(element);
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id.getNamespace().equals(Constants.MOD_ID)) {
            return own(id.getPath());
        }
        for (Map.Entry<String, String> entry : ORES.entrySet()) {
            if (id.getPath().endsWith(entry.getKey())) {
                return ore(id.getPath(), parsed(entry.getValue()), Composition.weight(entry.getValue()));
            }
        }
        for (Map.Entry<String, String> entry : BLOCKS.entrySet()) {
            if (id.getPath().contains(entry.getKey())) {
                return parsed(entry.getValue());
            }
        }
        return parsed(guess(state));
    }

    public static Composition seawater() {
        return parsed("96.5 H2O, 2.72 NaCl, 0.38 MgCl2, 0.17 MgSO4, 0.13 CaSO4, 0.09 K2SO4");
    }

    private static Composition ore(String id, Composition mineral, double percent) {
        String rock = id.contains("nether_") ? BLOCKS.get("netherrack") : id.contains("end_") ? BLOCKS.get("end_stone") : id.contains("deepslate_") ? DEEP_ROCK : ROCK;
        Composition.Builder builder = new Composition.Builder().add(percent, mineral).add(100 - percent, parsed(rock));
        mineral.traces().forEach(builder::trace);
        return builder.build();
    }

    private static Composition own(String id) {
        if (id.equals("manganese_nodule")) {
            return MINERALS.get(id);
        }
        for (Map.Entry<String, Composition> entry : MINERALS.entrySet()) {
            if (id.endsWith(entry.getKey() + "_ore")) {
                return ore(id, entry.getValue(), 60);
            }
        }
        return parsed(switch (id) {
            case "steel_block" -> STEEL;
            case "superalloy_block" -> "58 Ni, 20 Cr, 12 Co, 5 Mo, 3 Al, 2 Ti";
            case "tungsten_carbide_block" -> "WC";
            case "lead_lined_casing", "lead_glass" -> "70 Pb, 20 SiO2, 10 Fe";
            case "titanium_casing" -> "90 Ti, 6 Al, 4 V";
            case "natural_gas_vent" -> "60 SiO2, 20 CH4, 15 Al2O3, 5 FeO";
            case "brimstone_vent" -> "50 SiO2, 30 S, 12 Al2O3, 8 FeO";
            default -> id.endsWith("_lamp") || id.endsWith("_glass") ? "SiO2" : "70 Fe, 18 Cr, 10 Ni, 1.5 Mn, 0.5 C";
        });
    }

    private static String guess(BlockState state) {
        SoundType sound = state.getSoundType();
        if (sound == SoundType.METAL || sound == SoundType.NETHERITE_BLOCK || sound == SoundType.COPPER || sound == SoundType.LANTERN) {
            return STEEL;
        }
        if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
            return WOOD;
        }
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            return SOIL;
        }
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? ROCK : PLANT;
    }

    public static Composition of(Entity entity) {
        EntityType<?> type = entity.getType();
        String known = entity instanceof Player ? FLESH : ENTITIES.get(EntityType.getKey(type).getPath());
        return parsed(known != null ? known : type.getCategory() == MobCategory.MISC ? WOOD : "68 O, 17 C, 10 H, 3 N, 1 Ca, 0.6 P, 0.4 S");
    }
}
