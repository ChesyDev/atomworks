package com.chesy.atomworks.platform;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.network.Payload;
import com.chesy.atomworks.platform.services.INetworkHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** All payloads share one message, the first byte tells which one it is. Both sides register them in the same order. */
public class ForgeNetworkHelper implements INetworkHelper {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Constants.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);
    private static final Map<Payload.Type<?>, Integer> IDS = new HashMap<>();

    /** One message class per payload would need the class of every payload, so each one is wrapped. */
    private record Message(Payload payload) {
    }

    private record Entry(Payload.Type<?> type, BiConsumer<Payload, NetworkEvent.Context> handler) {
    }

    private static final Map<Integer, Entry> ENTRIES = new HashMap<>();

    static {
        CHANNEL.messageBuilder(Message.class, 0).encoder(ForgeNetworkHelper::encode).decoder(ForgeNetworkHelper::decode)
            .consumerMainThread((message, context) -> handle(message.payload, context.get())).add();
    }

    @SuppressWarnings("unchecked")
    private static <T extends Payload> void encode(Message message, FriendlyByteBuf buffer) {
        Payload.Type<T> type = (Payload.Type<T>) message.payload.type();
        buffer.writeByte(IDS.get(type));
        type.codec().encode(buffer, (T) message.payload);
    }

    private static Message decode(FriendlyByteBuf buffer) {
        return new Message(ENTRIES.get((int) buffer.readByte()).type.codec().decode(buffer));
    }

    private static void handle(Payload payload, NetworkEvent.Context context) {
        ENTRIES.get(IDS.get(payload.type())).handler.accept(payload, context);
        context.setPacketHandled(true);
    }

    private static void add(Payload.Type<?> type, BiConsumer<Payload, NetworkEvent.Context> handler) {
        int id = IDS.size();
        IDS.put(type, id);
        ENTRIES.put(id, new Entry(type, handler));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Payload> void toServer(Payload.Type<T> type, BiConsumer<T, ServerPlayer> handler) {
        add(type, (payload, context) -> {
            if (context.getSender() != null) {
                handler.accept((T) payload, context.getSender());
            }
        });
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Payload> void toClient(Payload.Type<T> type, Consumer<T> handler) {
        add(type, (payload, context) -> {
            if (context.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
                handler.accept((T) payload);
            }
        });
    }

    @Override
    public void sendToServer(Payload payload) {
        CHANNEL.sendToServer(new Message(payload));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, Payload payload) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Message(payload));
    }

    @Override
    public void sendToTracking(ServerLevel level, BlockPos pos, Payload payload) {
        CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)), new Message(payload));
    }
}
