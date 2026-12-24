package com.chesy.atomworks.content.equipment;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

import java.util.function.IntFunction;

/** What a jetpack does right now. Use is the hydrogen in mB per tick. */
public enum JetpackMode {
    OFF(0), LIFT(4), HOVER(2);

    private static final IntFunction<JetpackMode> BY_ID = ByIdMap.continuous(JetpackMode::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, JetpackMode> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, JetpackMode::ordinal);

    public final int use;

    JetpackMode(int use) {
        this.use = use;
    }
}
