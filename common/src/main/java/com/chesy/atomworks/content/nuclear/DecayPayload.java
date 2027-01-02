package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells a player if the server lets items decay. */
record DecayPayload(boolean enabled) implements CustomPacketPayload {
    static final Type<DecayPayload> TYPE = new Type<>(Constants.id("decay"));
    static final StreamCodec<RegistryFriendlyByteBuf, DecayPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, DecayPayload::enabled, DecayPayload::new);

    @Override
    public Type<DecayPayload> type() {
        return TYPE;
    }
}
