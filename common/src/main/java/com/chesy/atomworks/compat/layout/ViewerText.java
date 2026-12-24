package com.chesy.atomworks.compat.layout;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** Texts of the recipe views, the keys come from tools/content/compat_lang.py. */
public final class ViewerText {
    private static final int SECOND = 20;
    private static final int MINUTE = 60 * SECOND;
    private static final int HOUR = 60 * MINUTE;

    private ViewerText() {
    }

    public static MutableComponent of(String key, Object... args) {
        return Component.translatable("viewer.atomworks." + key, args);
    }

    /** Length in ticks with the two largest units that matter, such as 1 min 30 s. */
    public static MutableComponent time(int ticks) {
        if (ticks < MINUTE) {
            return of("seconds", decimal(Math.round(ticks * 10F / SECOND) / 10F));
        }
        if (ticks < HOUR) {
            MutableComponent minutes = of("minutes", ticks / MINUTE);
            int seconds = ticks % MINUTE / SECOND;
            return seconds == 0 ? minutes : minutes.append(" ").append(of("seconds", seconds));
        }
        MutableComponent hours = of("hours", ticks / HOUR);
        int minutes = ticks % HOUR / MINUTE;
        return minutes == 0 ? hours : hours.append(" ").append(of("minutes", minutes));
    }

    public static String number(int value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    /** Short form for the status line, 1048576 becomes 1.05M. */
    public static String compact(int value) {
        return value < 1_000_000 ? number(value) : decimal(Math.round(value / 10_000F) / 100F) + "M";
    }

    /** At most two digits after the point. */
    static String decimal(float value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        return text.replaceAll("\\.?0+$", "");
    }

    /** Amount of a fluid in mB as short as possible, for the corner of a slot. */
    public static String amount(int amount) {
        return amount < 10_000 ? String.valueOf(amount) : decimal(amount / 1000F) + "B";
    }

    public static String chance(float chance) {
        float percent = chance * 100;
        return percent < 1 ? "<1%" : Math.round(percent) + "%";
    }
}
