package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.content.equipment.FluidRelease;
import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.mixin.nuclear.ChunkMapAccessor;
import com.chesy.atomworks.platform.Services;
import com.simibubi.create.content.fluids.tank.CreativeFluidTankBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Lets things decay in players, containers and tanks. Every chunk gets its turn once in ten seconds. */
final class DecayTicker {
    static final int INTERVAL = 200;
    private static final int MAX_PUFF = 250;

    private record ContainerSlots(Container container) implements Decay.Slots {
        @Override
        public int size() {
            return container.getContainerSize();
        }

        @Override
        public ItemStack get(int slot) {
            return container.getItem(slot);
        }

        @Override
        public void set(int slot, ItemStack stack) {
            container.setItem(slot, stack);
        }

        @Override
        public boolean accepts(int slot, ItemStack stack) {
            return container.canPlaceItem(slot, stack);
        }
    }

    private record VaultSlots(ItemVaultBlockEntity vault, List<ItemStack> items) implements Decay.Slots {
        @Override
        public int size() {
            return items.size();
        }

        @Override
        public ItemStack get(int slot) {
            return items.get(slot);
        }

        @Override
        public void set(int slot, ItemStack stack) {
            items.set(slot, stack);
            vault.getInventoryOfBlock().setStackInSlot(slot, stack);
        }
    }

    /** The bag and the off hand, worn armour is left out. */
    private record PlayerSlots(Inventory inventory) implements Decay.Slots {
        @Override
        public int size() {
            return inventory.items.size() + 1;
        }

        private int index(int slot) {
            return slot < inventory.items.size() ? slot : Inventory.SLOT_OFFHAND;
        }

        @Override
        public ItemStack get(int slot) {
            return inventory.getItem(index(slot));
        }

        @Override
        public void set(int slot, ItemStack stack) {
            inventory.setItem(index(slot), stack);
        }

        @Override
        public boolean accepts(int slot, ItemStack stack) {
            return slot < inventory.items.size();
        }
    }

    private DecayTicker() {
    }

    static void init() {
        CommonEvents.SERVER_TICK.add(DecayTicker::tick);
        CommonEvents.PLAYER_TICK.add(player -> {
            if (Decay.enabled() && !player.isCreative() && !player.isSpectator() && (player.tickCount + player.getId()) % INTERVAL == 0) {
                player(player, INTERVAL);
            }
        });
        CommonEvents.PLAYER_JOIN.add(player -> Services.NETWORK.sendToPlayer(player, new DecayPayload(Decay.enabled())));
    }

    private static void tick(MinecraftServer server) {
        if (!Decay.enabled() && !BoilOff.enabled()) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            for (BlockEntity entity : storages(level, server.getTickCount() % INTERVAL)) {
                storage(level, entity, INTERVAL);
            }
        }
    }

    /** Storage blocks of the loaded chunks that have their turn. */
    static List<BlockEntity> storages(ServerLevel level, int turn) {
        List<BlockEntity> found = new ArrayList<>();
        for (ChunkHolder holder : ((ChunkMapAccessor) level.getChunkSource().chunkMap).atomworks$getChunks()) {
            if (Math.floorMod(holder.getPos().x * 31 + holder.getPos().z * 17, INTERVAL) != turn) {
                continue;
            }
            LevelChunk chunk = holder.getTickingChunk();
            if (chunk != null) {
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof Container || entity instanceof ItemVaultBlockEntity || entity instanceof FluidTankBlockEntity) {
                        found.add(entity);
                    }
                }
            }
        }
        return found;
    }

    static void player(ServerPlayer player, double ticks) {
        if (Decay.decay(new PlayerSlots(player.getInventory()), ticks, player.getRandom())) {
            player.getInventory().setChanged();
        }
    }

    static void storage(ServerLevel level, BlockEntity entity, double ticks) {
        if (entity instanceof FluidTankBlockEntity tank) {
            if (tank.isController() && !(tank instanceof CreativeFluidTankBlockEntity)) {
                tank(level, tank, ticks);
            }
            return;
        }
        Decay.Slots slots = Decay.enabled() ? slots(entity) : null;
        if (slots != null && Decay.decay(slots, ticks, level.random)) {
            entity.setChanged();
        }
    }

    private static Decay.Slots slots(BlockEntity entity) {
        if (entity.isRemoved() || RadiationSources.isUnopened(entity)) {
            return null;
        }
        return entity instanceof Container container ? new ContainerSlots(container)
            : entity instanceof ItemVaultBlockEntity vault ? new VaultSlots(vault, Services.STORAGE.vaultItems(vault)) : null;
    }

    /** A tank can not hold two gases, so the product goes into a tank or chest that touches it. Without one it escapes. */
    private static void tank(ServerLevel level, FluidTankBlockEntity tank, double ticks) {
        FluidAmount contents = Services.STORAGE.tankContents(level, tank.getBlockPos());
        if (BoilOff.enabled() && !contents.isEmpty() && BoilOff.minutes(contents.fluid()) > 0) {
            boil(level, tank, contents, ticks);
            return;
        }
        int halfLife = contents.isEmpty() || !Decay.enabled() ? 0 : Decay.halfLife(contents.fluid());
        int decayed = halfLife == 0 ? 0 : Decay.sample(contents.amount(), halfLife, ticks, level.random);
        if (decayed == 0) {
            return;
        }
        decayed = Services.STORAGE.drainTank(level, tank.getBlockPos(), contents.fluid(), decayed);
        Fluid gas = Decay.gasProduct(contents.fluid());
        if (gas != null) {
            catchGas(level, tank, gas, decayed);
        } else {
            catchLead(level, tank, Decay.lead(decayed, level.random));
        }
    }

    /** Gas needs more room than the liquid. What finds no tank next to it blows off at the top. */
    private static void boil(ServerLevel level, FluidTankBlockEntity tank, FluidAmount contents, double ticks) {
        int boiled = Decay.sample(contents.amount(), BoilOff.halfLife(contents.fluid(), tank.getWidth(), tank.getHeight()), ticks, level.random);
        if (boiled == 0) {
            return;
        }
        Fluid gas = BoilOff.gas(contents.fluid());
        int rest = catchGas(level, tank, gas, BoilOff.GAS_PER_LIQUID * Services.STORAGE.drainTank(level, tank.getBlockPos(), contents.fluid(), boiled));
        if (rest > 0) {
            Vec3 top = Vec3.atLowerCornerOf(tank.getBlockPos()).add(tank.getWidth() / 2.0, tank.getHeight() + 0.1, tank.getWidth() / 2.0);
            FluidRelease.puff(level, top, new Vec3(0, 1, 0), gas, Math.min(rest, MAX_PUFF));
        }
    }

    /** Returns what found no room. */
    private static int catchGas(ServerLevel level, FluidTankBlockEntity tank, Fluid gas, int amount) {
        for (BlockPos pos : around(tank)) {
            if (amount > 0 && level.isLoaded(pos) && level.getBlockEntity(pos) instanceof FluidTankBlockEntity) {
                amount -= Services.STORAGE.fillTank(level, pos, gas, amount);
            }
        }
        return amount;
    }

    private static void catchLead(ServerLevel level, FluidTankBlockEntity tank, ItemStack lead) {
        for (BlockPos pos : lead.isEmpty() ? List.<BlockPos>of() : around(tank)) {
            BlockEntity entity = level.isLoaded(pos) ? level.getBlockEntity(pos) : null;
            Decay.Slots slots = entity == null ? null : slots(entity);
            if (slots != null && Decay.insert(slots, lead)) {
                entity.setChanged();
                return;
            }
        }
    }

    /** All blocks that touch a side of the whole tank. */
    private static List<BlockPos> around(FluidTankBlockEntity tank) {
        BlockPos base = tank.getBlockPos();
        int width = tank.getWidth(), height = tank.getHeight();
        List<BlockPos> result = new ArrayList<>();
        for (int a = 0; a < width; a++) {
            for (int b = 0; b < width; b++) {
                result.add(base.offset(a, -1, b));
                result.add(base.offset(a, height, b));
            }
            for (int y = 0; y < height; y++) {
                result.add(base.offset(a, y, 0).relative(Direction.NORTH));
                result.add(base.offset(a, y, width));
                result.add(base.offset(0, y, a).relative(Direction.WEST));
                result.add(base.offset(width, y, a));
            }
        }
        return result;
    }
}
