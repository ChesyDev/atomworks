package com.chesy.atomworks.content.bomb;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;

public final class BombClient {
    static final PartialModel LAMP = PartialModel.of(Constants.id("block/nuclear_bomb/lamp"));

    private BombClient() {
    }

    public static void init() {
        ClientServices.CLIENT.registerRenderer(BombContent.BOMB_ENTITY, BombRenderer::new);
        ClientEvents.TICK.add(BlastEffects::tick);
        ClientEvents.HUD.add(BlastEffects::flash);
        ClientEvents.SETUP.add(() -> MachineTooltips.register(BombContent.BOMB.get()));
    }
}
