package com.chesy.atomworks.event;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Client side lists, filled in the early client init of the content packages. */
public final class ClientEvents {
    public static final List<Consumer<Minecraft>> TICK = new ArrayList<>();
    public static final List<BiConsumer<GuiGraphics, DeltaTracker>> HUD = new ArrayList<>();
    public static final List<KeyMapping> KEYS = new ArrayList<>();
    public static final Map<ModelLayerLocation, Supplier<LayerDefinition>> LAYERS = new LinkedHashMap<>();
    /** Runs once after all registries are filled, on the client only. */
    public static final List<Runnable> SETUP = new ArrayList<>();

    private ClientEvents() {
    }
}
