package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Splits a fluid with electricity. The cathode port is on the left side and the anode port on the right side, seen from the front. */
public class ElectrolyzerBlockEntity extends MachineBlockEntity {
    public enum Port {
        CATHODE, ANODE;

        /** World side of the port on a machine that looks in the given direction. */
        public Direction side(Direction front) {
            return this == CATHODE ? front.getClockWise() : front.getCounterClockWise();
        }
    }

    private static final int CAPACITY = 4000;
    private static final int AFTERGLOW = 40;

    private final List<MachineTank> input = List.of(tanks.get(0));
    private final List<MachineTank> cathode = List.of(tanks.get(1));
    private final List<MachineTank> anode = List.of(tanks.get(2));
    private final Fluid[] products = {Fluids.EMPTY, Fluids.EMPTY};
    private int afterglow;

    private final LerpedFloat[] levels = {LerpedFloat.linear(), LerpedFloat.linear(), LerpedFloat.linear()};
    private final LerpedFloat activity = LerpedFloat.linear();
    private float bubbles;
    private float previousBubbles;

    public ElectrolyzerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The port where a fluid result leaves. A single gas next to a solid product belongs to the anode, because the solid one forms at the cathode. */
    public static Port portOf(MachineRecipe recipe, int fluidIndex) {
        return fluidIndex > 0 || recipe.fluidResults().size() == 1 && !recipe.results().isEmpty() ? Port.ANODE : Port.CATHODE;
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.ELECTROLYSIS;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of(inputTank(CAPACITY), outputTank(CAPACITY), outputTank(CAPACITY));
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(1, 0, 2);
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        if (side == null) {
            return tanks;
        }
        Direction front = getBlockState().getValue(ElectrolyzerBlock.HORIZONTAL_FACING);
        return side == Port.CATHODE.side(front) ? cathode : side == Port.ANODE.side(front) ? anode : input;
    }

    @Override
    @Nullable
    protected MachineTank outputTankFor(int index, FluidAmount result, boolean mustFit) {
        MachineRecipe recipe = currentRecipe();
        return super.outputTankFor(recipe == null ? index : portOf(recipe, index).ordinal(), result, mustFit);
    }

    @Override
    protected void serverTick() {
        super.serverTick();
        afterglow = running ? AFTERGLOW : Math.max(0, afterglow - 1);
        BlockState state = getBlockState();
        if (state.getValue(ElectrolyzerBlock.LIT) != afterglow > 0) {
            level.setBlock(worldPosition, state.setValue(ElectrolyzerBlock.LIT, afterglow > 0), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        for (int i = 0; i < levels.length; i++) {
            levels[i].chase(tanks.get(i).fill(), 0.2, LerpedFloat.Chaser.EXP);
            levels[i].tickChaser();
        }
        activity.chase(running ? 1 : 0, 0.08, LerpedFloat.Chaser.EXP);
        activity.tickChaser();
        previousBubbles = bubbles;
        bubbles += activity.getValue() * (0.6f + Mth.abs(getSpeed()) / 128f);
        if (running) {
            ChemistryEffects.electrolyzer(this);
        }
    }

    /** Smooth fill of a tank from 0 to 1. */
    public float shownLevel(int tank, float partialTicks) {
        return levels[tank].getValue(partialTicks);
    }

    /** Fades between 0 for a cold cell and 1 for a working one. */
    public float activity(float partialTicks) {
        return activity.getValue(partialTicks);
    }

    /** Clock of the bubbles in ticks, it runs faster with more speed. */
    public float bubbleTime(float partialTicks) {
        return Mth.lerp(partialTicks, previousBubbles, bubbles);
    }

    /** Fluid that forms at an electrode, empty if there is none. */
    public Fluid product(Port port) {
        Fluid product = products[port.ordinal()];
        return product == Fluids.EMPTY ? tanks.get(port.ordinal() + 1).fluid() : product;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        MachineRecipe recipe = clientPacket ? currentRecipe() : null;
        if (recipe != null) {
            for (int i = 0; i < recipe.fluidResults().size(); i++) {
                tag.putString(portOf(recipe, i).name(), BuiltInRegistries.FLUID.getKey(recipe.fluidResults().get(i).fluid()).toString());
            }
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (clientPacket) {
            for (Port port : Port.values()) {
                ResourceLocation id = ResourceLocation.tryParse(tag.getString(port.name()));
                products[port.ordinal()] = id == null || !tag.contains(port.name()) ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(id);
            }
        }
    }

    @Override
    protected void addStatus(List<Component> tooltip) {
        addPort(tooltip, Port.CATHODE, "cathode", ChatFormatting.BLUE);
        addPort(tooltip, Port.ANODE, "anode", ChatFormatting.RED);
        super.addStatus(tooltip);
    }

    private void addPort(List<Component> tooltip, Port port, String key, ChatFormatting color) {
        Fluid product = product(port);
        if (product != Fluids.EMPTY) {
            GoggleText.line(tooltip, key, color, Services.FLUIDS.name(product).copy().withStyle(ChatFormatting.GRAY));
        }
    }
}
