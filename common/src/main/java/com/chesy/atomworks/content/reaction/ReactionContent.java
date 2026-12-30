package com.chesy.atomworks.content.reaction;

import com.chesy.atomworks.event.CommonEvents;

public final class ReactionContent {
    private ReactionContent() {
    }

    public static void init() {
        CommonEvents.PLAYER_TICK.add(WaterReactions::tick);
        CommonEvents.SERVER_TICK.add(GasClouds::tick);
        CommonEvents.SERVER_STOPPED.add(server -> {
            GasClouds.clear();
            GasExposure.clear();
        });
        ReactionTests.init();
    }
}
