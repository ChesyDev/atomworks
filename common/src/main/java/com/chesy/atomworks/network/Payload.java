package com.chesy.atomworks.network;

import net.minecraft.resources.ResourceLocation;

/** Content of a packet. */
public interface Payload {
    record Type<T extends Payload>(ResourceLocation id, StreamCodec<T> codec) {
    }

    Type<?> type();
}
