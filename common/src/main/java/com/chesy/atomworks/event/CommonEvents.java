package com.chesy.atomworks.event;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Small loader neutral event lists. Add listeners during init, the loader modules call them. */
public final class CommonEvents {
    /** End of every tick of every player on the server. */
    public static final List<Consumer<ServerPlayer>> PLAYER_TICK = new ArrayList<>();
    public static final List<Consumer<ServerPlayer>> PLAYER_JOIN = new ArrayList<>();
    public static final List<Consumer<MinecraftServer>> SERVER_TICK = new ArrayList<>();
    public static final List<Consumer<MinecraftServer>> SERVER_STOPPED = new ArrayList<>();
    public static final List<Consumer<CommandDispatcher<CommandSourceStack>>> COMMANDS = new ArrayList<>();
    /** Runs once after all registries are filled, on both sides. */
    public static final List<Runnable> SETUP = new ArrayList<>();

    private CommonEvents() {
    }

    public static <T> void fire(List<Consumer<T>> listeners, T value) {
        listeners.forEach(listener -> listener.accept(value));
    }
}
