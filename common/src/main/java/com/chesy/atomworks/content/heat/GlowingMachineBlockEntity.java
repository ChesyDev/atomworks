package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Switches the block light on the server and follows the heat on the client, so the glow fades in and out. */
abstract class GlowingMachineBlockEntity extends MachineBlockEntity {
    private static final int AFTERGLOW = 30;

    private final float heating;
    private final float cooling;
    private int glow;
    private float heat;
    private float previousHeat;

    /** Heating and cooling are the change per tick. */
    protected GlowingMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, float heating, float cooling) {
        super(type, pos, state);
        this.heating = heating;
        this.cooling = cooling;
    }

    @Override
    protected void serverTick() {
        super.serverTick();
        glow = running ? AFTERGLOW : Math.max(0, glow - 1);
        GlowingMachineBlock.light(level, worldPosition, getBlockState(), glow > 0);
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        previousHeat = heat;
        heat = running ? Math.min(1, heat + heating) : Math.max(0, heat - cooling);
    }

    /** Zero when cold, one at full heat. Client side only. */
    public float heat(float partialTicks) {
        return Mth.lerp(partialTicks, previousHeat, heat);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, 1, 0);
    }
}
