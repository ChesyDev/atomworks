package com.chesy.atomworks.compat.sable;

import com.chesy.atomworks.compat.Ships;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.List;

/** Burns or heats what is in its tanks while it has a redstone signal and pushes the ship it stands on. */
public abstract class EngineBlockEntity extends SmartBlockEntity implements MachineStorage, BlockEntitySubLevelActor, IHaveGoggleInformation {
    private static final ResourceLocation PROPULSION = ResourceLocation.fromNamespaceAndPath("sable", "propulsion");
    private static final int SYNC = 10;
    private static final double FLAME = 3.5;

    private int signal;
    private float throttle;
    private float smooth;
    private float previousSmooth;
    private float sent = -1;
    private boolean changed;

    protected EngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    protected final void contentsChanged() {
        changed = true;
        if (level != null && !level.isClientSide) {
            setChanged();
        }
    }

    protected abstract List<MachineTank> tanks();

    /** Force at full power. */
    protected abstract float maxThrust();

    /** Uses fuel for one tick and returns how much of the wanted power it really gave, from 0 to 1. */
    protected abstract float burn(float wanted);

    /** What keeps the engine from running, a lang key. */
    @Nullable
    protected abstract String problem();

    final Direction nozzle() {
        return getBlockState().getValue(EngineBlock.FACING);
    }

    @Override
    public void initialize() {
        super.initialize();
        updateSignal();
    }

    void updateSignal() {
        if (level != null && !level.isClientSide) {
            signal = level.getBestNeighborSignal(worldPosition);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            previousSmooth = smooth;
            smooth += Mth.clamp(throttle - smooth, -0.12f, 0.12f);
            EngineEffects.tick(this);
            return;
        }
        float wanted = Mth.clamp(signal / 15f, throttle - 0.1f, throttle + 0.05f);
        throttle = wanted <= 0 ? 0 : burn(wanted);
        boolean lit = throttle > 0.02f;
        if (getBlockState().getValue(EngineBlock.LIT) != lit) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(EngineBlock.LIT, lit));
        }
        if (level.getGameTime() % SYNC == 0) {
            if (lit) {
                scorch((ServerLevel) level);
            }
            if (changed || Math.abs(throttle - sent) > 0.01f) {
                changed = false;
                sent = throttle;
                sendData();
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
    }

    /** Nobody should stand behind a running engine. */
    private void scorch(ServerLevel server) {
        Vec3 out = Vec3.atLowerCornerOf(nozzle().getNormal());
        Vec3 from = Vec3.atCenterOf(worldPosition).add(out.scale(0.5));
        AABB flame = Ships.instance.toWorld(server, new AABB(from, from.add(out.scale(FLAME * throttle))).inflate(0.4));
        for (LivingEntity entity : server.getEntitiesOfClass(LivingEntity.class, flame)) {
            if (entity.hurt(server.damageSources().inFire(), 4)) {
                entity.igniteForSeconds(4);
            }
        }
    }

    @Override
    public void sable$physicsTick(ServerSubLevel subLevel, RigidBodyHandle handle, double timeStep) {
        if (throttle <= 0) {
            return;
        }
        Direction push = nozzle().getOpposite();
        double impulse = thrust() * timeStep;
        subLevel.getOrCreateQueuedForceGroup(ForceGroups.REGISTRY.get(PROPULSION)).applyAndRecordPointForce(
            new Vector3d(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5),
            new Vector3d(push.getStepX() * impulse, push.getStepY() * impulse, push.getStepZ() * impulse));
    }

    public float thrust() {
        return throttle * maxThrust();
    }

    public float throttle() {
        return throttle;
    }

    /** Length of the flame on the client. */
    float flame(float partialTicks) {
        return Mth.lerp(partialTicks, previousSmooth, smooth);
    }

    /** Fill of the emptiest tank. */
    float reserve() {
        return (float) tanks().stream().mapToDouble(MachineTank::fill).min().orElse(0);
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return side == nozzle() ? List.of() : tanks();
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).inflate(FLAME);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        for (int i = 0; i < tanks().size(); i++) {
            tag.put("Tank" + i, tanks().get(i).save());
        }
        tag.putInt("Signal", signal);
        tag.putFloat("Throttle", throttle);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        for (int i = 0; i < tanks().size(); i++) {
            tanks().get(i).load(tag.getCompound("Tank" + i));
        }
        signal = tag.getInt("Signal");
        throttle = tag.getFloat("Throttle");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        GoggleText.line(tooltip, "engine_thrust", ChatFormatting.GRAY, Component.literal(String.format("%,d", Math.round(thrust()))).withStyle(ChatFormatting.AQUA),
            Component.literal(String.format("%,d", Math.round(maxThrust()))).withStyle(ChatFormatting.DARK_AQUA));
        String problem = signal == 0 ? "engine_no_signal" : problem();
        if (problem != null) {
            GoggleText.line(tooltip, problem, ChatFormatting.GOLD);
        }
        for (MachineTank tank : tanks()) {
            if (!tank.isEmpty()) {
                GoggleText.tank(tooltip, tank);
            }
        }
        return true;
    }
}
