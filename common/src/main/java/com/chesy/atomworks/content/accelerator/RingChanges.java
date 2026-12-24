package com.chesy.atomworks.content.accelerator;

import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.WeakHashMap;

/** Counts changes of ring blocks per level, so injectors only walk their ring again when something is different. Server thread only. */
final class RingChanges {
    private static final Map<Level, int[]> COUNTS = new WeakHashMap<>();

    private RingChanges() {
    }

    static void mark(Level level) {
        if (!level.isClientSide) {
            COUNTS.computeIfAbsent(level, key -> new int[1])[0]++;
        }
    }

    static int count(Level level) {
        int[] count = COUNTS.get(level);
        return count == null ? 0 : count[0];
    }
}
