package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.network.StreamCodec;
import net.minecraft.util.ByIdMap;

import java.util.function.IntFunction;

/** What a jetpack does right now. Use is the hydrogen in mB per tick. */
public enum JetpackMode {
    OFF(0), LIFT(4), HOVER(2);

    private static final IntFunction<JetpackMode> BY_ID = ByIdMap.continuous(JetpackMode::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<JetpackMode> STREAM_CODEC = StreamCodec.composite(StreamCodec.VAR_INT, JetpackMode::ordinal, BY_ID::apply);

    public final int use;

    JetpackMode(int use) {
        this.use = use;
    }
}
