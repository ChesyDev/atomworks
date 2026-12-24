package com.chesy.atomworks.ponder;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.ponder.scenes.ChemistryScenes;
import com.chesy.atomworks.ponder.scenes.GasScenes;
import com.chesy.atomworks.ponder.scenes.HeatScenes;
import com.chesy.atomworks.ponder.scenes.PowerScenes;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import net.createmod.ponder.api.registration.MultiSceneBuilder;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;

public final class PonderScenes {
    private PonderScenes() {
    }

    static void register(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        of(helper, "atmospheric_intake", "natural_gas_vent", "brimstone_vent")
            .addStoryBoard("atmospheric_intake", GasScenes::atmosphericIntake, PonderTags.GASES, AllCreatePonderTags.KINETIC_APPLIANCES)
            .addStoryBoard("intake_sources", GasScenes::intakeSources, PonderTags.GASES);
        of(helper, "cryocooler")
            .addStoryBoard("cryocooler", GasScenes::cryocooler, PonderTags.GASES, AllCreatePonderTags.KINETIC_APPLIANCES);
        of(helper, "distillation_base", "distillation_tray")
            .addStoryBoard("distillation_column", GasScenes::distillationColumn, PonderTags.GASES, AllCreatePonderTags.FLUIDS);

        of(helper, "electrolyzer")
            .addStoryBoard("electrolyzer", ChemistryScenes::electrolyzer, PonderTags.CHEMISTRY, AllCreatePonderTags.KINETIC_APPLIANCES);
        of(helper, "centrifuge")
            .addStoryBoard("centrifuge", ChemistryScenes::centrifuge, PonderTags.CHEMISTRY, AllCreatePonderTags.KINETIC_APPLIANCES);
        of(helper, "chemical_reactor")
            .addStoryBoard("chemical_reactor", ChemistryScenes::chemicalReactor, PonderTags.CHEMISTRY, AllCreatePonderTags.KINETIC_APPLIANCES);
        of(helper, "arc_furnace")
            .addStoryBoard("arc_furnace", HeatScenes::arcFurnace, PonderTags.CHEMISTRY, AllCreatePonderTags.KINETIC_APPLIANCES);

        of(helper, "crystal_puller", "silicon_boule")
            .addStoryBoard("crystal_puller", HeatScenes::crystalPuller, PonderTags.ELECTRONICS, AllCreatePonderTags.KINETIC_APPLIANCES);
        of(helper, "laser_etcher", "ruby_lens", "garnet_lens", "excimer_cell")
            .addStoryBoard("laser_etcher", HeatScenes::laserEtcher, PonderTags.ELECTRONICS, AllCreatePonderTags.KINETIC_APPLIANCES);

        of(helper, "gas_turbine")
            .addStoryBoard("gas_turbine", PowerScenes::gasTurbine, PonderTags.GASES, AllCreatePonderTags.KINETIC_SOURCES);
        of(helper, "accumulator")
            .addStoryBoard("accumulator", PowerScenes::accumulator, AllCreatePonderTags.KINETIC_SOURCES);
        of(helper, "solar_array")
            .addStoryBoard("solar_array", PowerScenes::solarArray, PonderTags.ELECTRONICS, AllCreatePonderTags.KINETIC_SOURCES);
        of(helper, "radioisotope_generator")
            .addStoryBoard("radioisotope_generator", PowerScenes::radioisotopeGenerator, PonderTags.NUCLEAR, AllCreatePonderTags.KINETIC_SOURCES);
    }

    private static MultiSceneBuilder of(PonderSceneRegistrationHelper<ResourceLocation> helper, String... components) {
        return helper.forComponents(Arrays.stream(components).map(Constants::id).toList());
    }
}
