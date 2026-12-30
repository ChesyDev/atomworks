package com.chesy.atomworks.content.reaction;

import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.element.ElementHolder;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Metals that burn in water, every one is wilder than the one before. */
public enum Alkali {
    LITHIUM(100, 0, 1), SODIUM(50, 1, 3), POTASSIUM(25, 1.5F, 4), RUBIDIUM(12, 2, 5), CESIUM(4, 2.6F, 6), FRANCIUM(1, 3.2F, 8);

    private static final float STRONGEST = 4;

    public final Element element = Element.of(name().toLowerCase(Locale.ROOT));
    /** Ticks in water until it goes off. */
    public final int fuse;
    /** Explosion of one ingot. Zero for lithium, which only fizzes. */
    private final float power;
    /** What a wet piece does to the hand that holds it. */
    public final float damage;

    Alkali(int fuse, float power, float damage) {
        this.fuse = fuse;
        this.power = power;
        this.damage = damage;
    }

    @Nullable
    public static Alkali of(@Nullable Element element) {
        if (element == null || element.category != Element.Category.ALKALI_METAL) {
            return null;
        }
        for (Alkali metal : values()) {
            if (metal.element == element) {
                return metal;
            }
        }
        return null;
    }

    /** Only looks for these few metals, because it runs for every item that lies in water. */
    @Nullable
    public static Alkali of(ItemStack stack) {
        if (stack.getItem() instanceof ElementHolder holder) {
            return of(holder.getElement(stack));
        }
        for (Alkali metal : values()) {
            if (stack.is(metal.element.tag())) {
                return metal;
            }
        }
        return null;
    }

    /** Twice the size of the explosion needs eight times the metal. */
    public float explosion(float ingots) {
        return Math.min(STRONGEST, power * (float) Math.cbrt(Mth.clamp(ingots, 0, 1000)));
    }
}
