package com.chesy.atomworks;

import com.chesy.atomworks.compat.sable.SableContent;
import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.platform.NeoForgeNetworkHelper;
import com.chesy.atomworks.platform.NeoForgeRegistryHelper;
import com.chesy.atomworks.platform.NeoForgeStorageHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(Constants.MOD_ID)
public class AtomworksNeoForge {
    public AtomworksNeoForge(IEventBus modBus, Dist dist) {
        Atomworks.init();
        if (ModList.get().isLoaded("sable")) {
            SableContent.init(modBus);
        }
        NeoForgeRegistryHelper.attach(modBus);
        modBus.addListener(NeoForgeStorageHelper::onRegister);
        modBus.addListener(NeoForgeNetworkHelper::onRegister);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> CommonEvents.SETUP.forEach(Runnable::run)));
        modBus.addListener((RegisterGameTestsEvent event) -> event.register(ModGameTests.class));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                CommonEvents.fire(CommonEvents.PLAYER_TICK, player);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                CommonEvents.fire(CommonEvents.PLAYER_JOIN, player);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> CommonEvents.fire(CommonEvents.SERVER_TICK, event.getServer()));
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> CommonEvents.fire(CommonEvents.COMMANDS, event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> CommonEvents.fire(CommonEvents.SERVER_STOPPED, event.getServer()));
        if (dist.isClient()) {
            AtomworksNeoForgeClient.init(modBus);
        }
    }
}
