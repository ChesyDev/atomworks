package com.chesy.atomworks.gametest;

import com.chesy.atomworks.Constants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Every ore, vent and nodule must be part of at least one biome. The two loaders add them in different ways. */
public final class WorldgenTests {
    private WorldgenTests() {
    }

    public static void register() {
        ModGameTests.add("worldgen_biomes", 40, WorldgenTests::biomes);
    }

    private static void biomes(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        Set<ResourceKey<PlacedFeature>> used = registries.registryOrThrow(Registries.BIOME).stream()
            .flatMap(biome -> biome.getGenerationSettings().features().stream())
            .flatMap(HolderSet::stream).map(Holder::unwrapKey).flatMap(Optional::stream).collect(Collectors.toSet());
        Set<ResourceKey<PlacedFeature>> ours = registries.registryOrThrow(Registries.PLACED_FEATURE).registryKeySet().stream()
            .filter(key -> key.location().getNamespace().equals(Constants.MOD_ID)).collect(Collectors.toSet());
        helper.assertTrue(ours.size() > 20, "Only " + ours.size() + " features are registered");
        String missing = ours.stream().filter(key -> !used.contains(key)).map(key -> key.location().getPath()).sorted().collect(Collectors.joining(", "));
        helper.assertTrue(missing.isEmpty(), "No biome has " + missing);
        helper.succeed();
    }
}
