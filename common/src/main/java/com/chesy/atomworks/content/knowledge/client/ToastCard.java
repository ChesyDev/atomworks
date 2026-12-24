package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.element.Element;
import net.minecraft.client.resources.language.I18n;

/** Picture of the message for new elements, 160 by 32 pixels. */
final class ToastCard {
    private ToastCard() {
    }

    static void draw(GuiCanvas canvas, Element element, int added, int count, long time) {
        canvas.sprite(HandbookSprites.TOAST, 0, 0);
        BigTile.draw(canvas, element, 5, 5, 24, 22, true);
        float flash = 1 - time / 500F;
        if (flash > 0) {
            canvas.fill(6, 6, 22, 20, Colors.alpha(0xFFFFFFFF, flash));
        }
        boolean single = added == 1;
        canvas.text(GuiCanvas.Face.NORMAL, I18n.get(single ? "handbook.atomworks.toast.new" : "handbook.atomworks.toast.many", added), 35, 7, Colors.BRASS);
        String progress = I18n.get("handbook.atomworks.progress", count, Element.ALL.size());
        int room = 118;
        if (single) {
            int progressWidth = canvas.width(GuiCanvas.Face.TINY, progress);
            canvas.text(GuiCanvas.Face.TINY, progress, 154 - progressWidth, 19, Colors.SOFT);
            room -= progressWidth + 4;
            canvas.text(GuiCanvas.Face.NORMAL, canvas.fit(GuiCanvas.Face.NORMAL, TableView.name(element), room), 35, 17, Colors.TEXT);
        } else {
            canvas.text(GuiCanvas.Face.NORMAL, canvas.fit(GuiCanvas.Face.NORMAL, progress, room), 35, 17, Colors.TEXT);
        }
    }
}
