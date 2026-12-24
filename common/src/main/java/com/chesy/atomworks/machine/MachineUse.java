package com.chesy.atomworks.machine;

import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.storage.MachineInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** Right click behaviour shared by all machines: fill and drain with containers, insert items, take results with an empty hand. */
public final class MachineUse {
    private static final MachineInventory.Role[] TAKE = {MachineInventory.Role.OUTPUT, MachineInventory.Role.INPUT};
    private static final MachineInventory.Role[] TAKE_SNEAKING = {MachineInventory.Role.CATALYST, MachineInventory.Role.INPUT, MachineInventory.Role.OUTPUT};

    private MachineUse() {
    }

    public static ItemInteractionResult use(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.isEmpty()) {
            return hand == InteractionHand.MAIN_HAND && takeItems(level, player, machine) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (Services.STORAGE.useFluidContainer(level, pos, player, hand, hit.getDirection())) {
            return ItemInteractionResult.SUCCESS;
        }
        ItemStack rest = machine.inventory().addInput(stack, level.isClientSide);
        if (rest.getCount() == stack.getCount()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            player.setItemInHand(hand, player.hasInfiniteMaterials() ? stack : rest);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.5f, 1.2f);
        }
        return ItemInteractionResult.SUCCESS;
    }

    /** Results first, then the inputs. While sneaking the catalyst comes back, then the inputs. */
    private static boolean takeItems(Level level, Player player, MachineBlockEntity machine) {
        MachineInventory inventory = machine.inventory();
        for (MachineInventory.Role role : player.isShiftKeyDown() ? TAKE_SNEAKING : TAKE) {
            boolean taken = false;
            for (int slot : inventory.slots(role)) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                taken = true;
                if (!level.isClientSide) {
                    player.getInventory().placeItemBackInInventory(inventory.removeItemNoUpdate(slot));
                    inventory.setChanged();
                }
            }
            if (taken) {
                if (!level.isClientSide) {
                    level.playSound(null, machine.getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2f, 1f + level.random.nextFloat());
                }
                return true;
            }
        }
        return false;
    }
}
