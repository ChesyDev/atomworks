package com.chesy.atomworks.compat.sable;

import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.platform.ClientServices;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.fml.ModList;

public final class SableClient {
    private SableClient() {
    }

    public static void init() {
        EngineRenderer.init();
        ClientServices.CLIENT.registerRenderer(SableContent.ROCKET_ENGINE_ENTITY, context -> new EngineRenderer(EngineRenderer.FIRE));
        ClientServices.CLIENT.registerRenderer(SableContent.NUCLEAR_ENGINE_ENTITY, context -> new EngineRenderer(EngineRenderer.PLASMA));
        ClientServices.CLIENT.setRenderLayer(SableContent.ROCKET_ENGINE, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(SableContent.NUCLEAR_ENGINE, RenderType::cutoutMipped);
        ClientEvents.SETUP.add(() -> MachineTooltips.register(SableContent.ROCKET_ENGINE.get(), SableContent.NUCLEAR_ENGINE.get()));
        if (ModList.get().isLoaded("aeronautics")) {
            ClientServices.CLIENT.setRenderLayer(BalloonContent.LIFTING_GAS_VALVE, RenderType::cutoutMipped);
            ClientEvents.SETUP.add(() -> MachineTooltips.register(BalloonContent.LIFTING_GAS_VALVE.get()));
        }
    }
}
