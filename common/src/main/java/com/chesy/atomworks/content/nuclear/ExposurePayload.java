package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells a player how strong the radiation around them is. */
record ExposurePayload(float exposure) implements CustomPacketPayload {
    static final Type<ExposurePayload> TYPE = new Type<>(Constants.id("exposure"));
    static final StreamCodec<RegistryFriendlyByteBuf, ExposurePayload> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, ExposurePayload::exposure, ExposurePayload::new);

    @Override
    public Type<ExposurePayload> type() {
        return TYPE;
    }
}
