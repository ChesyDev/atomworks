package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.element.Element;
import net.minecraft.util.Mth;

/** Text and line colours of the handbook, all as ARGB. */
public final class Colors {
    public static final int TEXT = 0xFFEDF1EC;
    public static final int SOFT = 0xFFA3AEBB;
    public static final int FAINT = 0xFF6B7484;
    public static final int BRASS = 0xFFF3CE74;
    public static final int ENGRAVED = 0xFF46202A;
    public static final int GRID = 0xFF1E222D;
    public static final int LINE = 0xFF343A49;
    public static final int GREEN = 0xFF8FE645;

    private Colors() {
    }

    public static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int x = a >>> shift & 255;
            int y = b >>> shift & 255;
            result |= Math.round(x + (y - x) * t) << shift;
        }
        return result;
    }

    public static int alpha(int color, float alpha) {
        return Math.round((color >>> 24) * Mth.clamp(alpha, 0F, 1F)) << 24 | color & 0xFFFFFF;
    }

    public static int of(Element.Category category) {
        return 0xFF000000 | category.color;
    }

    public static int light(Element.Category category) {
        return mix(of(category), 0xFFFFFFFF, 0.55F);
    }

    /** Writing on tiles of elements that are not found yet. */
    public static int dim(Element.Category category) {
        return mix(of(category), 0xFF4A5162, 0.5F);
    }
}
