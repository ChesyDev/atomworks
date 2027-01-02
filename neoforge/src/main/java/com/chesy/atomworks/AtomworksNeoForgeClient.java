package com.chesy.atomworks;

import com.chesy.atomworks.compat.sable.SableClient;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.platform.NeoForgeClientHelper;
import com.chesy.atomworks.registry.ModFluids;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class AtomworksNeoForgeClient {
    private AtomworksNeoForgeClient() {
    }

    public static void init(IEventBus modBus) {
        AtomworksClient.init();
        if (ModList.get().isLoaded("sable")) {
            SableClient.init();
        }
        modBus.addListener(NeoForgeClientHelper::onRegisterRenderers);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            NeoForgeClientHelper.onSetup();
            ClientEvents.SETUP.forEach(Runnable::run);
        }));
        modBus.addListener((RegisterKeyMappingsEvent event) -> ClientEvents.KEYS.forEach(event::register));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> ClientEvents.LAYERS.forEach(event::registerLayerDefinition));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(Constants.id("hud"), (graphics, delta) -> ClientEvents.HUD.forEach(hud -> hud.accept(graphics, delta))));
        modBus.addListener(AtomworksNeoForgeClient::registerFluids);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ClientEvents.TICK.forEach(tick -> tick.accept(Minecraft.getInstance())));
    }

    private static void registerFluids(RegisterClientExtensionsEvent event) {
        ModFluids.all().forEach(handler -> {
            FluidDefinition definition = handler.get().definition();
            ResourceLocation still = Constants.id(definition.kind().texture(false));
            ResourceLocation flowing = Constants.id(definition.kind().texture(true));
            event.registerFluidType(new IClientFluidTypeExtensions() {
                @Override
                public ResourceLocation getStillTexture() {
                    return still;
                }

                @Override
                public ResourceLocation getFlowingTexture() {
                    return flowing;
                }

                @Override
                public int getTintColor() {
                    return 0xFF000000 | definition.color();
                }
            }, handler.get().getFluidType());
        });
    }
}
