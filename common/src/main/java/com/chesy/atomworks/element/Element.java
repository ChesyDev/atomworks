package com.chesy.atomworks.element;

import com.chesy.atomworks.Constants;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Element {
    public enum Category {
        NONMETAL(0x8FD66B), NOBLE_GAS(0x7FD9F2), ALKALI_METAL(0xF2785C), ALKALINE_EARTH(0xF2B45C), METALLOID(0x5CC9A7), HALOGEN(0xE8E05C),
        TRANSITION_METAL(0x7C9CE8), POST_TRANSITION(0x9BB3C4), LANTHANIDE(0xE08CD0), ACTINIDE(0xB07CF0), UNKNOWN(0x8A8F9C);

        public final int color;

        Category(int color) {
            this.color = color;
        }

        public MutableComponent displayName() {
            return Component.translatable("category.atomworks." + name().toLowerCase(Locale.ROOT));
        }
    }

    public enum Kind { METAL, CRYSTAL, EXISTING, FLUID, TRAPPED }

    public enum State {
        SOLID, LIQUID, GAS, UNKNOWN;

        public MutableComponent displayName() {
            return Component.translatable("state.atomworks." + name().toLowerCase(Locale.ROOT));
        }
    }

    private static final Map<String, Element> BY_ID = new HashMap<>();
    public static final List<Element> ALL = load();

    public final int number;
    public final String id;
    public final String symbol;
    public final double mass;
    public final Category category;
    public final Kind kind;
    public final State state;
    public final double melting;
    public final double boiling;
    public final int color;
    public final int radioactivity;
    @Nullable
    public final String halfLife;
    public final boolean hasBlock;
    public final boolean hasPlate;
    private final TagKey<Item> tag;

    private Element(JsonObject json) {
        number = json.get("number").getAsInt();
        id = json.get("id").getAsString();
        symbol = json.get("symbol").getAsString();
        mass = json.get("mass").getAsDouble();
        category = Category.valueOf(json.get("category").getAsString().toUpperCase(Locale.ROOT));
        kind = Kind.valueOf(json.get("kind").getAsString().toUpperCase(Locale.ROOT));
        state = State.valueOf(json.get("state").getAsString().toUpperCase(Locale.ROOT));
        melting = json.get("melting").isJsonNull() ? Double.NaN : json.get("melting").getAsDouble();
        boiling = json.get("boiling").isJsonNull() ? Double.NaN : json.get("boiling").getAsDouble();
        color = DataFiles.color(json.get("color").getAsString());
        radioactivity = json.get("radioactivity").getAsInt();
        halfLife = json.get("half_life").isJsonNull() ? null : json.get("half_life").getAsString();
        hasBlock = json.get("block").getAsBoolean();
        hasPlate = json.get("plate").getAsBoolean();
        tag = TagKey.create(Registries.ITEM, Constants.id("elements/" + id));
    }

    private static List<Element> load() {
        List<Element> elements = new ArrayList<>();
        for (JsonElement entry : DataFiles.array("elements")) {
            Element element = new Element(entry.getAsJsonObject());
            elements.add(element);
            BY_ID.put(element.id, element);
        }
        return Collections.unmodifiableList(elements);
    }

    public static Element of(String id) {
        Element element = BY_ID.get(id);
        if (element == null) {
            throw new IllegalArgumentException("Unknown element " + id);
        }
        return element;
    }

    public static Element of(int number) {
        return ALL.get(number - 1);
    }

    @Nullable
    public static Element find(String id) {
        return BY_ID.get(id);
    }

    /** Finds the element a solid sample belongs to, by our own items first and by tag for all others. */
    @Nullable
    public static Element of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof ElementHolder holder) {
            return holder.getElement(stack);
        }
        for (Element element : ALL) {
            if (stack.is(element.tag)) {
                return element;
            }
        }
        return null;
    }

    public TagKey<Item> tag() {
        return tag;
    }

    /** Main item id without form, graphite stands in for carbon. */
    public String crystalId() {
        return id.equals("carbon") ? "graphite" : id;
    }

    public MutableComponent displayName() {
        return Component.translatable("element.atomworks." + id);
    }

    @Override
    public String toString() {
        return id;
    }
}
