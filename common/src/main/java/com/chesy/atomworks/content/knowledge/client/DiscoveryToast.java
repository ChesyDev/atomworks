package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.registry.ModSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

/** Message for a new element, or for many of them at once. */
public class DiscoveryToast implements Toast {
    private static final int SHOWN = 5000;

    private final Element element;
    private final int added;
    private final int count;
    private boolean played;

    public DiscoveryToast(Element element, int added, int count) {
        this.element = element;
        this.added = added;
        this.count = count;
    }

    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toasts, long time) {
        if (!played && time > 0) {
            played = true;
            toasts.getMinecraft().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.DISCOVER.get(), 1, 1));
        }
        GuiCanvas canvas = new GuiCanvas(graphics);
        ToastCard.draw(canvas, element, added, count, time);
        canvas.flush();
        return time >= SHOWN * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }
}
