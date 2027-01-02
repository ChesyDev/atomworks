package com.chesy.atomworks.compat.sable;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** Burns gas with oxygen. Liquid hydrogen and liquid oxygen hold four times as much in the same tank. */
public class RocketEngineBlockEntity extends EngineBlockEntity {
    static final float THRUST = 4000;
    /** Gas used per tick at full power, the same amount from both tanks. */
    private static final float FLOW = 20;
    private static final int CAPACITY = 8000;
    private static final Map<String, Float> FUELS = Map.of("hydrogen", 1f, "methane", 1.3f, "natural_gas", 1.2f, "liquid_hydrogen", 4f);
    private static final Map<String, Float> OXIDIZERS = Map.of("oxygen", 1f, "liquid_oxygen", 4f);

    private final MachineTank fuel = new MachineTank(CAPACITY, true, false, this::contentsChanged).filter(fluid -> value(FUELS, fluid) > 0);
    private final MachineTank oxygen = new MachineTank(CAPACITY, true, false, this::contentsChanged).filter(fluid -> value(OXIDIZERS, fluid) > 0);
    private final List<MachineTank> tanks = List.of(fuel, oxygen);
    private float fuelRest;
    private float oxygenRest;

    public RocketEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private static float value(Map<String, Float> values, Fluid fluid) {
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        return definition == null ? 0 : values.getOrDefault(definition.id(), 0f);
    }

    @Override
    protected List<MachineTank> tanks() {
        return tanks;
    }

    @Override
    protected float maxThrust() {
        return THRUST;
    }

    @Override
    protected float burn(float wanted) {
        if (fuel.isEmpty() || oxygen.isEmpty()) {
            return 0;
        }
        fuelRest = use(fuel, fuelRest + wanted * FLOW / value(FUELS, fuel.fluid()));
        oxygenRest = use(oxygen, oxygenRest + wanted * FLOW / value(OXIDIZERS, oxygen.fluid()));
        return wanted;
    }

    /** Takes whole mB and returns the part that is left for the next tick. */
    static float use(MachineTank tank, float amount) {
        tank.remove((int) amount, false);
        return amount - (int) amount;
    }

    @Nullable
    @Override
    protected String problem() {
        return fuel.isEmpty() ? "engine_no_fuel" : oxygen.isEmpty() ? "engine_no_oxygen" : null;
    }
}
