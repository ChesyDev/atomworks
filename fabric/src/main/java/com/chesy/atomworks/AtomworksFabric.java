package com.chesy.atomworks;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.worldgen.FabricWorldgen;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestRegistry;

public class AtomworksFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Atomworks.init();
        FabricWorldgen.register();
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            GameTestRegistry.register(ModGameTests.class);
        }
        CommonEvents.SETUP.forEach(Runnable::run);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            server.getPlayerList().getPlayers().forEach(player -> CommonEvents.fire(CommonEvents.PLAYER_TICK, player));
            CommonEvents.fire(CommonEvents.SERVER_TICK, server);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> CommonEvents.fire(CommonEvents.PLAYER_JOIN, handler.getPlayer()));
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> CommonEvents.fire(CommonEvents.COMMANDS, dispatcher));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> CommonEvents.fire(CommonEvents.SERVER_STOPPED, server));
    }
}
