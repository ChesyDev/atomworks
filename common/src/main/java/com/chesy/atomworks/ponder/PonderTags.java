package com.chesy.atomworks.ponder;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.registry.ModItems;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public final class PonderTags {
    public static final ResourceLocation GASES = Constants.id("gas_processing");
    public static final ResourceLocation CHEMISTRY = Constants.id("chemistry");
    public static final ResourceLocation ELECTRONICS = Constants.id("electronics");
    public static final ResourceLocation ELECTRICITY = Constants.id("electricity");
    public static final ResourceLocation NUCLEAR = Constants.id("nuclear_power");
    public static final ResourceLocation ACCELERATOR = Constants.id("accelerator");
    public static final ResourceLocation FUSION = Constants.id("fusion_power");
    public static final ResourceLocation LABORATORY = Constants.id("laboratory");

    private PonderTags() {
    }

    static void register(PonderTagRegistrationHelper<ResourceLocation> helper) {
        tag(helper, "gas_processing", "Gas Processing", "Collect gases, cool them down and split them into pure elements",
            "atmospheric_intake", "cryocooler", "distillation_base", "distillation_tray", "natural_gas_vent", "brimstone_vent", "canister", "cryogenic_tank", "gas_turbine");
        tag(helper, "chemistry", "Chemistry", "Machines that turn one substance into another",
            "chemical_reactor", "electrolyzer", "centrifuge", "arc_furnace");
        tag(helper, "electronics", "Electronics", "From molten silicon to finished circuits",
            "laser_etcher", "crystal_puller", "solar_array", "silicon_boule", "silicon_wafer", "ruby_lens", "garnet_lens", "excimer_cell", "basic_circuit");
        tag(helper, "electricity", "Electricity", "Send power over long distances and into machines of other mods",
            "electric_generator", "electric_motor", "copper_cable", "aluminum_cable", "superconducting_cable", "lithium_battery");
        tag(helper, "nuclear_power", "Nuclear Power", "Reactors, isotopes and how to stay healthy near them",
            "fission_core", "graphite_moderator", "control_rod_drive", "reactor_controller", "reactor_casing", "reactor_port", "steam_turbine", "cooling_tower", "spent_fuel_rack", "breeding_blanket", "waste_cask", "control_gauge", "warning_light", "alarm_siren", "emergency_button", "nuclear_bomb", "radioisotope_generator", "lead_lined_casing", "lead_glass", "geiger_counter", "hazmat_chestplate", "iodine_tablets");
        tag(helper, "accelerator", "Particle Accelerator", "Smash atoms together to make the heaviest elements",
            "collision_chamber", "ion_injector", "beam_pipe", "superconducting_magnet", "empty_ion_trap");
        tag(helper, "fusion_power", "Fusion Power", "Everything a tokamak needs",
            "fusion_controller", "fusion_vessel", "fusion_coil", "fusion_glass");
        tag(helper, "laboratory", "Laboratory", "Tools and blocks to discover and show the elements",
            "element_display", "bunsen_burner", "empty_lamp", "neon_lamp", "periodic_handbook", "spectrometer");

        add(helper, AllCreatePonderTags.KINETIC_SOURCES, "electric_motor", "gas_turbine", "steam_turbine", "accumulator", "solar_array", "radioisotope_generator", "fusion_controller");
        add(helper, AllCreatePonderTags.KINETIC_APPLIANCES, "electric_generator", "atmospheric_intake", "cryocooler", "electrolyzer", "centrifuge", "chemical_reactor", "arc_furnace",
            "crystal_puller", "laser_etcher", "ion_injector", "cooling_tower");
        add(helper, AllCreatePonderTags.FLUIDS, "atmospheric_intake", "distillation_base", "canister", "cryogenic_tank");
        add(helper, AllCreatePonderTags.REDSTONE, "control_gauge", "warning_light", "emergency_button", "control_rod_drive", "reactor_controller", "accumulator");
        add(helper, AllCreatePonderTags.DECORATION, "element_display", "neon_lamp", "white_led_panel", "server_rack", "stainless_steel_casing");
    }

    /** The first component is the icon. */
    private static void tag(PonderTagRegistrationHelper<ResourceLocation> helper, String id, String title, String description, String... components) {
        ResourceLocation tag = Constants.id(id);
        helper.registerTag(tag).addToIndex().item(ModItems.get(components[0]), true, false).title(title).description(description).register();
        add(helper, tag, components);
    }

    private static void add(PonderTagRegistrationHelper<ResourceLocation> helper, ResourceLocation tag, String... components) {
        for (String component : components) {
            helper.addTagToComponent(Constants.id(component), tag);
        }
    }
}
