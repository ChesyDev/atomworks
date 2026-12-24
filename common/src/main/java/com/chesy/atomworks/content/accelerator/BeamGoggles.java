package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.recipe.CountedIngredient;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.recipe.RecipeInputs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Goggle lines about the ring, the same for injector and chamber. Only called on the client. */
final class BeamGoggles {
    private static final int MAX_HINTS = 4;

    private BeamGoggles() {
    }

    static void describe(List<Component> tooltip, IonInjectorBlockEntity injector) {
        BeamRing ring = injector.ring();
        ring(tooltip, ring);
        if (!ring.isClosed()) {
            return;
        }
        MutableComponent energy = number(injector.energy()).withStyle(ChatFormatting.LIGHT_PURPLE);
        if (injector.neededEnergy() > 0) {
            GoggleText.line(tooltip, "beam_energy", ChatFormatting.GRAY, energy, number(injector.neededEnergy()).withStyle(ChatFormatting.GOLD));
            GoggleText.progress(tooltip, injector.energyFraction());
        } else if (injector.energy() > 0) {
            GoggleText.line(tooltip, "beam_fading", ChatFormatting.GRAY, energy);
        }
        GoggleText.line(tooltip, "beam_strongest", ChatFormatting.GRAY, number(injector.strongest()).withStyle(ChatFormatting.AQUA));
        IonInjectorBlockEntity.Problem problem = injector.problem();
        GoggleText.line(tooltip, problem.key(), problem == IonInjectorBlockEntity.Problem.NONE ? ChatFormatting.GREEN : ChatFormatting.GOLD);
        hints(tooltip, injector, problem);
    }

    /** Without an injector the chamber walks the ring on its own, this only happens while somebody looks at it. */
    static void describe(List<Component> tooltip, CollisionChamberBlockEntity chamber) {
        IonInjectorBlockEntity injector = chamber.injector();
        if (injector != null) {
            describe(tooltip, injector);
        } else {
            ring(tooltip, BeamRing.scan(chamber.getLevel(), chamber.getBlockPos()));
        }
    }

    private static MutableComponent number(float value) {
        return Component.literal(value < 10 && value != Math.round(value) ? String.format("%.1f", value) : String.valueOf(Math.round(value)));
    }

    private static void ring(List<Component> tooltip, BeamRing ring) {
        GoggleText.line(tooltip, "ring_length", ChatFormatting.GRAY, Component.literal(String.valueOf(ring.length())).withStyle(ChatFormatting.AQUA));
        if (!ring.magnets().isEmpty()) {
            GoggleText.line(tooltip, "ring_magnets", ChatFormatting.GRAY, Component.literal(String.valueOf(ring.coldMagnets())).withStyle(ChatFormatting.AQUA), ring.magnets().size());
        }
        if (ring.isClosed()) {
            return;
        }
        BlockPos problem = ring.problem();
        int limit = ring.status() == BeamRing.Status.TOO_LONG ? BeamRing.MAX_LENGTH : BeamRing.MIN_LENGTH;
        GoggleText.line(tooltip, ring.status().key(), ChatFormatting.GOLD, problem == null || ring.status() == BeamRing.Status.TOO_LONG ? limit : problem.toShortString());
        if (problem != null) {
            BeamEffects.outline(problem);
        }
    }

    /** Names what goes with the target or the projectile that is already there. */
    private static void hints(List<Component> tooltip, IonInjectorBlockEntity injector, IonInjectorBlockEntity.Problem problem) {
        Level level = injector.getLevel();
        boolean wantsTarget = problem == IonInjectorBlockEntity.Problem.NO_TARGET;
        if (!wantsTarget && problem != IonInjectorBlockEntity.Problem.NO_PROJECTILE && problem != IonInjectorBlockEntity.Problem.WRONG_PAIR) {
            return;
        }
        BlockPos chamberPos = injector.ring().chamber();
        ItemStack target = chamberPos != null && level.getBlockEntity(chamberPos) instanceof CollisionChamberBlockEntity chamber
            ? chamber.inventory().getItem(CollisionChamberBlockEntity.TARGET) : ItemStack.EMPTY;
        Map<String, Component> names = new LinkedHashMap<>();
        for (MachineRecipe recipe : RecipeInputs.recipes(level, MachineRecipeType.COLLISION)) {
            if (recipe.items().isEmpty()) {
                continue;
            }
            Component name = wantsTarget ? injector.isProjectile(recipe) ? name(recipe.items().get(0)) : null : recipe.items().get(0).test(target) ? projectile(recipe) : null;
            if (name != null) {
                names.putIfAbsent(name.getString(), name);
            }
        }
        if (names.isEmpty()) {
            return;
        }
        MutableComponent list = Component.empty();
        int count = 0;
        for (Component name : names.values()) {
            if (count == MAX_HINTS) {
                list.append(", ...");
                break;
            }
            list.append(count++ == 0 ? "" : ", ").append(name);
        }
        GoggleText.line(tooltip, "beam_fits", ChatFormatting.DARK_GRAY, list.withStyle(ChatFormatting.GRAY));
    }

    @Nullable
    private static Component name(CountedIngredient ingredient) {
        List<ItemStack> stacks = ingredient.displayStacks();
        return stacks.isEmpty() ? null : stacks.get(0).getHoverName();
    }

    @Nullable
    private static Component projectile(MachineRecipe recipe) {
        if (recipe.items().size() > 1) {
            return name(recipe.items().get(1));
        }
        return recipe.fluids().isEmpty() || recipe.fluids().get(0).options().isEmpty() ? null : Services.FLUIDS.name(recipe.fluids().get(0).options().get(0));
    }
}
