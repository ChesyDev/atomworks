package com.chesy.atomworks.mixin.equipment;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Flying with a jetpack is no cheating, the server would kick the player after four seconds. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerAccessor {
    @Accessor("aboveGroundTickCount")
    void atomworks$setAboveGroundTickCount(int ticks);
}
