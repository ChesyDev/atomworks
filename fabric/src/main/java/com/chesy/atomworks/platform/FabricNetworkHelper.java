package com.chesy.atomworks.platform;

import com.chesy.atomworks.network.Payload;
import com.chesy.atomworks.platform.services.INetworkHelper;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class FabricNetworkHelper implements INetworkHelper {
    @Override
    public <T extends Payload> void toServer(Payload.Type<T> type, BiConsumer<T, ServerPlayer> handler) {
        ServerPlayNetworking.registerGlobalReceiver(type.id(), (server, player, listener, buffer, sender) -> {
            T payload = type.codec().decode(buffer);
            server.execute(() -> handler.accept(payload, player));
        });
    }

    @Override
    public <T extends Payload> void toClient(Payload.Type<T> type, Consumer<T> handler) {
        if (Services.PLATFORM.isClient()) {
            FabricClientNetwork.receive(type, handler);
        }
    }

    @SuppressWarnings("unchecked")
    static <T extends Payload> FriendlyByteBuf encode(Payload payload) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        ((Payload.Type<T>) payload.type()).codec().encode(buffer, (T) payload);
        return buffer;
    }

    @Override
    public void sendToServer(Payload payload) {
        FabricClientNetwork.send(payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, Payload payload) {
        ServerPlayNetworking.send(player, payload.type().id(), encode(payload));
    }

    @Override
    public void sendToTracking(ServerLevel level, BlockPos pos, Payload payload) {
        PlayerLookup.tracking(level, pos).forEach(player -> sendToPlayer(player, payload));
    }
}
