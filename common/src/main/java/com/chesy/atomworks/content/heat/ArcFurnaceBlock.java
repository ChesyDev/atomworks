package com.chesy.atomworks.content.heat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The crucible is open, items that fall into it are used like in a basin. */
public class ArcFurnaceBlock extends GlowingMachineBlock<ArcFurnaceBlockEntity> {
    public ArcFurnaceBlock(Properties properties, VoxelShape lower, VoxelShape upper) {
        super(properties, 13, ArcFurnaceBlockEntity.class, () -> HeatContent.ARC_FURNACE_ENTITY.get(), lower, upper);
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityAfterFallOn(level, entity);
        if (entity.level().isClientSide || !(entity instanceof ItemEntity item) || !item.isAlive() || !(level.getBlockEntity(item.blockPosition()) instanceof ArcFurnaceBlockEntity furnace)) {
            return;
        }
        ItemStack rest = furnace.inventory().addInput(item.getItem(), false);
        if (rest.isEmpty()) {
            item.discard();
        } else if (rest.getCount() < item.getItem().getCount()) {
            item.setItem(rest);
        }
    }
}
