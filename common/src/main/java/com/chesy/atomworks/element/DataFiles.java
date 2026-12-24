package com.chesy.atomworks.element;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

public final class DataFiles {
    private DataFiles() {
    }

    public static JsonArray array(String name) {
        return read(name).getAsJsonArray();
    }

    public static JsonObject object(String name) {
        return read(name).getAsJsonObject();
    }

    private static JsonElement read(String name) {
        String path = "/atomworks/" + name + ".json";
        try (InputStream stream = DataFiles.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Missing " + path);
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + path, e);
        }
    }

    public static int color(String hex) {
        return Integer.parseInt(hex.substring(1), 16);
    }
}
