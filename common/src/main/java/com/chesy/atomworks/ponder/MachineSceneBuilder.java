package com.chesy.atomworks.ponder;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.content.equipment.GasParticleOptions;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.InputElementBuilder;
import net.createmod.ponder.api.element.TextElementBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.instruction.TickingInstruction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Create's scene builder plus shortcuts for our machines. Fluid amounts are in mB on both loaders. */
public class MachineSceneBuilder extends CreateSceneBuilder {
    private final SceneBuildingUtil util;
    private final Map<BlockPos, Float> speeds = new HashMap<>();

    public MachineSceneBuilder(SceneBuilder scene, SceneBuildingUtil util) {
        super(scene);
        this.util = util;
    }

    public static Fluid fluid(String id) {
        return BuiltInRegistries.FLUID.get(id.contains(":") ? ResourceLocation.parse(id) : Constants.id(id));
    }

    public void plate(int size) {
        configureBasePlate(0, 0, size);
        showBasePlate();
        idle(10);
    }

    public TextElementBuilder note(int duration, Vec3 at) {
        return overlay().showText(duration).pointAt(at).placeNearTarget();
    }

    /** A note that is also a key frame. */
    public TextElementBuilder step(int duration, Vec3 at) {
        return note(duration, at).attachKeyFrame();
    }

    public InputElementBuilder hand(int duration, Vec3 at, Pointing pointing, ItemStack stack) {
        return overlay().showControls(at, pointing, duration).rightClick().withItem(stack);
    }

    public void box(PonderPalette color, Object slot, AABB box, int duration) {
        overlay().chaseBoundingBoxOutline(color, slot, box, duration);
    }

    /** Stops the shafts of the selection. The speeds of the structure come back with {@link #spin}. */
    public void halt(Selection selection) {
        kinetics(selection, entity -> {
            speeds.put(entity.getBlockPos(), entity.getTheoreticalSpeed());
            entity.setSpeed(0);
        });
    }

    public void spin(Selection selection) {
        kinetics(selection, entity -> entity.setSpeed(speeds.getOrDefault(entity.getBlockPos(), entity.getTheoreticalSpeed())));
    }

    private void kinetics(Selection selection, Consumer<KineticBlockEntity> change) {
        addInstruction(scene -> selection.forEach(pos -> {
            if (scene.getWorld().getBlockEntity(pos) instanceof KineticBlockEntity entity) {
                change.accept(entity);
            }
        }));
    }

    /** Starts the flow in the pipes of a pump that already turns. */
    public void openPump(BlockPos pos) {
        world().modifyBlockEntity(pos, PumpBlockEntity.class, PumpBlockEntity::updatePressureChange);
    }

    public void closePump(BlockPos pos) {
        world().modifyBlockEntity(pos, PumpBlockEntity.class, pump -> {
            pump.setSpeed(0);
            pump.updatePressureChange();
        });
    }

    /** Edits the data that the server would send to clients. */
    public void sync(BlockPos pos, Consumer<CompoundTag> change) {
        world().modifyBlockEntity(pos, SmartBlockEntity.class, entity -> sync(entity, change));
    }

    private static void sync(SmartBlockEntity entity, Consumer<CompoundTag> change) {
        HolderLookup.Provider registries = entity.getLevel().registryAccess();
        CompoundTag tag = entity.writeClient(new CompoundTag(), registries);
        change.accept(tag);
        entity.readClient(tag, registries);
    }

    public void run(BlockPos pos, int duration) {
        sync(pos, tag -> run(tag, duration, 0));
    }

    private static void run(CompoundTag tag, int duration, float progress) {
        tag.putBoolean("Running", true);
        tag.putInt("Duration", duration);
        tag.putFloat("Progress", progress);
    }

    public void stop(BlockPos pos) {
        sync(pos, tag -> tag.putBoolean("Running", false));
    }

    /** Content of one of the tanks of a machine. */
    public void tank(BlockPos pos, int tank, String fluid, int amount) {
        machine(pos, machine -> machine.tanks().get(tank).set(fluid(fluid), amount));
    }

    public void slot(BlockPos pos, int slot, ItemStack stack) {
        machine(pos, machine -> machine.inventory().setItem(slot, stack.copy()));
    }

    private void machine(BlockPos pos, Consumer<MachineBlockEntity> change) {
        world().modifyBlockEntity(pos, MachineBlockEntity.class, change);
    }

    /** Content of a fluid tank of Create, the level moves there smoothly. */
    public void fill(BlockPos pos, String fluid, int amount) {
        world().modifyBlockEntity(pos, FluidTankBlockEntity.class, tank -> sync(tank, tag -> {
            CompoundTag stack = new CompoundTag();
            stack.putString("id", BuiltInRegistries.FLUID.getKey(fluid(fluid)).toString());
            stack.putInt("amount", amount);
            CompoundTag content = new CompoundTag();
            if (amount > 0) {
                content.put("Fluid", stack);
            }
            tag.put("TankContent", content);
        }));
    }

    /** Runs the machine for some time next to the following instructions. The flows change its tanks while it works. */
    public void work(BlockPos pos, int ticks, int duration, Flow... flows) {
        addInstruction(new Work(pos, ticks, duration, List.of(flows)));
    }

    /** Fluid that a working machine makes, or uses when the amount is negative. The amount is for 20 ticks. */
    public record Flow(int tank, String fluid, int amount) {
    }

    private static class Work extends TickingInstruction {
        private final BlockPos pos;
        private final int duration;
        private final List<Flow> flows;

        Work(BlockPos pos, int ticks, int duration, List<Flow> flows) {
            super(false, ticks);
            this.pos = pos;
            this.duration = duration;
            this.flows = flows;
        }

        @Override
        public void tick(PonderScene scene) {
            super.tick(scene);
            if (!(scene.getWorld().getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
                return;
            }
            int elapsed = totalTicks - remainingTicks;
            if (remainingTicks == 0) {
                sync(machine, tag -> tag.putBoolean("Running", false));
            } else if (elapsed == 1 || machine.progressFraction(0) >= 1) {
                sync(machine, tag -> run(tag, duration, 0));
            }
            for (Flow flow : flows) {
                int step = flow.amount * elapsed / 20 - flow.amount * (elapsed - 1) / 20;
                MachineTank tank = machine.tanks().get(flow.tank);
                if (step > 0) {
                    tank.add(fluid(flow.fluid), step, false);
                } else {
                    tank.remove(-step, false);
                }
            }
        }
    }

    /** Soft clouds of a gas. */
    public void cloud(Vec3 at, String gas, Vec3 motion, float perTick, int ticks) {
        effects().emitParticles(at, (level, x, y, z) -> level.addParticle(GasParticleOptions.of(fluid(gas)), x, y, z, motion.x, motion.y, motion.z), perTick, ticks);
    }

    public Vec3 surface(BlockPos pos, net.minecraft.core.Direction face) {
        return util.vector().blockSurface(pos, face);
    }
}
