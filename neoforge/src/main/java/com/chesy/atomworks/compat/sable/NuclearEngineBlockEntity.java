package com.chesy.atomworks.compat.sable;

import com.chesy.atomworks.content.nuclear.FissionCoreBlockEntity;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Blows hydrogen through a hot fission core. It needs no oxygen and very little hydrogen, and it cools the core. */
public class NuclearEngineBlockEntity extends EngineBlockEntity {
    static final float THRUST = 6000;
    private static final float FLOW = 10;
    private static final float START = 400;
    private static final float BEST = 1000;
    private static final float COOLING = 0.6f;

    private final MachineTank hydrogen = new MachineTank(8000, true, false, this::contentsChanged)
        .filter(fluid -> fluid == ModFluids.get("hydrogen") || fluid == ModFluids.get("liquid_hydrogen"));
    private final List<MachineTank> tanks = List.of(hydrogen);
    private float rest;

    public NuclearEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Nullable
    private FissionCoreBlockEntity core() {
        return level != null && level.getBlockEntity(worldPosition.relative(nozzle().getOpposite())) instanceof FissionCoreBlockEntity core ? core : null;
    }

    private static float power(float temperature) {
        return Mth.clamp((temperature - START) / (BEST - START), 0, 1);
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
        FissionCoreBlockEntity core = core();
        if (core == null || hydrogen.isEmpty() || power(core.temperature()) <= 0) {
            return 0;
        }
        float given = Math.min(wanted, power(core.temperature()));
        rest = RocketEngineBlockEntity.use(hydrogen, rest + given * FLOW / (hydrogen.fluid() == ModFluids.get("hydrogen") ? 1 : 4));
        core.cool(given * COOLING);
        return given;
    }

    @Nullable
    @Override
    protected String problem() {
        FissionCoreBlockEntity core = core();
        return core == null ? "engine_no_core" : power(core.temperature()) <= 0 ? "engine_cold_core" : hydrogen.isEmpty() ? "engine_no_hydrogen" : null;
    }
}
