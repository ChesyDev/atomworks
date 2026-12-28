package com.chesy.atomworks.gametest;

import com.chesy.atomworks.Constants;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraft.server.level.ServerLevel;

/** Prepares the headless test server. Runs after all mods registered their tests. */
public class FabricGameTests implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        if (System.getProperty("fabric-api.gametest") == null) {
            return;
        }
        // Tests of other mods would fail, their structures are not in the jars.
        GameTestRegistry.getAllTestFunctions().removeIf(test -> !test.getTestName().startsWith(Constants.MOD_ID + "."));
        // A level without players stops ticking after 300 ticks.
        ServerTickEvents.START_WORLD_TICK.register(ServerLevel::resetEmptyTime);
    }
}
