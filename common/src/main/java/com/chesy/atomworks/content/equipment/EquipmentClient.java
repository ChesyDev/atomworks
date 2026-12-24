package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.event.ClientEvents;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.function.Supplier;

public final class EquipmentClient {
    /** Share of the tank that is filled, picks the model with the right level. */
    private static final ResourceLocation FILL = Constants.id("fill");
    private static final List<Supplier<? extends Item>> TANKS = List.of(EquipmentContent.CANISTER, EquipmentContent.PLASMA_CUTTER, EquipmentContent.HYDROGEN_JETPACK);

    private EquipmentClient() {
    }

    public static void init() {
        GeigerClient.init();
        PlasmaCutterClient.init();
        JetpackClient.init();
        SpectrometerClient.init();
        WornParts.init();
        ClientEvents.SETUP.add(() -> {
            ClampedItemPropertyFunction fill = (stack, level, entity, seed) -> FluidContainerItem.fill(stack);
            TANKS.forEach(tank -> ItemProperties.register(tank.get(), FILL, fill));
            MachineTooltips.register(EquipmentContent.CANISTER.get(), EquipmentContent.SPECTROMETER.get(), EquipmentContent.GEIGER_COUNTER.get(), EquipmentContent.PLASMA_CUTTER.get(),
                EquipmentContent.HYDROGEN_JETPACK.get(), EquipmentContent.FERTILIZER.get(), EquipmentContent.IODINE_TABLETS.get(), EquipmentContent.HANDBOOK.get(),
                EquipmentContent.HAZMAT_HELMET.get(), EquipmentContent.HAZMAT_CHESTPLATE.get(), EquipmentContent.HAZMAT_LEGGINGS.get(), EquipmentContent.HAZMAT_BOOTS.get());
        });
    }

    /** Called when the game creates its item colors. Tint 1 is the fluid in the window. */
    public static void registerColors(ItemColors colors) {
        for (Supplier<? extends Item> tank : TANKS) {
            colors.register((stack, tint) -> tint == 1 ? 0xFF000000 | FluidContainerItem.color(stack) : -1, tank.get());
        }
    }
}
