package com.chesy.atomworks.content.bomb;

import com.chesy.atomworks.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Flash, cloud and sound for everybody who can see the blast. */
record BlastPayload(BlockPos center, int radius) implements CustomPacketPayload {
    static final Type<BlastPayload> TYPE = new Type<>(Constants.id("blast"));
    static final StreamCodec<RegistryFriendlyByteBuf, BlastPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, BlastPayload::center, ByteBufCodecs.VAR_INT, BlastPayload::radius, BlastPayload::new);

    @Override
    public Type<BlastPayload> type() {
        return TYPE;
    }
}
