package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.content.knowledge.Discoveries;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.mixin.knowledge.ClientAdvancementsAccessor;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/** Found elements of the player on this client, read from the progress of the discovery advancement. */
public final class Discovery {
    /** More elements than this in one go only get one common message. */
    private static final int SINGLE_TOASTS = 3;
    private static final int INTERVAL = 5;
    private static final BitSet FOUND = new BitSet();
    @Nullable
    private static ClientAdvancements source;
    private static boolean loaded;

    private Discovery() {
    }

    public static boolean isFound(Element element) {
        return FOUND.get(element.number);
    }

    public static int count() {
        return FOUND.cardinality();
    }

    public static void tick(Minecraft minecraft) {
        ClientPacketListener connection = minecraft.getConnection();
        ClientAdvancements advancements = connection == null ? null : connection.getAdvancements();
        if (advancements != source) {
            source = advancements;
            loaded = false;
            FOUND.clear();
        }
        if (advancements == null || minecraft.level == null || minecraft.level.getGameTime() % INTERVAL != 0) {
            return;
        }
        Advancement table = advancements.getAdvancements().get(Discoveries.TABLE);
        AdvancementProgress progress = table == null ? null : ((ClientAdvancementsAccessor) advancements).atomworks$progress().get(table);
        if (progress == null) {
            return;
        }
        // In singleplayer the object can be the one of the server, which changes without a new packet. So the content is compared.
        boolean first = !loaded;
        loaded = true;
        List<Element> added = new ArrayList<>();
        for (Element element : Element.ALL) {
            boolean found = Discoveries.has(progress, element);
            if (found && !FOUND.get(element.number)) {
                added.add(element);
            }
            FOUND.set(element.number, found);
        }
        if (!first && !added.isEmpty()) {
            announce(minecraft, added);
        }
    }

    private static void announce(Minecraft minecraft, List<Element> added) {
        int count = count();
        if (added.size() > SINGLE_TOASTS) {
            minecraft.getToasts().addToast(new DiscoveryToast(added.get(added.size() - 1), added.size(), count));
            return;
        }
        for (int i = 0; i < added.size(); i++) {
            minecraft.getToasts().addToast(new DiscoveryToast(added.get(i), 1, count - added.size() + 1 + i));
        }
    }
}
