package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModSounds;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class CrystalPullerBlockEntity extends GlowingMachineBlockEntity {
    private static final float RETURN_SPEED = 0.07f;
    private static final float FOLLOW_SPEED = 0.03f;

    /** Result of the current recipe, client side only. */
    private Item crystal = Items.AIR;
    private int lastCount = -1;
    private float lift = 1;
    private float previousLift = 1;
    private boolean returning;
    private float turn;
    private float previousTurn;

    public CrystalPullerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 0.02f, 0.008f);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.CRYSTAL_GROWING;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of(inputTank(4000));
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(3, 0, 1);
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        previousLift = lift;
        previousTurn = turn;
        int count = finished().getCount();
        if (lastCount >= 0 && count > lastCount) {
            celebrate();
        }
        lastCount = count;
        float goal = growing() ? progressFraction(0) : 1;
        returning = goal < lift - (returning ? 0 : 0.1f);
        lift = Mth.approach(lift, goal, returning ? RETURN_SPEED : FOLLOW_SPEED);
        if (running) {
            turn += 1.5f + Math.min(3, Math.abs(getSpeed()) / 64);
            MachineSounds.loop(this, ModSounds.ELECTROLYZER_HUM, 0.14f, 0.8f);
        }
    }

    private boolean growing() {
        return running || progress > 0;
    }

    /** A finished crystal leaves the chamber. */
    private void celebrate() {
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 1.3;
        double z = worldPosition.getZ() + 0.5;
        level.playLocalSound(x, y, z, ModSounds.CRYSTAL_CHIME.get(), SoundSource.BLOCKS, 0.6f, 0.95f + level.random.nextFloat() * 0.1f, false);
        for (int i = 0; i < 8; i++) {
            level.addParticle(ParticleTypes.END_ROD, x + level.random.nextGaussian() * 0.12, y + level.random.nextGaussian() * 0.15, z + level.random.nextGaussian() * 0.12,
                level.random.nextGaussian() * 0.01, 0.01, level.random.nextGaussian() * 0.01);
        }
    }

    private ItemStack finished() {
        return inventory.getItem(inventory.getContainerSize() - 1);
    }

    /** Zero while the seed touches the melt, one with the crystal at the top. */
    public float lift(float partialTicks) {
        return Mth.lerp(partialTicks, previousLift, lift);
    }

    /** The way back down happens without a crystal. */
    public boolean holdsCrystal() {
        return !returning && (growing() || !finished().isEmpty());
    }

    public Item crystal() {
        return growing() || finished().isEmpty() ? crystal : finished().getItem();
    }

    /** True while there is melt in the crucible. */
    public boolean molten() {
        return growing();
    }

    /** Degrees. */
    public float turn(float partialTicks) {
        return Mth.lerp(partialTicks, previousTurn, turn);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        MachineRecipe recipe = currentRecipe();
        if (clientPacket && recipe != null && !recipe.results().isEmpty()) {
            tag.putString("Crystal", BuiltInRegistries.ITEM.getKey(recipe.results().get(0).stack().getItem()).toString());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (clientPacket && tag.contains("Crystal")) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("Crystal"));
            crystal = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        }
    }
}
