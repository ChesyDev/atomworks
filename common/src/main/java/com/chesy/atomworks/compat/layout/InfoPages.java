package com.chesy.atomworks.compat.layout;

import com.chesy.atomworks.content.nuclear.Decay;
import com.chesy.atomworks.Constants;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import java.util.List;
import java.util.stream.Stream;

/** Texts for things that no recipe explains, such as gases from the atmospheric intake. */
public final class InfoPages {
    /** The page belongs to all items and fluids of its lists. */
    public record Page(String id, List<ItemStack> items, List<Fluid> fluids) {
        public ResourceLocation location() {
            return Constants.id("info/" + id);
        }

        public Component text() {
            return ViewerText.of("info." + id);
        }
    }

    private InfoPages() {
    }

    public static List<Page> all() {
        return List.of(
            page("air", List.of("atmospheric_intake"), "air"),
            page("nether_air", List.of(), "nether_air"),
            page("end_air", List.of(), "end_air"),
            page("seawater", List.of(), "seawater"),
            page("natural_gas", List.of("natural_gas_vent"), "natural_gas"),
            page("sulfur_dioxide", List.of("brimstone_vent"), "sulfur_dioxide"),
            page("helium_3", List.of(), "helium_3"),
            page("decay", Decay.items(), "tritium", "radon"),
            page("accelerator", List.of("ion_injector", "beam_pipe", "superconducting_magnet", "collision_chamber")),
            page("fission", List.of("fission_core", "graphite_moderator", "control_rod_drive")),
            page("vessel", List.of("reactor_casing", "reactor_controller", "reactor_port")),
            page("spent_fuel", List.of("spent_fuel_rack", "hot_spent_fuel_rod")),
            page("steam", List.of("steam_turbine", "cooling_tower"), "steam", "exhaust_steam"),
            page("cryogenic", List.of("cryogenic_tank"), "liquid_air", "liquid_nitrogen", "liquid_oxygen", "liquid_hydrogen", "liquid_helium"),
            page("waste", List.of("nuclear_waste", "vitrified_waste", "waste_cask")),
            page("electricity", List.of("electric_generator", "electric_motor", "copper_cable", "aluminum_cable", "superconducting_cable", "lithium_battery")),
            page("control_room", List.of("control_gauge", "warning_light", "alarm_siren", "emergency_button")),
            page("bomb", List.of("nuclear_bomb")),
            page("fusion", List.of("fusion_controller", "fusion_vessel", "fusion_coil", "fusion_glass")));
    }

    private static Page page(String id, List<String> items, String... fluids) {
        return new Page(id, items.stream().map(ModItems::stack).filter(stack -> !stack.isEmpty()).toList(), Stream.of(fluids).<Fluid>map(ModFluids::get).toList());
    }
}
