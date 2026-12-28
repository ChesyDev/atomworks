package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.element.Element;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

/** Window of the handbook. The drawing is done by {@link Handbook}, this class handles input, sounds and tooltips. */
public class HandbookScreen extends Screen {
    private final Handbook book = new Handbook(this::onClose, HandbookScreen::playPageTurn);
    private final long opened = Util.getMillis();
    private EditBox search;

    public HandbookScreen(@Nullable Element element) {
        super(Component.translatable("handbook.atomworks.title"));
        ElementGuide.update();
        if (element != null) {
            book.open(element);
        }
    }

    private static void playPageTurn() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
    }

    @Override
    protected void init() {
        book.resize(width, height);
        String text = search == null ? "" : search.getValue();
        search = new EditBox(font, book.searchX() + 17, book.searchY() + 4, book.searchWidth() - 22, 9, Component.translatable("handbook.atomworks.search"));
        search.setBordered(false);
        search.setMaxLength(24);
        search.setTextColor(Colors.TEXT & 0xFFFFFF);
        search.setHint(Component.translatable("handbook.atomworks.search").withStyle(style -> style.withColor(Colors.FAINT & 0xFFFFFF)));
        search.setValue(text);
        search.setResponder(book.table::search);
        addWidget(search);
        showSearch();
    }

    /** The field only takes part while the table is open. */
    private void showSearch() {
        boolean visible = !book.onPage();
        search.visible = visible;
        search.active = visible;
        if (!visible) {
            blur();
        }
    }

    private void blur() {
        search.setFocused(false);
        setFocused(null);
    }

    private void focus() {
        setFocused(search);
        search.setFocused(true);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        showSearch();
        GuiCanvas canvas = new GuiCanvas(graphics);
        book.draw(canvas, mouseX, mouseY, (Util.getMillis() - opened) / 1000F, search.isFocused());
        canvas.flush();
        if (search.visible) {
            search.render(graphics, mouseX, mouseY, partialTick);
        }
        HitList.Area area = book.areaAt(mouseX, mouseY);
        if (area != null && area.tooltip() != null) {
            graphics.renderComponentTooltip(font, area.tooltip().get(), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        blur();
        boolean wasOnPage = book.onPage();
        if (book.click(mouseX, mouseY, button)) {
            if (wasOnPage == book.onPage() && minecraft.screen == this) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            }
            return true;
        }
        if (button == InputConstants.MOUSE_BUTTON_RIGHT && book.onPage()) {
            book.openTable();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        return scrollY != 0 && book.scroll(mouseX, mouseY, scrollY);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        boolean escape = key == InputConstants.KEY_ESCAPE;
        if (search.isFocused()) {
            if (escape && !search.getValue().isEmpty()) {
                search.setValue("");
                return true;
            }
            if (escape) {
                blur();
                return true;
            }
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
                Element match = book.table.firstMatch();
                if (match != null) {
                    book.open(match);
                }
                return true;
            }
            if (key != InputConstants.KEY_UP && key != InputConstants.KEY_DOWN) {
                return search.keyPressed(key, scanCode, modifiers) || search.canConsumeInput();
            }
            blur();
        }
        if (book.onPage() && (escape || key == InputConstants.KEY_BACKSPACE)) {
            book.openTable();
            return true;
        }
        if (!book.onPage() && hasControlDown() && key == InputConstants.KEY_F) {
            focus();
            return true;
        }
        return navigate(key) || openRecipes(key) || super.keyPressed(key, scanCode, modifiers);
    }

    private boolean navigate(int key) {
        switch (key) {
            case InputConstants.KEY_LEFT -> book.move(-1, 0);
            case InputConstants.KEY_RIGHT -> book.move(1, 0);
            case InputConstants.KEY_UP -> book.move(0, -1);
            case InputConstants.KEY_DOWN -> book.move(0, 1);
            case InputConstants.KEY_PAGEUP -> turn(-1);
            case InputConstants.KEY_PAGEDOWN -> turn(1);
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> {
                Element selected = book.table.selected();
                if (book.onPage() || selected == null) {
                    return false;
                }
                book.open(selected);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void turn(int steps) {
        if (book.onPage()) {
            book.turn(steps);
        }
    }

    /** The usual keys of recipe viewers for the item below the mouse. */
    private boolean openRecipes(int key) {
        if (key != InputConstants.KEY_R && key != InputConstants.KEY_U || !book.onPage()) {
            return false;
        }
        double mouseX = minecraft.mouseHandler.xpos() * width / minecraft.getWindow().getScreenWidth();
        double mouseY = minecraft.mouseHandler.ypos() * height / minecraft.getWindow().getScreenHeight();
        HitList.Area area = book.areaAt(mouseX, mouseY);
        if (area == null || area.exhibit() == null) {
            return false;
        }
        area.exhibit().open(key == InputConstants.KEY_U);
        return true;
    }

    /** Typing on the table starts a search. */
    @Override
    public boolean charTyped(char typed, int modifiers) {
        if (!book.onPage() && !search.isFocused() && SharedConstants.isAllowedChatCharacter(typed) && typed != ' ') {
            focus();
        }
        return super.charTyped(typed, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
