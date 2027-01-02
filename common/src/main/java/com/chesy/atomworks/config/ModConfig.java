package com.chesy.atomworks.config;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.platform.Services;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Settings from config/atomworks.json, read once at startup. Missing entries are added to the file with their default. */
public final class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Radiation makes players sick. The dose is still measured when this is off. */
    public static boolean radiation = true;
    /** Unstable elements turn into the next one with time. */
    public static boolean radioactiveDecay = true;
    /** Liquid gases slowly boil away in normal tanks. */
    public static boolean boilOff = true;
    /** Meltdowns break blocks and start fires. The game rule mobGriefing has to allow it too. */
    public static boolean meltdownDestroysBlocks = true;
    /** The nuclear bomb can be armed. */
    public static boolean nuclearBomb = true;
    /** Radius of its crater in blocks. */
    public static int nuclearBombRadius = 40;
    /** Explosions of alkali metals and gases break blocks. The game rule mobGriefing has to allow it too. */
    public static boolean explosionsBreakBlocks = true;
    /** Multiplies every dose that players take. */
    public static float doseFactor = 1;
    /** Client setting. Shows the element symbol in the corner of element items. */
    public static boolean symbolsOnItems = true;

    static {
        load();
    }

    private ModConfig() {
    }

    /** Makes sure the file is read and exists. */
    public static void init() {
    }

    private static void load() {
        Path file = Services.PLATFORM.getConfigDir().resolve(Constants.MOD_ID + ".json");
        try {
            JsonObject json = Files.exists(file) ? GSON.fromJson(Files.readString(file), JsonObject.class) : new JsonObject();
            if (json == null) {
                json = new JsonObject();
            }
            int known = json.size();
            radiation = entry(json, "radiation", new JsonPrimitive(radiation)).getAsBoolean();
            radioactiveDecay = entry(json, "radioactive_decay", new JsonPrimitive(radioactiveDecay)).getAsBoolean();
            boilOff = entry(json, "boil_off", new JsonPrimitive(boilOff)).getAsBoolean();
            meltdownDestroysBlocks = entry(json, "meltdown_destroys_blocks", new JsonPrimitive(meltdownDestroysBlocks)).getAsBoolean();
            nuclearBomb = entry(json, "nuclear_bomb", new JsonPrimitive(nuclearBomb)).getAsBoolean();
            nuclearBombRadius = Math.clamp(entry(json, "nuclear_bomb_radius", new JsonPrimitive(nuclearBombRadius)).getAsInt(), 8, 96);
            explosionsBreakBlocks = entry(json, "explosions_break_blocks", new JsonPrimitive(explosionsBreakBlocks)).getAsBoolean();
            doseFactor = Math.max(0, entry(json, "dose_factor", new JsonPrimitive(doseFactor)).getAsFloat());
            symbolsOnItems = entry(json, "symbols_on_items", new JsonPrimitive(symbolsOnItems)).getAsBoolean();
            if (json.size() > known) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, GSON.toJson(json) + "\n");
            }
        } catch (IOException | JsonParseException | IllegalStateException | NumberFormatException | UnsupportedOperationException e) {
            Constants.LOG.warn("Could not read {}, using the default settings", file, e);
        }
    }

    private static JsonElement entry(JsonObject json, String key, JsonPrimitive fallback) {
        if (!json.has(key)) {
            json.add(key, fallback);
        }
        return json.get(key);
    }
}
