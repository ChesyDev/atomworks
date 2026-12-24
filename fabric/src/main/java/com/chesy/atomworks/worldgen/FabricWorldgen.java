package com.chesy.atomworks.worldgen;

import com.chesy.atomworks.Constants;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;

/** Adds the generated features to the biomes in our biome tags. NeoForge does the same with the biome modifiers from tools/content/worldgen.py. */
public final class FabricWorldgen {
    private FabricWorldgen() {
    }

    public static void register() {
        add("has_ore/everywhere", Decoration.UNDERGROUND_ORES, "ore_cassiterite", "ore_galena", "ore_pentlandite", "ore_chromite", "ore_ilmenite", "ore_stibnite",
            "ore_wolframite", "ore_molybdenite", "ore_pitchblende");
        add("has_ore/salts", Decoration.UNDERGROUND_ORES, "ore_halite", "ore_sylvite", "ore_borax", "ore_barite");
        add("has_ore/laterite", Decoration.UNDERGROUND_ORES, "ore_bauxite");
        add("has_ore/pegmatite", Decoration.UNDERGROUND_ORES, "ore_lepidolite", "ore_coltan", "ore_monazite", "ore_zircon");
        add("has_ore/sediments", Decoration.UNDERGROUND_ORES, "ore_fluorite", "ore_apatite");
        add("has_ore/nether", Decoration.UNDERGROUND_ORES, "ore_cinnabar", "ore_native_sulfur");
        add("has_ore/end", Decoration.UNDERGROUND_ORES, "ore_iridosmine");
        add("has_ore/manganese_nodule", Decoration.VEGETAL_DECORATION, "manganese_nodules");
        add("has_vent/natural_gas", Decoration.LOCAL_MODIFICATIONS, "natural_gas_vent");
        add("has_vent/brimstone", Decoration.LOCAL_MODIFICATIONS, "brimstone_vent");
    }

    private static void add(String biomes, Decoration step, String... features) {
        TagKey<Biome> tag = TagKey.create(Registries.BIOME, Constants.id(biomes));
        for (String feature : features) {
            BiomeModifications.addFeature(BiomeSelectors.tag(tag), step, ResourceKey.create(Registries.PLACED_FEATURE, Constants.id(feature)));
        }
    }
}
