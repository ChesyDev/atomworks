package com.chesy.atomworks.registry;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.element.DataFiles;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.element.ElementItem;
import com.chesy.atomworks.platform.Services;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** Items without own behaviour: element forms, alloys, minerals and components. Everything else lives in its content package. */
public final class ModItems {
    private static final String[] COMPONENTS = {
        "alumina", "caustic_soda", "yellowcake", "enriched_uranium", "depleted_uranium", "slag", "anode_sludge",
        "light_lanthanide_concentrate", "heavy_lanthanide_concentrate", "platinum_group_residue",
        "graphite_electrode", "carbon_fiber", "polymer_sheet", "silicon_boule", "silicon_wafer", "gallium_arsenide_boule", "gallium_arsenide_wafer",
        "ruby_boule", "ruby_lens", "garnet_boule", "garnet_lens", "empty_excimer_cell", "excimer_cell",
        "basic_circuit", "processor", "quantum_processor", "solar_cell", "lithium_cell", "neodymium_magnet", "samarium_magnet",
        "superconducting_wire", "superconducting_coil", "turbine_blade",
        "empty_fuel_rod", "uranium_fuel_rod", "mox_fuel_rod", "thorium_fuel_rod", "spent_fuel_rod", "hot_spent_fuel_rod", "nuclear_waste", "vitrified_waste", "control_rod",
        "empty_ion_trap", "red_phosphor", "green_phosphor", "blue_phosphor"
    };

    private ModItems() {
    }

    static void init() {
        for (Element element : Element.ALL) {
            for (String id : forms(element)) {
                register(id, () -> new ElementItem(element, new Item.Properties()), Tab.ELEMENTS);
            }
        }
        for (JsonElement entry : DataFiles.array("alloys")) {
            JsonObject alloy = entry.getAsJsonObject();
            String id = alloy.get("id").getAsString();
            simple(id + "_ingot", Tab.MATERIALS);
            if (alloy.get("nugget").getAsBoolean()) {
                simple(id + "_nugget", Tab.MATERIALS);
            }
            if (alloy.get("plate").getAsBoolean()) {
                simple(id + "_plate", Tab.MATERIALS);
            }
        }
        for (String id : COMPONENTS) {
            simple(id, Tab.MATERIALS);
        }
        for (JsonElement entry : DataFiles.array("minerals")) {
            String id = entry.getAsJsonObject().get("id").getAsString();
            if (!id.equals("native_sulfur") && !id.equals("manganese_nodule")) {
                simple(id, Tab.MATERIALS);
            }
        }
    }

    private static String[] forms(Element element) {
        return switch (element.kind) {
            case METAL -> element.hasPlate
                ? new String[]{element.id + "_ingot", element.id + "_nugget", element.id + "_dust", element.id + "_plate"}
                : new String[]{element.id + "_ingot", element.id + "_nugget", element.id + "_dust"};
            case CRYSTAL -> new String[]{element.crystalId(), element.crystalId() + "_dust"};
            case EXISTING -> new String[]{element.id + "_dust"};
            case TRAPPED -> new String[]{element.id + "_ion_trap"};
            case FLUID -> new String[0];
        };
    }

    private static void simple(String id, Tab tab) {
        register(id, () -> new Item(new Item.Properties()), tab);
    }

    public static <T extends Item> RegistryHandler<T> register(String id, Supplier<T> item, Tab tab) {
        RegistryHandler<T> handler = Services.REGISTRY.register(Registries.ITEM, id, item);
        tab.add(handler);
        return handler;
    }

    /** Looks up one of our items by id. Only valid after registration. */
    public static Item get(String id) {
        return BuiltInRegistries.ITEM.get(Constants.id(id));
    }

    public static ItemStack stack(String id) {
        return new ItemStack(get(id));
    }
}
