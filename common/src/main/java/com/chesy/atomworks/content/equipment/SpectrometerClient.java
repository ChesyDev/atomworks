package com.chesy.atomworks.content.equipment;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.Level;
import net.minecraft.tags.BiomeTags;
import net.minecraft.core.BlockPos;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.event.ClientEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Card beside the crosshair with the result of the last measurement. */
public final class SpectrometerClient {
    private static final int ROWS = 8;
    private static final int TILE = 18;
    private static final int BAR = 62;
    private static final int WIDTH = TILE + 4 + BAR + 34;
    private static final int ROW_HEIGHT = 12;
    private static final int SHOW_TICKS = 160;
    private static final int GROW_TICKS = 14;
    private static final int FADE_TICKS = 12;

    private static Component title = Component.empty();
    private static Composition result;
    private static int age;

    private SpectrometerClient() {
    }

    static void init() {
        ClientEvents.TICK.add(SpectrometerClient::tick);
        ClientEvents.HUD.add(SpectrometerClient::renderHud);
    }

    static void show(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.WATER) && level.getBiome(pos).is(BiomeTags.IS_OCEAN)) {
            show(Component.translatable("spectrometer.atomworks.seawater"), Compositions.seawater());
            return;
        }
        show(state.getBlock().getName(), Compositions.of(state));
    }

    static void show(Entity entity) {
        show(entity.getDisplayName(), Compositions.of(entity));
    }

    private static void show(Component name, Composition composition) {
        Minecraft minecraft = Minecraft.getInstance();
        if (composition == null) {
            return;
        }
        title = name;
        result = composition;
        age = 0;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT.value(), 1.6F, 0.3F));
    }

    private static void tick(Minecraft minecraft) {
        if (result != null && !minecraft.isPaused() && ++age > SHOW_TICKS || minecraft.level == null) {
            result = null;
        }
    }

    private static void renderHud(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (result == null || minecraft.options.hideGui) {
            return;
        }
        float time = age + delta.getGameTimeDeltaPartialTick(false);
        float fade = Mth.clamp(Math.min(time / 4, (SHOW_TICKS - time) / FADE_TICKS), 0.02F, 1);
        float grow = 1 - (float) Math.pow(1 - Mth.clamp(time / GROW_TICKS, 0, 1), 3);
        Font font = minecraft.font;
        List<Composition.Share> shares = result.shares();
        int rows = Math.min(ROWS, shares.size());
        boolean traces = !result.traces().isEmpty() || shares.size() > ROWS;
        int height = 16 + rows * ROW_HEIGHT + (traces ? 13 : 1);
        int x = graphics.guiWidth() / 2 - 24 - WIDTH;
        int y = Mth.clamp(graphics.guiHeight() / 2 - height / 2, 6, Math.max(6, graphics.guiHeight() - height - 50));
        int alpha = (int) (fade * 255) << 24;
        panel(graphics, x - 6, y - 5, WIDTH + 12, height + 8, fade);
        graphics.drawString(font, font.plainSubstrByWidth(title.getString(), WIDTH), x, y, alpha | 0xF4F0E0);
        graphics.fill(x, y + 10, x + WIDTH, y + 11, alpha(0x8A9AA8, fade * 0.6F));
        for (int i = 0; i < rows; i++) {
            row(graphics, font, shares.get(i), x, y + 15 + i * ROW_HEIGHT, grow, fade);
        }
        if (traces) {
            traces(graphics, font, x, y + 17 + rows * ROW_HEIGHT, alpha);
        }
    }

    private static void row(GuiGraphics graphics, Font font, Composition.Share share, int x, int y, float grow, float fade) {
        Element element = share.element();
        int color = element.category.color;
        int alpha = (int) (fade * 255) << 24;
        graphics.fill(x, y, x + TILE, y + 10, alpha(color, fade));
        graphics.fill(x + 1, y + 1, x + TILE - 1, y + 9, alpha(darker(color), fade));
        graphics.drawString(font, element.symbol, x + (TILE - font.width(element.symbol)) / 2 + 1, y + 1, alpha | 0xFFFFFF);
        int left = x + TILE + 4;
        graphics.fill(left, y + 2, left + BAR, y + 8, alpha(0x0B0F14, fade * 0.8F));
        int length = Math.max(1, Math.round(BAR * share.percent() / 100 * grow));
        graphics.fill(left, y + 2, left + length, y + 8, alpha(color, fade));
        graphics.fill(left, y + 2, left + length, y + 3, alpha(0xFFFFFF, fade * 0.35F));
        String text = String.format(Locale.ROOT, share.percent() < 0.995F ? "%.2f%%" : share.percent() < 9.95F ? "%.1f%%" : "%.0f%%", share.percent());
        graphics.drawString(font, text, x + WIDTH - font.width(text), y + 1, alpha | 0xC8D2DA);
    }

    private static void traces(GuiGraphics graphics, Font font, int x, int y, int alpha) {
        Component label = Component.translatable("spectrometer.atomworks.traces");
        graphics.drawString(font, label, x, y, alpha | 0x8A96A2);
        int at = x + font.width(label) + 3;
        List<Element> rest = new ArrayList<>(result.traces());
        result.shares().stream().skip(ROWS).map(Composition.Share::element).forEach(rest::add);
        for (Element element : rest) {
            int width = font.width(element.symbol);
            if (at + width > x + WIDTH) {
                return;
            }
            graphics.drawString(font, element.symbol, at, y, alpha | element.category.color);
            at += width + 4;
        }
    }

    private static void panel(GuiGraphics graphics, int x, int y, int width, int height, float fade) {
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, alpha(0x141A22, fade * 0.86F));
        graphics.fill(x + 1, y, x + width - 1, y + 1, alpha(0xE0B85A, fade));
        graphics.fill(x + 1, y + height - 1, x + width - 1, y + height, alpha(0x8A5A34, fade));
        graphics.fill(x, y + 1, x + 1, y + height - 1, alpha(0xC09248, fade));
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, alpha(0xA87640, fade));
    }

    private static int alpha(int color, float alpha) {
        return (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | color & 0xFFFFFF;
    }

    private static int darker(int color) {
        return (color >> 16 & 255) * 2 / 5 << 16 | (color >> 8 & 255) * 2 / 5 << 8 | (color & 255) * 2 / 5;
    }
}
