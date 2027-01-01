package com.chesy.atomworks;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.platform.ForgeRegistryHelper;
import com.chesy.atomworks.platform.ForgeStorageHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(Constants.MOD_ID)
public class AtomworksForge {
    public AtomworksForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        Atomworks.init();
        ForgeRegistryHelper.attach(modBus);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> CommonEvents.SETUP.forEach(Runnable::run)));
        modBus.addListener((RegisterGameTestsEvent event) -> event.register(ModGameTests.class));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.PlayerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
                CommonEvents.fire(CommonEvents.PLAYER_TICK, player);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                CommonEvents.fire(CommonEvents.PLAYER_JOIN, player);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                CommonEvents.fire(CommonEvents.SERVER_TICK, event.getServer());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> CommonEvents.fire(CommonEvents.COMMANDS, event.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> CommonEvents.fire(CommonEvents.SERVER_STOPPED, event.getServer()));
        ForgeStorageHelper.attach();
        if (FMLEnvironment.dist.isClient()) {
            AtomworksForgeClient.init(modBus);
        }
    }
}
