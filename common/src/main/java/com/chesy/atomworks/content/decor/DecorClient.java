package com.chesy.atomworks.content.decor;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.content.nuclear.NuclearContent;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import com.chesy.atomworks.registry.RegistryHandler;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

public final class DecorClient {
    public static final PartialModel PLUME = PartialModel.of(Constants.id("block/bunsen_burner/plume"));
    public static final PartialModel HEART = PartialModel.of(Constants.id("block/bunsen_burner/heart"));
    public static final PartialModel CONE = PartialModel.of(Constants.id("block/bunsen_burner/cone"));

    private DecorClient() {
    }

    public static void init() {
        ClientServices.CLIENT.registerRenderer(DecorContent.BUNSEN_BURNER_ENTITY, BunsenBurnerRenderer::new);
        ClientServices.CLIENT.setRenderLayer(DecorContent.REINFORCED_GLASS, RenderType::translucent);
        ClientServices.CLIENT.setRenderLayer(DecorContent.LEAD_GLASS, RenderType::translucent);
        ClientServices.CLIENT.setRenderLayer(DecorContent.VENT_GRATE, RenderType::cutout);
        DecorContent.LAMPS.forEach(lamp -> ClientServices.CLIENT.setRenderLayer(lamp, RenderType::translucent));
        connect(DecorContent.STAINLESS_STEEL_CASING);
        connect(DecorContent.TITANIUM_CASING);
        connect(DecorContent.LEAD_LINED_CASING);
        connect(NuclearContent.REACTOR_CASING);
        connect(DecorContent.REINFORCED_GLASS);
        connect(DecorContent.LEAD_GLASS);
        ClientEvents.SETUP.add(() -> DecorContent.ALL.forEach(block -> MachineTooltips.register(block.get())));
    }

    /** Uses the sheet (id)_connected.png in the eight by eight layout of Create. */
    private static void connect(RegistryHandler<? extends Block> block) {
        ResourceLocation texture = block.id().withPrefix("block/");
        SimpleCTBehaviour behaviour = new SimpleCTBehaviour(CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL, texture, texture.withSuffix("_connected")));
        CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(block.id(), model -> new CTModel(model, behaviour));
    }
}
