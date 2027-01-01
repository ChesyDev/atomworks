package com.chesy.atomworks.content.reaction;

import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.platform.Services;

public final class ReactionContent {
    private ReactionContent() {
    }

    public static void init() {
        CommonEvents.PLAYER_TICK.add(WaterReactions::tick);
        Services.NETWORK.toClient(GasOutlinePayload.TYPE, GasOutlinePayload.CODEC, payload -> GasOutlines.show(payload));
        CommonEvents.PLAYER_TICK.add(GasCommand::tick);
        CommonEvents.COMMANDS.add(GasCommand::register);
        CommonEvents.SERVER_TICK.add(GasClouds::tick);
        CommonEvents.SERVER_STOPPED.add(server -> {
            GasClouds.clear();
            GasExposure.clear();
            GasCommand.clear();
        });
        ReactionTests.init();
    }
}
