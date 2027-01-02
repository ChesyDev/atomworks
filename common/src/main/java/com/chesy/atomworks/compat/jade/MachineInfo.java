package com.chesy.atomworks.compat.jade;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.content.accelerator.BeamRing;
import com.chesy.atomworks.content.accelerator.CollisionChamberBlockEntity;
import com.chesy.atomworks.content.accelerator.IonInjectorBlockEntity;
import com.chesy.atomworks.content.accelerator.SuperconductingMagnetBlockEntity;
import com.chesy.atomworks.content.decor.BunsenBurnerBlockEntity;
import com.chesy.atomworks.content.fusion.FusionControllerBlockEntity;
import com.chesy.atomworks.content.fusion.FusionOutputBlockEntity;
import com.chesy.atomworks.content.fusion.FusionPart;
import com.chesy.atomworks.content.gas.AtmosphericIntakeBlockEntity;
import com.chesy.atomworks.content.gas.DistillationTrayBlockEntity;
import com.chesy.atomworks.content.knowledge.ElementDisplayBlockEntity;
import com.chesy.atomworks.content.nuclear.BreedingBlanketBlockEntity;
import com.chesy.atomworks.content.nuclear.ControlRodDriveBlockEntity;
import com.chesy.atomworks.content.nuclear.FissionCoreBlockEntity;
import com.chesy.atomworks.content.nuclear.ReactorControllerBlockEntity;
import com.chesy.atomworks.content.nuclear.ReactorPortBlockEntity;
import com.chesy.atomworks.content.nuclear.SpentFuelRackBlockEntity;
import com.chesy.atomworks.content.power.AccumulatorBlockEntity;
import com.chesy.atomworks.content.power.RecipeGeneratorBlockEntity;
import com.chesy.atomworks.content.power.SolarArrayBlockEntity;
import com.chesy.atomworks.content.power.SteamTurbineBlockEntity;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.element.ElementHolder;
import com.chesy.atomworks.element.ElementItem;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.IElementHelper;

import java.util.ArrayList;
import java.util.List;

/** State of our blocks below their name. The client knows all of it already, because the goggles show it too. Jade adds items and fluids itself. */
enum MachineInfo implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation ID = Constants.id("machine");
    private static final int WORK = 0xFF2F9FC4;
    private static final int BEAM = 0xFF9A5BD6;
    private static final int CHARGE = 0xFFC58B2A;
    private static final int HEAT = 0xFFC8528F;
    /** The comparator signals of a core that gets hot and of one that is close to a meltdown. */
    private static final int HOT = 10;
    private static final int ALARM = 12;

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        ItemStack stack = new ItemStack(accessor.getBlock());
        if (stack.getItem() instanceof ElementHolder holder && holder.getElement(stack) != null) {
            tooltip.add(ElementItem.describe(holder.getElement(stack)));
        }
        BlockEntity entity = accessor.getBlockEntity();
        FusionControllerBlockEntity fusion = entity instanceof FusionControllerBlockEntity controller ? controller
            : FusionPart.controller(accessor.getLevel(), accessor.getPosition(), accessor.getBlockState());
        if (fusion != null) {
            fusion(tooltip, fusion);
        } else if (entity instanceof IonInjectorBlockEntity injector) {
            beam(tooltip, injector);
        } else if (entity instanceof CollisionChamberBlockEntity chamber && chamber.injector() != null) {
            beam(tooltip, chamber.injector());
        } else if (entity instanceof MachineBlockEntity machine) {
            if (machine.isRunning()) {
                bar(tooltip, machine.progressFraction(0), WORK, null);
            }
            machine.waitReasons().forEach(tooltip::add);
        } else if (entity instanceof FissionCoreBlockEntity core) {
            core(tooltip, core);
        } else if (entity instanceof ReactorControllerBlockEntity || entity instanceof SpentFuelRackBlockEntity || entity instanceof BreedingBlanketBlockEntity || entity instanceof SteamTurbineBlockEntity) {
            goggleLine(tooltip, (IHaveGoggleInformation) entity, 1);
            goggleLine(tooltip, (IHaveGoggleInformation) entity, 2);
        } else if (entity instanceof AccumulatorBlockEntity accumulator) {
            bar(tooltip, accumulator.fill(), CHARGE, null);
            goggleLine(tooltip, accumulator, 2);
        } else if (entity instanceof SuperconductingMagnetBlockEntity magnet) {
            tooltip.add(magnet.isCold() ? text("cold").withStyle(ChatFormatting.AQUA) : goggles("magnet_warm").withStyle(ChatFormatting.GOLD));
        } else if (entity instanceof ElementDisplayBlockEntity display && display.element() != null) {
            Element element = display.element();
            tooltip.add(element.displayName().withColor(element.category.color));
            tooltip.add(ElementItem.describe(element));
        } else if (entity instanceof AtmosphericIntakeBlockEntity || entity instanceof DistillationTrayBlockEntity || entity instanceof ControlRodDriveBlockEntity
            || entity instanceof ReactorPortBlockEntity || entity instanceof SolarArrayBlockEntity || entity instanceof BunsenBurnerBlockEntity) {
            goggleLine(tooltip, (IHaveGoggleInformation) entity, 1);
        }
        if (entity instanceof KineticBlockEntity kinetic && isOurs(accessor)) {
            rotation(tooltip, kinetic);
        }
    }

    private static boolean isOurs(BlockAccessor accessor) {
        return BuiltInRegistries.BLOCK.getKey(accessor.getBlock()).getNamespace().equals(Constants.MOD_ID);
    }

    /** Generators show what they give, everything else how fast it turns. */
    private static void rotation(ITooltip tooltip, KineticBlockEntity kinetic) {
        float speed = Math.abs(kinetic.getSpeed());
        float output = kinetic instanceof RecipeGeneratorBlockEntity generator ? generator.output() : kinetic instanceof FusionOutputBlockEntity column ? column.output()
            : kinetic instanceof SteamTurbineBlockEntity turbine ? turbine.first().output()
            : kinetic instanceof SolarArrayBlockEntity solar ? solar.step() * SolarArrayBlockEntity.STEP_OUTPUT : 0;
        if (kinetic.isOverStressed()) {
            tooltip.add(text("overstressed").withStyle(ChatFormatting.RED));
        } else if (output > 0) {
            tooltip.add(text("generates", String.format("%,d", Math.round(output)), Math.round(speed)).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(speed == 0 ? text("no_rotation").withStyle(ChatFormatting.DARK_GRAY) : text("speed", Math.round(speed)).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void beam(ITooltip tooltip, IonInjectorBlockEntity injector) {
        BeamRing ring = injector.ring();
        if (!ring.isClosed()) {
            boolean limit = ring.problem() == null || ring.status() == BeamRing.Status.TOO_LONG;
            Object detail = !limit ? ring.problem().toShortString() : ring.status() == BeamRing.Status.TOO_LONG ? BeamRing.MAX_LENGTH : BeamRing.MIN_LENGTH;
            tooltip.add(goggles(ring.status().key(), detail).withStyle(ChatFormatting.GOLD));
            return;
        }
        if (injector.neededEnergy() > 0) {
            bar(tooltip, injector.energyFraction(), BEAM, goggles("beam_energy", Math.round(injector.energy()), injector.neededEnergy()));
        }
        if (injector.problem() != IonInjectorBlockEntity.Problem.NONE) {
            tooltip.add(goggles(injector.problem().key()).withStyle(ChatFormatting.GOLD));
        }
    }

    private static void core(ITooltip tooltip, FissionCoreBlockEntity core) {
        int signal = core.comparatorSignal();
        ChatFormatting color = signal >= ALARM ? ChatFormatting.RED : signal >= HOT ? ChatFormatting.GOLD : ChatFormatting.GREEN;
        tooltip.add(goggles("core_flux", Component.literal(Math.round(core.flux() * 100) + "%").withStyle(ChatFormatting.AQUA)));
        tooltip.add(goggles("core_temperature", Component.literal(Math.round(core.temperature()) + " \u00b0C").withStyle(color)));
        List<Component> warnings = new ArrayList<>();
        core.addToTooltip(warnings, false);
        warnings.forEach(line -> tooltip.add(withoutIndent(line)));
    }

    private static void fusion(ITooltip tooltip, FusionControllerBlockEntity controller) {
        goggleLine(tooltip, controller, 1);
        FusionControllerBlockEntity.Phase phase = controller.phase();
        if (phase != FusionControllerBlockEntity.Phase.COLD || controller.heat() > 0) {
            MutableComponent temperature = goggles("fusion_temperature", Math.round(controller.visuals().temperature()));
            if (phase == FusionControllerBlockEntity.Phase.HEATING) {
                bar(tooltip, controller.heat(), HEAT, temperature);
            } else {
                tooltip.add(temperature.withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }

    /** One line of the goggle text, line 0 is the name of the block. */
    private static void goggleLine(ITooltip tooltip, IHaveGoggleInformation entity, int index) {
        List<Component> lines = new ArrayList<>();
        entity.addToGoggleTooltip(lines, false);
        if (index < lines.size()) {
            tooltip.add(withoutIndent(lines.get(index)));
        }
    }

    /** Create puts spaces in front of every goggle line and the text behind them. */
    private static Component withoutIndent(Component line) {
        if (!line.getString().startsWith(" ") || line.getSiblings().isEmpty()) {
            return line;
        }
        MutableComponent result = Component.empty().withStyle(line.getStyle());
        line.getSiblings().forEach(result::append);
        return result;
    }

    private static void bar(ITooltip tooltip, float fraction, int color, Component text) {
        IElementHelper helper = IElementHelper.get();
        Component label = text == null ? Component.literal(Math.round(fraction * 100) + "%") : text;
        tooltip.add(helper.progress(fraction, label, helper.progressStyle().color(color), BoxStyle.getNestedBox(), true));
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("jade.atomworks." + key, args);
    }

    private static MutableComponent goggles(String key, Object... args) {
        return Component.translatable("goggles.atomworks." + key, args);
    }

    @Override
    public ResourceLocation getUid() {
        return ID;
    }
}
