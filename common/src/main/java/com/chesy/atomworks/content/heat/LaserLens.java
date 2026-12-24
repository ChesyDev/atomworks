package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Colours of the light behind each lens. */
public enum LaserLens {
    RUBY("ruby_lens", 0xFF2430, 0xFFB4AC),
    GARNET("garnet_lens", 0x28F048, 0xCCFFD4),
    EXCIMER("excimer_cell", 0x8448FF, 0xDECCFF),
    /** Lenses that data packs add. */
    OTHER("", 0xCFE4FF, 0xFFFFFF);

    /** Colour around the beam. */
    public final int color;
    /** Colour in the middle of the beam. */
    public final int core;
    private final String id;
    private Item item;

    LaserLens(String id, int color, int core) {
        this.id = id;
        this.color = color;
        this.core = core;
    }

    public static LaserLens of(ItemStack stack) {
        for (LaserLens lens : values()) {
            if (lens != OTHER && lens.item == null) {
                lens.item = ModItems.get(lens.id);
            }
            if (stack.getItem() == lens.item) {
                return lens;
            }
        }
        return OTHER;
    }
}
