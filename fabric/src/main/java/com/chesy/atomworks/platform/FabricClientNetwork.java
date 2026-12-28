package com.chesy.atomworks.platform;

import com.chesy.atomworks.network.Payload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.function.Consumer;

final class FabricClientNetwork {
    private FabricClientNetwork() {
    }

    static <T extends Payload> void receive(Payload.Type<T> type, Consumer<T> handler) {
        ClientPlayNetworking.registerGlobalReceiver(type.id(), (minecraft, listener, buffer, sender) -> {
            T payload = type.codec().decode(buffer);
            minecraft.execute(() -> handler.accept(payload));
        });
    }

    static void send(Payload payload) {
        ClientPlayNetworking.send(payload.type().id(), FabricNetworkHelper.encode(payload));
    }
}
