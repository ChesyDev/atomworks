package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.content.equipment.GasParticleOptions;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Boiler of the column. Output n of a recipe rises into tray n counted from the bottom, solid leftovers stay here. */
public class DistillationBaseBlockEntity extends MachineBlockEntity {
    private static final int CAPACITY = 4000;
    private static final int CHECK_INTERVAL = 10;
    private static final GasParticleOptions VAPOR = new GasParticleOptions(0xF1F6F8, 0.7f, 0.002f);

    private int litTrays;
    private int height;
    private float spin;
    private float angle;
    private float previousAngle;

    public DistillationBaseBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.DISTILLATION;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of(inputTank(CAPACITY));
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(0, 0, 1);
    }

    @Nullable
    private DistillationTrayBlockEntity tray(int index) {
        return level != null && index < DistillationTrayBlock.MAX_TRAYS && level.getBlockEntity(worldPosition.above(index + 1)) instanceof DistillationTrayBlockEntity tray ? tray : null;
    }

    /** Trays above the base up to the first gap. */
    public int trays() {
        int count = 0;
        while (tray(count) != null) {
            count++;
        }
        return count;
    }

    /** A missing tray counts as no room, so the base waits until the column is tall enough. */
    @Override
    @Nullable
    protected MachineTank outputTankFor(int index, FluidAmount result, boolean mustFit) {
        DistillationTrayBlockEntity tray = tray(index);
        if (tray == null) {
            return null;
        }
        MachineTank tank = tray.tank();
        return !mustFit || tank.add(result.fluid(), result.amount(), true) == result.amount() ? tank : null;
    }

    public HeatLevel heat() {
        return heatBelow();
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        previousAngle = angle;
        spin = Mth.lerp(0.12f, spin, getSpeed() * 0.3f);
        angle += spin;
        if (Math.abs(angle) > 3600) {
            float turns = Math.round(angle / 360) * 360f;
            angle -= turns;
            previousAngle -= turns;
        }
        if (Math.floorMod(level.getGameTime() + worldPosition.asLong(), CHECK_INTERVAL) == 0) {
            MachineRecipe recipe = running ? Hints.recipeFor(level, recipeType(), tanks.get(0).fluid()) : null;
            litTrays = recipe == null ? 0 : recipe.fluidResults().size();
            height = trays();
        }
        if (running) {
            boil(level.random);
        }
    }

    /** Vapor from the cap of the top tray and quiet bubbling in the boiler. */
    private void boil(RandomSource random) {
        if (height > 0 && random.nextInt(5) == 0) {
            level.addParticle(VAPOR, worldPosition.getX() + 0.5 + random.triangle(0, 0.05), worldPosition.getY() + height + 1.02, worldPosition.getZ() + 0.5 + random.triangle(0, 0.05),
                random.triangle(0, 0.01), 0.05, random.triangle(0, 0.01));
        }
        if (random.nextInt(24) == 0) {
            level.playLocalSound(worldPosition, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.25f, 0.6f + random.nextFloat() * 0.4f, false);
        }
    }

    /** Turn of the pump wheel in degrees. */
    public float pumpAngle(float partialTicks) {
        return Mth.lerp(partialTicks, previousAngle, angle);
    }

    /** Number of trays that get product right now, only known on the client. */
    public int litTrays() {
        return litTrays;
    }

    @Override
    protected void addStatus(List<Component> tooltip) {
        super.addStatus(tooltip);
        int trays = trays();
        GoggleText.line(tooltip, "column_trays", ChatFormatting.GRAY, Component.literal(String.valueOf(trays)).withStyle(ChatFormatting.AQUA));
        MachineRecipe recipe = Hints.recipeFor(level, recipeType(), tanks.get(0).fluid());
        if (recipe == null) {
            return;
        }
        List<FluidAmount> results = recipe.fluidResults();
        if (results.size() > trays) {
            GoggleText.line(tooltip, "column_missing", ChatFormatting.RED, results.size() - trays);
        }
        for (int i = 0; i < Math.min(trays, results.size()); i++) {
            if (outputTankFor(i, results.get(i), true) == null) {
                GoggleText.line(tooltip, "column_blocked", ChatFormatting.GOLD, i + 1);
            }
        }
        Hints.speed(tooltip, recipe, getSpeed());
        Hints.heat(tooltip, recipe, heatBelow());
    }
}
