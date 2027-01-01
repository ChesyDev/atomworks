package com.chesy.atomworks.content.reaction;

import com.chesy.atomworks.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

import java.util.List;

record GasOutlinePayload(List<Outline> clouds) implements CustomPacketPayload {
    static final Type<GasOutlinePayload> TYPE = new Type<>(Constants.id("gas_outline"));
    static final StreamCodec<RegistryFriendlyByteBuf, GasOutlinePayload> CODEC = StreamCodec.ofMember(GasOutlinePayload::write, GasOutlinePayload::read);

    record Outline(Vec3 pos, float size, boolean explosive) {
    }

    private static GasOutlinePayload read(RegistryFriendlyByteBuf buffer) {
        return new GasOutlinePayload(buffer.readList(buf -> new Outline(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat(), buf.readBoolean())));
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeCollection(clouds, (buf, cloud) -> {
            buf.writeDouble(cloud.pos.x).writeDouble(cloud.pos.y).writeDouble(cloud.pos.z).writeFloat(cloud.size).writeBoolean(cloud.explosive);
        });
    }

    @Override
    public Type<GasOutlinePayload> type() {
        return TYPE;
    }
}
