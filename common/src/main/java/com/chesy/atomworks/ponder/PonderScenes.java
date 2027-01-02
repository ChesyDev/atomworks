package com.chesy.atomworks.ponder;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.ponder.scenes.AcceleratorScenes;
import com.chesy.atomworks.ponder.scenes.ChemistryScenes;
import com.chesy.atomworks.ponder.scenes.ElectricScenes;
import com.chesy.atomworks.ponder.scenes.FusionScenes;
import com.chesy.atomworks.ponder.scenes.GasScenes;
import com.chesy.atomworks.ponder.scenes.HeatScenes;
import com.chesy.atomworks.ponder.scenes.LaboratoryScenes;
import com.chesy.atomworks.ponder.scenes.NuclearScenes;
import com.chesy.atomworks.ponder.scenes.PowerScenes;
import com.chesy.atomworks.ponder.scenes.ReactorScenes;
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

        of(helper, "fission_core", "graphite_moderator", "control_rod_drive", "uranium_fuel_rod", "mox_fuel_rod", "thorium_fuel_rod")
            .addStoryBoard("fission_reactor", NuclearScenes::reactor, PonderTags.NUCLEAR)
            .addStoryBoard("fission_control", NuclearScenes::control, PonderTags.NUCLEAR);
        of(helper, "fission_core", "lead_block", "lead_glass", "lead_lined_casing", "geiger_counter", "iodine_tablets", "hazmat_helmet", "hazmat_chestplate", "hazmat_leggings", "hazmat_boots")
            .addStoryBoard("radiation", NuclearScenes::radiation, PonderTags.NUCLEAR);
        of(helper, "reactor_casing", "reactor_controller", "reactor_port", "fission_core")
            .addStoryBoard("reactor_vessel", ReactorScenes::vessel, PonderTags.NUCLEAR);
        of(helper, "steam_turbine", "cooling_tower")
            .addStoryBoard("steam_turbine", ReactorScenes::turbine, PonderTags.NUCLEAR, AllCreatePonderTags.KINETIC_SOURCES);
        of(helper, "spent_fuel_rack", "hot_spent_fuel_rod")
            .addStoryBoard("spent_fuel", ReactorScenes::spentFuel, PonderTags.NUCLEAR);
        of(helper, "breeding_blanket")
            .addStoryBoard("breeding_blanket", ReactorScenes::blanket, PonderTags.NUCLEAR);
        of(helper, "cryogenic_tank")
            .addStoryBoard("cryogenic_tank", ReactorScenes::cryogenicTank, PonderTags.GASES, AllCreatePonderTags.FLUIDS);
        of(helper, "beam_pipe", "ion_injector", "collision_chamber", "superconducting_magnet")
            .addStoryBoard("particle_accelerator", AcceleratorScenes::ring, PonderTags.ACCELERATOR)
            .addStoryBoard("particle_accelerator", AcceleratorScenes::collision, PonderTags.ACCELERATOR);
        of(helper, "empty_ion_trap")
            .addStoryBoard("particle_accelerator", AcceleratorScenes::collision, PonderTags.ACCELERATOR);
        of(helper, "fusion_controller", "fusion_vessel", "fusion_coil", "fusion_glass")
            .addStoryBoard("fusion_reactor", FusionScenes::build, PonderTags.FUSION)
            .addStoryBoard("fusion_reactor", FusionScenes::run, PonderTags.FUSION);

        of(helper, "electric_generator", "electric_motor", "copper_cable", "aluminum_cable", "superconducting_cable", "lithium_battery")
            .addStoryBoard("electricity", ElectricScenes::electricity, PonderTags.ELECTRICITY);
        of(helper, "control_gauge", "warning_light", "alarm_siren", "emergency_button")
            .addStoryBoard("control_room", ElectricScenes::controlRoom, PonderTags.NUCLEAR, AllCreatePonderTags.REDSTONE);
        of(helper, "waste_cask", "nuclear_waste", "vitrified_waste")
            .addStoryBoard("waste_cask", ElectricScenes::waste, PonderTags.NUCLEAR);
        of(helper, "nuclear_bomb")
            .addStoryBoard("nuclear_bomb", ElectricScenes::bomb, PonderTags.NUCLEAR);

        of(helper, "bunsen_burner")
            .addStoryBoard("bunsen_burner", LaboratoryScenes::bunsenBurner, PonderTags.LABORATORY);
        of(helper, "element_display")
            .addStoryBoard("element_display", LaboratoryScenes::elementDisplay, PonderTags.LABORATORY);
        of(helper, "canister", "empty_lamp", "helium_lamp", "neon_lamp", "argon_lamp", "krypton_lamp", "xenon_lamp")
            .addStoryBoard("canister", LaboratoryScenes::canisters, PonderTags.LABORATORY);
    }

    private static MultiSceneBuilder of(PonderSceneRegistrationHelper<ResourceLocation> helper, String... components) {
        return helper.forComponents(Arrays.stream(components).map(Constants::id).toList());
    }
}
