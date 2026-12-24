package com.chesy.atomworks;

import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.registry.ModFluids;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class AtomworksFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        AtomworksClient.init();
        ModFluids.all().forEach(handler -> {
            FluidDefinition definition = handler.get().definition();
            FluidRenderHandlerRegistry.INSTANCE.register(handler.get(), new SimpleFluidRenderHandler(
                Constants.id(definition.kind().texture(false)), Constants.id(definition.kind().texture(true)), definition.color()));
        });
        ClientEvents.KEYS.forEach(KeyBindingHelper::registerKeyBinding);
        ClientEvents.LAYERS.forEach((layer, definition) -> EntityModelLayerRegistry.registerModelLayer(layer, definition::get));
        ClientTickEvents.END_CLIENT_TICK.register(client -> ClientEvents.TICK.forEach(tick -> tick.accept(client)));
        HudRenderCallback.EVENT.register((graphics, delta) -> ClientEvents.HUD.forEach(hud -> hud.accept(graphics, delta)));
        ClientEvents.SETUP.forEach(Runnable::run);
    }
}
