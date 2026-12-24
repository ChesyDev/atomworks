package com.chesy.atomworks.ponder;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.event.ClientEvents;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.resources.ResourceLocation;

/** Ponder scenes and tags. The structures and the language keys come from tools/content/ponder_structures.py. */
public class AtomworksPonderPlugin implements PonderPlugin {
    public static void register() {
        PonderIndex.addPlugin(new AtomworksPonderPlugin());
        if (PonderCheck.isWanted()) {
            ClientEvents.TICK.add(new PonderCheck());
        }
    }

    @Override
    public String getModId() {
        return Constants.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        PonderScenes.register(helper);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        PonderTags.register(helper);
    }
}
