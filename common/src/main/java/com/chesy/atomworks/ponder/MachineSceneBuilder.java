package com.chesy.atomworks.ponder;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.content.equipment.CanisterItem;
import com.chesy.atomworks.content.equipment.GasParticleOptions;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.registry.ModComponents;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.gauge.GaugeBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.InputElementBuilder;
import net.createmod.ponder.api.element.TextElementBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.instruction.TickingInstruction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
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
        return BuiltInRegistries.FLUID.get(location(id));
    }

    public static ItemStack item(String id) {
        return item(id, 1);
    }

    public static ItemStack item(String id, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(location(id)), count);
    }

    public static ItemStack canister(String fluid) {
        ItemStack stack = item("canister");
        ModComponents.setFluid(stack, new FluidAmount(fluid(fluid), CanisterItem.CAPACITY));
        return stack;
    }

    private static ResourceLocation location(String id) {
        return id.contains(":") ? ResourceLocation.parse(id) : Constants.id(id);
    }

    /** All our structures have one free row around the plate. */
    public void plate(int size) {
        configureBasePlate(1, 1, size);
        showBasePlate();
        idle(10);
    }

    public void show(Selection selection, Direction movement, int wait) {
        world().showSection(selection, movement);
        idle(wait);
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

    public Vec3 surface(BlockPos pos, Direction face) {
        return util.vector().blockSurface(pos, face);
    }

    /** Frame around one side of a block. */
    public void side(PonderPalette color, BlockPos pos, Direction face, int duration) {
        Vec3 step = Vec3.atLowerCornerOf(face.getNormal());
        Vec3 flat = new Vec3(1 - Math.abs(step.x), 1 - Math.abs(step.y), 1 - Math.abs(step.z)).scale(0.44).add(0.02, 0.02, 0.02);
        Vec3 center = Vec3.atCenterOf(pos).add(step.scale(0.51));
        AABB start = new AABB(center, center);
        Object slot = new Object();
        overlay().chaseBoundingBoxOutline(color, slot, start, 1);
        overlay().chaseBoundingBoxOutline(color, slot, start.inflate(flat.x, flat.y, flat.z), duration);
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

    /** Moves the needles of speedometers and stressometers, 0 to 1. */
    public void gauges(Selection selection, float value) {
        world().modifyBlockEntityNBT(selection, GaugeBlockEntity.class, tag -> tag.putFloat("Value", value));
    }

    /** Runs without an end, for generators. */
    public void run(BlockPos pos, int duration) {
        sync(pos, tag -> {
            tag.putBoolean("Running", true);
            tag.putInt("Duration", duration);
            tag.putFloat("Progress", 0);
        });
    }

    public void stop(BlockPos pos) {
        sync(pos, tag -> tag.putBoolean("Running", false));
    }

    /** Starts the flow in the pipes of a pump that already turns. */
    public void openPump(BlockPos pos) {
        world().modifyBlockEntity(pos, PumpBlockEntity.class, PumpBlockEntity::updatePressureChange);
    }

    /** Edits the data that the server would send to clients. */
    public void sync(BlockPos pos, Consumer<CompoundTag> change) {
        update(pos, (entity, tag) -> change.accept(tag));
    }

    public void update(BlockPos pos, BiConsumer<SmartBlockEntity, CompoundTag> change) {
        world().modifyBlockEntity(pos, SmartBlockEntity.class, entity -> sync(entity, tag -> change.accept(entity, tag)));
    }

    private static void sync(SmartBlockEntity entity, Consumer<CompoundTag> change) {
        HolderLookup.Provider registries = entity.getLevel().registryAccess();
        CompoundTag tag = entity.writeClient(new CompoundTag(), registries);
        change.accept(tag);
        entity.readClient(tag, registries);
    }

    /** Content of one of the tanks of a machine. */
    public void tank(BlockPos pos, int tank, String fluid, int amount) {
        storage(pos, storage -> storage.getTanks(null).get(tank).set(fluid(fluid), amount));
    }

    public void slot(BlockPos pos, int slot, ItemStack stack) {
        storage(pos, storage -> storage.getItems(null).setItem(slot, stack.copy()));
    }

    private void storage(BlockPos pos, Consumer<MachineStorage> change) {
        world().modifyBlockEntity(pos, SmartBlockEntity.class, entity -> {
            if (entity instanceof MachineStorage storage) {
                change.accept(storage);
            }
        });
    }

    /** Drops an item from above into a machine that is open at the top. */
    public void drop(BlockPos pos, Vec3 opening, int slot, ItemStack stack) {
        ElementLink<EntityElement> entity = world().createItemEntity(opening.add(0, 1.5, 0), new Vec3(0, 0.1, 0), stack);
        idle(14);
        world().modifyEntity(entity, Entity::discard);
        slot(pos, slot, stack);
    }

    /** Changes synced data a bit every tick, the value goes from 0 to 1. */
    public void ramp(BlockPos pos, int ticks, BiConsumer<CompoundTag, Float> change) {
        addInstruction(new TickingInstruction(false, ticks) {
            @Override
            public void tick(PonderScene scene) {
                super.tick(scene);
                if (scene.getWorld().getBlockEntity(pos) instanceof SmartBlockEntity entity) {
                    sync(entity, tag -> change.accept(tag, 1 - remainingTicks / (float) totalTicks));
                }
            }
        });
    }

    /** Content of a fluid tank of Create, the level moves there smoothly. */
    public void fill(BlockPos pos, String fluid, int amount) {
        world().modifyBlockEntity(pos, FluidTankBlockEntity.class, tank -> sync(tank, tag -> {
            CompoundTag stack = new CompoundTag();
            stack.putString("id", location(fluid).toString());
            stack.putInt("amount", amount);
            CompoundTag content = new CompoundTag();
            if (amount > 0) {
                content.put("Fluid", stack);
            }
            tag.put("TankContent", content);
        }));
    }

    /** Soft clouds of a gas. */
    public void cloud(Vec3 at, String gas, Vec3 motion, float perTick, int ticks) {
        effects().emitParticles(at, (level, x, y, z) -> level.addParticle(GasParticleOptions.of(fluid(gas)), x, y, z, motion.x, motion.y, motion.z), perTick, ticks);
    }

    /** Lets a machine run for some time next to the following instructions. */
    public Work work(BlockPos pos, int ticks) {
        Work work = new Work(pos, ticks);
        addInstruction(work);
        return work;
    }

    public static class Work extends TickingInstruction {
        private record Flow(int tank, String fluid, int amount) {
        }

        private final BlockPos pos;
        private final List<Flow> flows = new ArrayList<>();
        private final Map<String, String> tags = new HashMap<>();
        private int duration = 100;
        private float from;

        private Work(BlockPos pos, int ticks) {
            super(false, ticks);
            this.pos = pos;
        }

        /** Length of one recipe at 64 RPM. */
        public Work recipe(int duration) {
            this.duration = duration;
            return this;
        }

        /** Progress at the start, from 0 to 1. */
        public Work from(float progress) {
            from = progress;
            return this;
        }

        /** Extra data that the client of this machine wants to know. */
        public Work tag(String key, String value) {
            tags.put(key, value);
            return this;
        }

        /** Fluid that appears in a tank every second. */
        public Work makes(int tank, String fluid, int amount) {
            flows.add(new Flow(tank, fluid, amount));
            return this;
        }

        public Work uses(int tank, int amount) {
            return makes(tank, "", -amount);
        }

        @Override
        public void tick(PonderScene scene) {
            super.tick(scene);
            if (!(scene.getWorld().getBlockEntity(pos) instanceof SmartBlockEntity entity)) {
                return;
            }
            int elapsed = totalTicks - remainingTicks;
            if (remainingTicks == 0) {
                sync(entity, tag -> tag.putBoolean("Running", false));
            } else if (elapsed == 1 || entity instanceof MachineBlockEntity machine && machine.progressFraction(0) >= 1) {
                sync(entity, tag -> start(tag, elapsed == 1 ? from * duration : 0));
            }
            if (entity instanceof MachineStorage storage) {
                flows.forEach(flow -> move(storage.getTanks(null).get(flow.tank), flow, elapsed));
            }
        }

        private void start(CompoundTag tag, float progress) {
            tag.putBoolean("Running", true);
            tag.putInt("Duration", duration);
            tag.putFloat("Progress", progress);
            tags.forEach(tag::putString);
        }

        private static void move(MachineTank tank, Flow flow, int elapsed) {
            int step = flow.amount * elapsed / 20 - flow.amount * (elapsed - 1) / 20;
            if (step > 0) {
                tank.add(fluid(flow.fluid), step, false);
            } else {
                tank.remove(-step, false);
            }
        }
    }
}
