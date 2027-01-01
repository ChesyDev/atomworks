package com.chesy.atomworks.content.reaction;

import com.chesy.atomworks.platform.Services;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** /atomworks gas: shows admins where flammable gas hangs in the air. */
final class GasCommand {
    private static final int ADMIN = 2;
    static final int INTERVAL = 10;
    private static final int LISTED = 10;
    private static final double RANGE = 48;
    private static final Set<UUID> WATCHERS = new HashSet<>();

    private GasCommand() {
    }

    static void clear() {
        WATCHERS.clear();
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("atomworks").requires(source -> source.hasPermission(ADMIN))
            .then(Commands.literal("gas")
                .then(Commands.literal("show").executes(context -> show(context.getSource())))
                .then(Commands.literal("list").executes(context -> list(context.getSource())))
                .then(Commands.literal("clear").executes(context -> remove(context.getSource())))));
    }

    private static int show(CommandSourceStack source) throws CommandSyntaxException {
        UUID player = source.getPlayerOrException().getUUID();
        boolean on = WATCHERS.add(player);
        if (!on) {
            WATCHERS.remove(player);
        }
        source.sendSuccess(() -> text(on ? "show_on" : "show_off"), false);
        return on ? 1 : 0;
    }

    private static int list(CommandSourceStack source) {
        List<GasClouds.View> clouds = nearest(source.getLevel(), source.getPosition());
        source.sendSuccess(() -> text("count", clouds.size()), false);
        for (GasClouds.View cloud : clouds.subList(0, Math.min(LISTED, clouds.size()))) {
            source.sendSuccess(() -> Component.literal(String.format("%d %d %d: ", Mth.floor(cloud.pos().x), Mth.floor(cloud.pos().y), Mth.floor(cloud.pos().z)))
                .withStyle(ChatFormatting.GRAY).append(describe(cloud)), false);
        }
        return clouds.size();
    }

    private static int remove(CommandSourceStack source) {
        int count = GasClouds.remove(source.getLevel());
        source.sendSuccess(() -> text("cleared", count), true);
        return count;
    }

    static void tick(ServerPlayer player) {
        if (player.tickCount % INTERVAL != 0 || !WATCHERS.contains(player.getUUID())) {
            return;
        }
        if (!player.hasPermissions(ADMIN)) {
            WATCHERS.remove(player.getUUID());
            return;
        }
        List<GasClouds.View> clouds = nearest(player.serverLevel(), player.position());
        Services.NETWORK.sendToPlayer(player, new GasOutlinePayload(clouds.stream().filter(cloud -> cloud.pos().closerThan(player.position(), RANGE))
            .map(cloud -> new GasOutlinePayload.Outline(cloud.pos(), (float) cloud.area().getXsize() / 2, cloud.explosive())).toList()));
        player.displayClientMessage(clouds.isEmpty() ? text("none").withStyle(ChatFormatting.GRAY) : describe(clouds.get(0)), true);
    }

    private static List<GasClouds.View> nearest(ServerLevel level, Vec3 pos) {
        return GasClouds.all(level).stream().sorted(Comparator.comparingDouble(cloud -> cloud.pos().distanceToSqr(pos))).toList();
    }

    private static MutableComponent describe(GasClouds.View cloud) {
        return text(cloud.closed() ? "closed" : "open", Services.FLUIDS.name(cloud.fluid()), Math.round(cloud.amount()))
            .withStyle(cloud.explosive() ? ChatFormatting.RED : ChatFormatting.GOLD);
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("command.atomworks.gas." + key, args);
    }
}
