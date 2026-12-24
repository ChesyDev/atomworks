package com.chesy.atomworks.ponder;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.ponder.scenes.ChemistryScenes;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import net.createmod.ponder.api.registration.MultiSceneBuilder;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;

public final class PonderScenes {
    private PonderScenes() {
    }

    static void register(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        of(helper, "centrifuge")
            .addStoryBoard("centrifuge", ChemistryScenes::centrifuge, PonderTags.CHEMISTRY, AllCreatePonderTags.KINETIC_APPLIANCES);
    }

    private static MultiSceneBuilder of(PonderSceneRegistrationHelper<ResourceLocation> helper, String... components) {
        return helper.forComponents(Arrays.stream(components).map(Constants::id).toList());
    }
}
