import java.io.InputStream;
import java.lang.instrument.Instrumentation;
import java.lang.invoke.MethodHandles;
import java.util.Map;
import java.util.Set;

/** Java agent for development clients. It waits for the game and puts Remote.class next to Minecraft.class. */
public class Agent {
    public static void premain(String port, Instrumentation instrumentation) {
        Thread thread = new Thread(() -> {
            try {
                // Looking at the game class earlier would load others before Forge is ready for them.
                while (find(instrumentation, "net.minecraft.client.gui.screens.TitleScreen") == null) {
                    Thread.sleep(500);
                }
                Thread.sleep(3000);
                Class<?> game = find(instrumentation, "net.minecraft.client.Minecraft");
                Module own = Agent.class.getModule();
                if (game.getModule().isNamed()) {
                    instrumentation.redefineModule(game.getModule(), Set.of(), Map.of(), Map.of("net.minecraft.client", Set.of(own)), Set.of(), Map.of());
                }
                try (InputStream in = Agent.class.getResourceAsStream("/net/minecraft/client/Remote.class")) {
                    Class<?> remote = MethodHandles.privateLookupIn(game, MethodHandles.lookup()).defineClass(in.readAllBytes());
                    remote.getDeclaredConstructor(int.class).newInstance(Integer.parseInt(port));
                }
            } catch (Throwable error) {
                error.printStackTrace();
            }
        }, "remote-agent");
        thread.setDaemon(true);
        thread.start();
    }

    private static Class<?> find(Instrumentation instrumentation, String name) {
        for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
            if (loaded.getName().equals(name)) {
                return loaded;
            }
        }
        return null;
    }
}
