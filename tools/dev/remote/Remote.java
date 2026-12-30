package net.minecraft.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Answers one JSON request per line on a local port. Only for development, it is never part of the mod. */
public class Remote implements Runnable, CommandSource {
    private final int port;
    private volatile JsonArray output = new JsonArray();

    public Remote(int port) {
        this.port = port;
        Thread thread = new Thread(this, "remote");
        thread.setDaemon(true);
        thread.start();
    }

    @Override
    public void run() {
        try (ServerSocket server = new ServerSocket(port, 5, InetAddress.getLoopbackAddress())) {
            while (true) {
                try (Socket socket = server.accept()) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                    OutputStream out = socket.getOutputStream();
                    for (String line = in.readLine(); line != null; line = in.readLine()) {
                        JsonObject request = JsonParser.parseString(line).getAsJsonObject();
                        JsonObject answer = new JsonObject();
                        answer.add("id", request.get("id"));
                        try {
                            answer.add("result", handle(request.get("method").getAsString(), request.getAsJsonObject("params")));
                        } catch (Throwable error) {
                            Throwable cause = error.getCause() == null ? error : error.getCause();
                            answer.addProperty("error", cause.toString());
                        }
                        out.write((answer + "\n").getBytes(StandardCharsets.UTF_8));
                        out.flush();
                    }
                } catch (java.io.IOException | RuntimeException error) {
                    error.printStackTrace();
                }
            }
        } catch (Throwable error) {
            error.printStackTrace();
        }
    }

    private JsonObject handle(String method, JsonObject params) throws Exception {
        Minecraft game = Minecraft.getInstance();
        JsonObject result = new JsonObject();
        switch (method) {
            case "status" -> {
                result.addProperty("state", game.level != null && game.player != null ? "world" : game.screen instanceof TitleScreen && game.getOverlay() == null ? "title" : "loading");
                result.addProperty("screen", game.screen == null ? "" : game.screen.getClass().getName());
                result.addProperty("fps", game.getFps());
            }
            case "world.create" -> {
                game.submit(() -> game.createWorldOpenFlows().createFreshLevel(params.get("name").getAsString(),
                    new LevelSettings(params.get("name").getAsString(), GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1, false, false),
                    access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions())).get();
                while (game.level == null || game.player == null || game.screen != null) {
                    Thread.sleep(200);
                }
            }
            case "command" -> {
                JsonArray lines = output = new JsonArray();
                game.getSingleplayerServer().submit(() -> {
                    ServerPlayer player = game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                    game.getSingleplayerServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4).withSource(this), params.get("command").getAsString());
                }).get();
                result.add("output", lines);
            }
            case "ticks" -> {
                long end = game.level.getGameTime() + params.get("count").getAsLong();
                while (game.level.getGameTime() < end) {
                    Thread.sleep(20);
                }
                game.submit(() -> {
                }).get();
            }
            case "teleport" -> game.getSingleplayerServer().submit(() ->
                game.getSingleplayerServer().getPlayerList().getPlayers().get(0).teleportTo(params.get("x").getAsDouble(), params.get("y").getAsDouble(), params.get("z").getAsDouble())).get();
            case "lookAt" -> {
                Thread.sleep(150);
                game.submit(() -> game.player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(params.get("x").getAsDouble(), params.get("y").getAsDouble(), params.get("z").getAsDouble()))).get();
            }
            case "window.resize" -> game.submit(() -> GLFW.glfwSetWindowSize(game.getWindow().getWindow(), params.get("width").getAsInt(), params.get("height").getAsInt())).get();
            case "key" -> {
                int key = InputConstants.getKey("key.keyboard." + params.get("key").getAsString()).getValue();
                int hold = params.has("hold") ? params.get("hold").getAsInt() : 50;
                game.submit(() -> game.keyboardHandler.keyPress(game.getWindow().getWindow(), key, 0, 1, 0)).get();
                Thread.sleep(hold);
                game.submit(() -> game.keyboardHandler.keyPress(game.getWindow().getWindow(), key, 0, 0, 0)).get();
            }
            case "press", "release" -> {
                int key = InputConstants.getKey("key.keyboard." + params.get("key").getAsString()).getValue();
                game.submit(() -> game.keyboardHandler.keyPress(game.getWindow().getWindow(), key, 0, method.equals("press") ? 1 : 0, 0)).get();
            }
            case "type" -> {
                Method typed = KeyboardHandler.class.getDeclaredMethod("charTyped", long.class, int.class, int.class);
                typed.setAccessible(true);
                game.submit(() -> params.get("text").getAsString().chars().forEach(c -> invoke(typed, game.keyboardHandler, game.getWindow().getWindow(), c, 0))).get();
            }
            case "hover" -> mouse(game, params);
            case "click" -> {
                mouse(game, params);
                Method press = MouseHandler.class.getDeclaredMethod("onPress", long.class, int.class, int.class, int.class);
                press.setAccessible(true);
                int button = params.has("button") ? params.get("button").getAsInt() : 0;
                int hold = params.has("hold") ? params.get("hold").getAsInt() : 50;
                game.submit(() -> invoke(press, game.mouseHandler, game.getWindow().getWindow(), button, 1, 0)).get();
                Thread.sleep(hold);
                game.submit(() -> invoke(press, game.mouseHandler, game.getWindow().getWindow(), button, 0, 0)).get();
            }
            case "scroll" -> {
                mouse(game, params);
                Method scroll = MouseHandler.class.getDeclaredMethod("onScroll", long.class, double.class, double.class);
                scroll.setAccessible(true);
                game.submit(() -> invoke(scroll, game.mouseHandler, game.getWindow().getWindow(), 0.0, params.get("amount").getAsDouble())).get();
            }
            case "slots" -> {
                AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) game.screen;
                java.lang.reflect.Field left = AbstractContainerScreen.class.getDeclaredField("leftPos");
                java.lang.reflect.Field top = AbstractContainerScreen.class.getDeclaredField("topPos");
                left.setAccessible(true);
                top.setAccessible(true);
                JsonArray slots = new JsonArray();
                for (Slot slot : screen.getMenu().slots) {
                    JsonObject entry = new JsonObject();
                    entry.addProperty("item", slot.getItem().toString());
                    entry.addProperty("x", left.getInt(screen) + slot.x + 8);
                    entry.addProperty("y", top.getInt(screen) + slot.y + 8);
                    slots.add(entry);
                }
                result.add("slots", slots);
            }
            case "closeScreen" -> game.submit(() -> game.setScreen(null)).get();
            case "screenshot" -> {
                File file = new File(params.get("path").getAsString());
                game.submit(() -> {
                    try (var image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
                        image.writeToFile(file);
                    } catch (java.io.IOException error) {
                        throw new RuntimeException(error);
                    }
                }).get();
            }
            case "quit" -> game.execute(game::stop);
            default -> throw new IllegalArgumentException("Unknown method " + method);
        }
        return result;
    }

    /** Position in GUI pixels. Without one the mouse stays, so a click works in the world. */
    private static void mouse(Minecraft game, JsonObject params) throws Exception {
        if (!params.has("x")) {
            return;
        }
        Method move = MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
        move.setAccessible(true);
        double scale = game.getWindow().getGuiScale();
        game.submit(() -> invoke(move, game.mouseHandler, game.getWindow().getWindow(), params.get("x").getAsDouble() * scale, params.get("y").getAsDouble() * scale)).get();
        Thread.sleep(150);
    }

    private static void invoke(Method method, Object target, Object... arguments) {
        try {
            method.invoke(target, arguments);
        } catch (ReflectiveOperationException error) {
            throw new RuntimeException(error.getCause() == null ? error : error.getCause());
        }
    }

    @Override
    public void sendSystemMessage(Component message) {
        output.add(message.getString());
    }

    @Override
    public boolean acceptsSuccess() {
        return true;
    }

    @Override
    public boolean acceptsFailure() {
        return true;
    }

    @Override
    public boolean shouldInformAdmins() {
        return false;
    }
}
