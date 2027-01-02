package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.network.Payload;
import com.chesy.atomworks.network.StreamCodec;
import net.minecraft.network.FriendlyByteBuf;

/** Tells a player if the server lets items decay. */
record DecayPayload(boolean enabled) implements Payload {
    static final Type<DecayPayload> TYPE = new Type<>(Constants.id("decay"),
        StreamCodec.composite(StreamCodec.of(FriendlyByteBuf::writeBoolean, FriendlyByteBuf::readBoolean), DecayPayload::enabled, DecayPayload::new));

    @Override
    public Type<DecayPayload> type() {
        return TYPE;
    }
}
