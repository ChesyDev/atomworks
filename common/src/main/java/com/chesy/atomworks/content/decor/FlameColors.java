package com.chesy.atomworks.content.decor;

import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.registry.ModComponents;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** Colours of the flame test. Elements without a known one burn in a strong version of their own colour. */
public final class FlameColors {
    /** Clean gas flame without a sample. */
    public static final int GAS = 0x6CB0FF;

    private static final Map<String, Integer> KNOWN = Map.ofEntries(
        Map.entry("hydrogen", 0xA4CCFF), Map.entry("lithium", 0xF0244E), Map.entry("beryllium", 0xF2F2FF), Map.entry("boron", 0x38E838),
        Map.entry("carbon", 0xFF9A30), Map.entry("sodium", 0xFFC81E), Map.entry("magnesium", 0xFFFFFF), Map.entry("aluminum", 0xEEF2FF),
        Map.entry("phosphorus", 0x98F0C8), Map.entry("sulfur", 0x4C70FF), Map.entry("potassium", 0xC898F8), Map.entry("calcium", 0xFF6424),
        Map.entry("scandium", 0xFF8C2C), Map.entry("titanium", 0xE8F0FF), Map.entry("vanadium", 0xC8EC48), Map.entry("chromium", 0xE4ECF4),
        Map.entry("manganese", 0xB4E648), Map.entry("iron", 0xFFB43C), Map.entry("cobalt", 0xD8E4F8), Map.entry("nickel", 0xF0ECDC),
        Map.entry("copper", 0x20DC80), Map.entry("zinc", 0xA0F0DC), Map.entry("gallium", 0x8C6CFF), Map.entry("germanium", 0xA8CCFF),
        Map.entry("arsenic", 0x78A0FF), Map.entry("selenium", 0x3C88FF), Map.entry("rubidium", 0xD43C90), Map.entry("strontium", 0xFF2A20),
        Map.entry("yttrium", 0xE83048), Map.entry("zirconium", 0xDC543C), Map.entry("niobium", 0x68D8B0), Map.entry("molybdenum", 0xBCE858),
        Map.entry("cadmium", 0xD8482C), Map.entry("indium", 0x4C40FF), Map.entry("tin", 0xB4CCFF), Map.entry("antimony", 0xB4F0B0),
        Map.entry("tellurium", 0xA0F098), Map.entry("cesium", 0x7058FF), Map.entry("barium", 0xA4EC44), Map.entry("cerium", 0xFFE05C),
        Map.entry("hafnium", 0xFAF8F0), Map.entry("tantalum", 0x5C8CFF), Map.entry("tungsten", 0x58D860), Map.entry("mercury", 0xF0503C),
        Map.entry("thallium", 0x18F040), Map.entry("lead", 0xA4C0FF), Map.entry("bismuth", 0x4890FF), Map.entry("radium", 0xE0203C));

    private FlameColors() {
    }

    public static int of(@Nullable Element element) {
        if (element == null) {
            return GAS;
        }
        Integer known = KNOWN.get(element.id);
        return known != null ? known : vivid(element.color);
    }

    /** Solid samples of an element, or a container that holds an element as a gas or liquid. */
    @Nullable
    public static Element sample(ItemStack stack) {
        Element element = Element.of(stack);
        if (element != null) {
            return element;
        }
        FluidDefinition fluid = ChemicalFluid.definitionOf(ModComponents.fluid(stack).fluid());
        return fluid == null ? null : fluid.element();
    }

    /** Takes out a part of the grey and scales the rest to full brightness. */
    private static int vivid(int color) {
        int red = color >> 16 & 255;
        int green = color >> 8 & 255;
        int blue = color & 255;
        float grey = Math.min(red, Math.min(green, blue)) * 0.6f;
        float scale = 255 / Math.max(1, Math.max(red, Math.max(green, blue)) - grey);
        return Math.round((red - grey) * scale) << 16 | Math.round((green - grey) * scale) << 8 | Math.round((blue - grey) * scale);
    }
}
