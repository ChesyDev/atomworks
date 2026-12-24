package com.chesy.atomworks.compat.jade;

import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.machine.TallMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Only loaded by Jade, through the annotation on NeoForge and the entrypoint on Fabric. */
@WailaPlugin
public class AtomworksJade implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerItemStorage(MachineSlots.INSTANCE, MachineBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerItemStorageClient(MachineSlots.INSTANCE);
        registration.registerBlockComponent(MachineInfo.INSTANCE, Block.class);
        registration.addRayTraceCallback((hit, accessor, original) -> lowerHalf(registration, accessor));
    }

    /** The upper half of a tall machine has no block entity, so Jade gets the lower one instead. */
    @Nullable
    private static Accessor<?> lowerHalf(IWailaClientRegistration registration, @Nullable Accessor<?> accessor) {
        if (!(accessor instanceof BlockAccessor block) || !(block.getBlock() instanceof TallMachineBlock<?>) || !TallMachineBlock.isUpper(block.getBlockState())) {
            return accessor;
        }
        Level level = block.getLevel();
        BlockPos below = block.getPosition().below();
        if (!level.getBlockState(below).is(block.getBlock())) {
            return accessor;
        }
        return registration.blockAccessor().from(block)
            .hit(block.getHitResult().withPosition(below))
            .blockState(level.getBlockState(below))
            .blockEntity(() -> level.getBlockEntity(below))
            .build();
    }
}
