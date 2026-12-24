package com.chesy.atomworks;

import com.chesy.atomworks.event.CommonEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public class AtomworksFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Atomworks.init();
        CommonEvents.SETUP.forEach(Runnable::run);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            server.getPlayerList().getPlayers().forEach(player -> CommonEvents.fire(CommonEvents.PLAYER_TICK, player));
            CommonEvents.fire(CommonEvents.SERVER_TICK, server);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> CommonEvents.fire(CommonEvents.PLAYER_JOIN, handler.getPlayer()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> CommonEvents.fire(CommonEvents.SERVER_STOPPED, server));
    }
}
