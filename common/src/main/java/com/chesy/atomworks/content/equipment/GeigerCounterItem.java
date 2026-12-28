package com.chesy.atomworks.content.equipment;

import org.jetbrains.annotations.Nullable;
import com.chesy.atomworks.content.nuclear.Radiation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Clicks and moves its needle with the radiation around the player, see {@link GeigerClient}. Use it to read the exact value. */
public class GeigerCounterItem extends Item {
    /** Dose of the local player, set by the client. Negative without a player. */
    static Supplier<Float> localDose = () -> -1F;

    public GeigerCounterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            float dose = Radiation.exposure(player);
            float worn = dose * Radiation.armorFactor(player);
            MutableComponent message = reading(dose);
            if (dose > 0 && worn < dose) {
                message.append(Component.translatable("message.atomworks.dose_shielded", format(worn)).withStyle(ChatFormatting.GRAY));
            }
            player.displayClientMessage(message, true);
        }
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        float dose = localDose.get();
        if (dose >= 0) {
            tooltip.add(reading(dose));
        }
    }

    private static MutableComponent reading(float dose) {
        String danger = dose < 0.05F ? "clean" : dose < 1 ? "low" : dose < 4 ? "high" : "deadly";
        int color = dose < 0.05F ? 0x8FE388 : dose < 1 ? 0xE8E05C : dose < 4 ? 0xFF9A3C : 0xFF4B4B;
        return Component.translatable("message.atomworks.dose", format(dose)).withStyle(ChatFormatting.GRAY)
            .append(Component.translatable("message.atomworks.dose_" + danger).withStyle(style -> style.withColor(color)));
    }

    private static String format(float dose) {
        return String.format(Locale.ROOT, "%.2f", dose);
    }
}
