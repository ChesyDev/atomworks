package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.mixin.equipment.ServerGamePacketListenerAccessor;
import com.chesy.atomworks.platform.Services;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server side of the jetpack: it burns hydrogen, keeps the player from fall damage and tells everyone around who is flying. */
public final class JetpackFlight {
    /** The player started or stopped to use the jetpack. */
    public record Input(JetpackMode mode) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(Constants.id("jetpack_input"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Input> STREAM_CODEC = StreamCodec.composite(JetpackMode.STREAM_CODEC, Input::mode, Input::new);

        @Override
        public Type<Input> type() {
            return TYPE;
        }
    }

    /** Lets other clients draw the flames of a player. */
    public record State(int entity, JetpackMode mode) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(Constants.id("jetpack_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, State::entity,
            JetpackMode.STREAM_CODEC, State::mode, State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    private static final class Flight {
        private JetpackMode mode = JetpackMode.OFF;
        private int debt;
        private int age;
    }

    /** The tank is only changed in portions, every change is sent to the client. */
    private static final int PORTION = 40;
    /** Clients that come closer later learn about the flight with the next repeat. */
    public static final int REPEAT = 20;
    private static final double SAFE_FALL = -0.6;
    private static final Map<UUID, Flight> FLIGHTS = new HashMap<>();

    private JetpackFlight() {
    }

    static void init() {
        Services.NETWORK.toServer(Input.TYPE, Input.STREAM_CODEC, (payload, player) -> set(player, payload.mode()));
        Services.NETWORK.toClient(State.TYPE, State.STREAM_CODEC, payload -> JetpackClient.receive(payload));
        CommonEvents.PLAYER_TICK.add(JetpackFlight::tick);
        CommonEvents.PLAYER_JOIN.add(player -> FLIGHTS.remove(player.getUUID()));
        CommonEvents.SERVER_STOPPED.add(server -> FLIGHTS.clear());
    }

    /** True if the player wears a jetpack with gas and is in a state in which it can burn. */
    public static boolean canFly(Player player) {
        return player.isAlive() && !player.getAbilities().flying && !player.isSpectator() && !player.isPassenger() && !player.isSleeping() && !player.isEyeInFluid(FluidTags.WATER)
            && FluidContainerItem.amount(HydrogenJetpackItem.worn(player)) > 0;
    }

    public static void set(ServerPlayer player, JetpackMode mode) {
        Flight flight = FLIGHTS.get(player.getUUID());
        if (mode == JetpackMode.OFF || !canFly(player)) {
            if (flight != null) {
                stop(player, flight);
            }
            return;
        }
        if (flight == null) {
            FLIGHTS.put(player.getUUID(), flight = new Flight());
        }
        if (flight.mode != mode) {
            flight.mode = mode;
            tell(player, mode);
        }
    }

    private static void tick(ServerPlayer player) {
        Flight flight = FLIGHTS.get(player.getUUID());
        if (flight == null) {
            return;
        }
        if (!canFly(player)) {
            stop(player, flight);
            return;
        }
        flight.debt += flight.mode.use;
        if (flight.debt >= PORTION) {
            pay(player, flight);
        }
        if (player.getKnownMovement().y > SAFE_FALL) {
            player.resetFallDistance();
        }
        if (player.connection != null) {
            ((ServerGamePacketListenerAccessor) player.connection).atomworks$setAboveGroundTickCount(0);
        }
        if (++flight.age % REPEAT == 0) {
            tell(player, flight.mode);
        }
    }

    private static void pay(ServerPlayer player, Flight flight) {
        ItemStack stack = HydrogenJetpackItem.worn(player);
        if (!stack.isEmpty()) {
            FluidContainerItem.drain(stack, flight.debt, player);
        }
        flight.debt = 0;
    }

    private static void stop(ServerPlayer player, Flight flight) {
        pay(player, flight);
        FLIGHTS.remove(player.getUUID());
        tell(player, JetpackMode.OFF);
    }

    private static void tell(ServerPlayer player, JetpackMode mode) {
        Services.NETWORK.sendToTracking((ServerLevel) player.level(), player.blockPosition(), new State(player.getId(), mode));
    }
}
