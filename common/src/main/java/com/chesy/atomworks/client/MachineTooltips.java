package com.chesy.atomworks.client;

import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.world.level.ItemLike;

/** Create style tooltips: the "Hold Shift" summary from lang keys and the stress values. Call it from ClientEvents.SETUP. */
public final class MachineTooltips {
    private MachineTooltips() {
    }

    /** Reads block.atomworks.(id).tooltip.summary, .condition1, .behaviour1 and so on. */
    public static void register(ItemLike... items) {
        for (ItemLike item : items) {
            TooltipModifier.REGISTRY.register(item.asItem(), new ItemDescription.Modifier(item.asItem(), FontHelper.Palette.STANDARD_CREATE)
                .andThen(TooltipModifier.mapNull(KineticStats.create(item.asItem()))));
        }
    }
}
