package com.chesy.atomworks.content.reaction;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.network.Payload;
import com.chesy.atomworks.network.StreamCodec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

import java.util.List;

record GasOutlinePayload(List<Outline> clouds) implements Payload {
    static final Type<GasOutlinePayload> TYPE = new Type<>(Constants.id("gas_outline"), StreamCodec.of(GasOutlinePayload::write, GasOutlinePayload::read));

    record Outline(Vec3 pos, float size, boolean explosive) {
    }

    private static GasOutlinePayload read(FriendlyByteBuf buffer) {
        return new GasOutlinePayload(buffer.readList(buf -> new Outline(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat(), buf.readBoolean())));
    }

    private static void write(FriendlyByteBuf buffer, GasOutlinePayload payload) {
        buffer.writeCollection(payload.clouds, (buf, cloud) -> {
            buf.writeDouble(cloud.pos.x).writeDouble(cloud.pos.y).writeDouble(cloud.pos.z).writeFloat(cloud.size).writeBoolean(cloud.explosive);
        });
    }

    @Override
    public Type<GasOutlinePayload> type() {
        return TYPE;
    }
}
