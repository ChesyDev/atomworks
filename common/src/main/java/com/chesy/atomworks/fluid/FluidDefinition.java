package com.chesy.atomworks.fluid;

import com.chesy.atomworks.element.DataFiles;
import com.chesy.atomworks.element.Element;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** One entry of fluids.json. The temperature is in kelvin. */
public record FluidDefinition(String id, String formula, int color, FluidKind kind, int temperature, Set<String> hazards, @Nullable Element element) {
    public static final List<FluidDefinition> ALL = load();

    private static List<FluidDefinition> load() {
        List<FluidDefinition> result = new ArrayList<>();
        for (JsonElement entry : DataFiles.array("fluids")) {
            JsonObject json = entry.getAsJsonObject();
            Set<String> hazards = new HashSet<>();
            json.getAsJsonArray("hazards").forEach(hazard -> hazards.add(hazard.getAsString()));
            result.add(new FluidDefinition(
                json.get("id").getAsString(),
                json.get("formula").isJsonNull() ? "" : json.get("formula").getAsString(),
                DataFiles.color(json.get("color").getAsString()),
                FluidKind.valueOf(json.get("kind").getAsString().toUpperCase(Locale.ROOT)),
                json.get("temperature").getAsInt(),
                Set.copyOf(hazards),
                json.get("element").isJsonNull() ? null : Element.of(json.get("element").getAsString())));
        }
        return Collections.unmodifiableList(result);
    }

    public boolean isGas() {
        return kind == FluidKind.GAS;
    }

    public boolean toxic() {
        return hazards.contains("toxic");
    }

    public boolean corrosive() {
        return hazards.contains("corrosive");
    }

    public boolean flammable() {
        return hazards.contains("flammable");
    }

    public boolean radioactive() {
        return hazards.contains("radioactive");
    }

    public boolean cryogenic() {
        return hazards.contains("cryogenic");
    }

    public String translationKey() {
        return "fluid.atomworks." + id;
    }

    public MutableComponent displayName() {
        return Component.translatable(translationKey());
    }
}
