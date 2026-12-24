package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class CentrifugeBlockEntity extends MachineBlockEntity {
    private float spin;
    private float previousAngle;
    private float angle;

    public CentrifugeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.CENTRIFUGING;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of(inputTank(4000), outputTank(4000), outputTank(4000));
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(1, 0, 6);
    }

    /** The rotor needs a moment to spin up and down. */
    @Override
    protected void clientTick() {
        super.clientTick();
        previousAngle = angle;
        spin = Mth.lerp(0.08f, spin, getSpeed() == 0 ? 0 : running ? 48 : 12);
        angle += spin;
        if (angle > 360) {
            angle -= 360;
            previousAngle -= 360;
        }
        if (running) {
            ChemistryEffects.centrifuge(this);
        }
    }

    public float rotorAngle(float partialTicks) {
        return Mth.lerp(partialTicks, previousAngle, angle);
    }
}
