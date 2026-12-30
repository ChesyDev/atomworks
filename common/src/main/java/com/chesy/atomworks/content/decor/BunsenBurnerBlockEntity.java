package com.chesy.atomworks.content.decor;

import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.machine.GoggleText;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BunsenBurnerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    /** Ticks an entity can stay in the flame before it catches fire. */
    private static final int PATIENCE = 40;
    private static final int LONGEST_GAP = 5;
    private static final float BLEND_STEP = 0.1f;

    private record Contact(long since, long last) {
    }

    private final Int2ObjectMap<Contact> contacts = new Int2ObjectOpenHashMap<>();
    @Nullable
    private Element sample;
    private boolean closed;
    private int oldColor = FlameColors.GAS;
    private float oldStrength;
    private float blend = 1;

    public BunsenBurnerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Nullable
    public Element sample() {
        return sample;
    }

    public void setSample(@Nullable Element element) {
        if (element != sample) {
            sample = element;
            notifyUpdate();
        }
    }

    public boolean isClosed() {
        return closed;
    }

    public void setClosed(boolean closed) {
        this.closed = closed;
        setChanged();
    }

    public void touch(LivingEntity entity) {
        long now = level.getGameTime();
        contacts.values().removeIf(contact -> now - contact.last > LONGEST_GAP);
        Contact before = contacts.get(entity.getId());
        long since = before == null ? now : before.since;
        contacts.put(entity.getId(), new Contact(since, now));
        if (now - since >= PATIENCE) {
            entity.igniteForSeconds(3);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide && blend < 1) {
            blend = Math.min(1, blend + BLEND_STEP);
        }
    }

    private float blend(float partialTicks) {
        return Math.min(1, blend + BLEND_STEP * partialTicks);
    }

    /** Colour as ARGB, it fades from the old sample to the new one. */
    public int flameColor(float partialTicks) {
        return FastColor.ARGB32.opaque(FastColor.ARGB32.lerp(blend(partialTicks), oldColor, FlameColors.of(sample)));
    }

    /** 0 for the clean flame, 1 with a sample. */
    public float strength(float partialTicks) {
        return Mth.lerp(blend(partialTicks), oldStrength, sample == null ? 0 : 1);
    }

    /** The flame is taller than the block. */
    @Override
    protected AABB createRenderBoundingBox() {
        return super.createRenderBoundingBox().expandTowards(0, 1, 0);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("Closed", closed);
        if (sample != null) {
            tag.putString("Sample", sample.id);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        closed = tag.getBoolean("Closed");
        Element next = Element.find(tag.getString("Sample"));
        if (clientPacket && next != sample) {
            oldColor = flameColor(0);
            oldStrength = strength(0);
            blend = 0;
        }
        sample = next;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (!getBlockState().getValue(BunsenBurnerBlock.LIT)) {
            GoggleText.line(tooltip, "flame_off", ChatFormatting.DARK_GRAY);
        } else if (sample == null) {
            GoggleText.line(tooltip, "flame_clean", ChatFormatting.AQUA);
        } else {
            GoggleText.line(tooltip, sample.displayName().withColor(FlameColors.of(sample))
                .append(Component.literal(" " + sample.symbol + " " + sample.number).withStyle(ChatFormatting.GRAY)));
        }
        return true;
    }
}
