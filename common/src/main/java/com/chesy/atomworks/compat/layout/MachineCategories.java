package com.chesy.atomworks.compat.layout;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.stream.Stream;

/** Ids, icons and workstations of the machine recipe types, the same in all recipe viewers. */
public final class MachineCategories {
    private MachineCategories() {
    }

    public static ResourceLocation id(MachineRecipeType type) {
        return Constants.id(type.id());
    }

    /** The machine that runs these recipes, it is also the icon. */
    public static ItemStack machine(MachineRecipeType type) {
        return ModItems.stack(blocks(type)[0]);
    }

    /** The machine and everything it needs around it. */
    public static List<ItemStack> workstations(MachineRecipeType type) {
        return Stream.of(blocks(type)).map(ModItems::stack).filter(stack -> !stack.isEmpty()).toList();
    }

    private static String[] blocks(MachineRecipeType type) {
        return switch (type) {
            case LIQUEFACTION -> new String[]{"cryocooler"};
            case DISTILLATION -> new String[]{"distillation_base", "distillation_tray"};
            case ELECTROLYSIS -> new String[]{"electrolyzer"};
            case CENTRIFUGING -> new String[]{"centrifuge"};
            case REACTING -> new String[]{"chemical_reactor"};
            case ARC_SMELTING -> new String[]{"arc_furnace"};
            case CRYSTAL_GROWING -> new String[]{"crystal_puller"};
            case LASER_ETCHING -> new String[]{"laser_etcher"};
            case TURBINE_FUEL -> new String[]{"gas_turbine"};
            case DECAY -> new String[]{"radioisotope_generator"};
            case FISSION, IRRADIATION -> new String[]{"fission_core"};
            case FUEL_COOLING -> new String[]{"spent_fuel_rack"};
            case BREEDING -> new String[]{"breeding_blanket", "fission_core"};
            case CONDENSING -> new String[]{"cooling_tower"};
            case COLLISION -> new String[]{"collision_chamber", "ion_injector", "beam_pipe", "superconducting_magnet"};
            case FUSION -> new String[]{"fusion_controller", "fusion_vessel", "fusion_coil", "fusion_glass"};
        };
    }
}
