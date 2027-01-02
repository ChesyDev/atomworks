package com.chesy.atomworks.content.power;

import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** A fan blows air through the spray and turns used steam into water again. */
public class CoolingTowerBlockEntity extends MachineBlockEntity {
    private static final int CAPACITY = 8000;

    private float angle;
    private float previousAngle;

    public CoolingTowerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.CONDENSING;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of(inputTank(CAPACITY), outputTank(CAPACITY));
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(0, 0, 0);
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        previousAngle = angle;
        angle += Mth.clamp(getSpeed() * 0.15f, -34, 34);
        if (Math.abs(angle) > 360) {
            float turn = Math.copySign(360, angle);
            angle -= turn;
            previousAngle -= turn;
        }
        PowerEffects.tick(this);
    }

    public float fanAngle(float partialTicks) {
        return Mth.lerp(partialTicks, previousAngle, angle);
    }
}
