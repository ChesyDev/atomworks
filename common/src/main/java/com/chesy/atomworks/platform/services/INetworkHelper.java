package com.chesy.atomworks.platform.services;

import net.minecraft.core.BlockPos;
import com.chesy.atomworks.network.Payload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Register all payloads during mod construction. Handlers run on the main thread. */
public interface INetworkHelper {
    <T extends Payload> void toServer(Payload.Type<T> type, BiConsumer<T, ServerPlayer> handler);

    /** The handler is only called on the client, keep client classes inside a separate class. */
    <T extends Payload> void toClient(Payload.Type<T> type, Consumer<T> handler);

    void sendToServer(Payload payload);

    void sendToPlayer(ServerPlayer player, Payload payload);

    void sendToTracking(ServerLevel level, BlockPos pos, Payload payload);
}
