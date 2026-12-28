package com.chesy.atomworks;

import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ForgeClientHelper;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class AtomworksForgeClient {
    private AtomworksForgeClient() {
    }

    public static void init(IEventBus modBus) {
        AtomworksClient.init();
        modBus.addListener(ForgeClientHelper::onRegisterRenderers);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            ForgeClientHelper.onSetup();
            ClientEvents.SETUP.forEach(Runnable::run);
        }));
        modBus.addListener((RegisterKeyMappingsEvent event) -> ClientEvents.KEYS.forEach(event::register));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> ClientEvents.LAYERS.forEach(event::registerLayerDefinition));
        modBus.addListener((RegisterGuiOverlaysEvent event) -> event.registerAboveAll("hud", (gui, graphics, partialTick, width, height) -> {
            if (!Minecraft.getInstance().options.hideGui) {
                ClientEvents.HUD.forEach(hud -> hud.accept(graphics, partialTick));
            }
        }));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                ClientEvents.TICK.forEach(tick -> tick.accept(Minecraft.getInstance()));
            }
        });
    }
}
