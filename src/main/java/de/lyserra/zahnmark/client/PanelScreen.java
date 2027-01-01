package de.lyserra.zahnmark.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** A plain grey panel in the middle of the screen for dialogs that hold no items. */
public abstract class PanelScreen extends Screen {
    protected static final int TEXT = 0x404040;
    protected final int panelWidth;
    protected final int panelHeight;
    protected int left;
    protected int top;

    protected PanelScreen(Component title, int panelWidth, int panelHeight) {
        super(title);
        this.panelWidth = panelWidth;
        this.panelHeight = panelHeight;
    }

    @Override
    protected void init() {
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
    }

    protected Button button(Component label, int x, int y, int buttonWidth, Runnable action) {
        return addRenderableWidget(Button.builder(label, pressed -> action.run())
                .bounds(left + x, top + y, buttonWidth, 16).build());
    }

    protected EditBox box(int x, int y, int boxWidth, int maxLength, Component hint) {
        EditBox box = new EditBox(font, left + x, top + y, boxWidth, 16, hint);
        box.setMaxLength(maxLength);
        box.setHint(hint.copy().withStyle(ChatFormatting.DARK_GRAY));
        return addRenderableWidget(box);
    }

    protected void centered(GuiGraphics graphics, Component text, int y, int colour) {
        graphics.drawString(font, text, left + (panelWidth - font.width(text)) / 2, top + y, colour, false);
    }

    protected void label(GuiGraphics graphics, String text, int x, int y, int colour) {
        graphics.drawString(font, text, left + x, top + y, colour, false);
    }

    protected void labelRight(GuiGraphics graphics, String text, int right, int y, int colour) {
        graphics.drawString(font, text, left + right - font.width(text), top + y, colour, false);
    }

    protected abstract void renderContent(GuiGraphics graphics, int mouseX, int mouseY);

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left - 1, top - 1, left + panelWidth + 1, top + panelHeight + 1, 0xFF000000);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xFFC6C6C6);
        graphics.fill(left, top, left + panelWidth, top + 2, 0xFFFFFFFF);
        graphics.fill(left, top, left + 2, top + panelHeight, 0xFFFFFFFF);
        graphics.fill(left, top + panelHeight - 2, left + panelWidth, top + panelHeight, 0xFF555555);
        graphics.fill(left + panelWidth - 2, top, left + panelWidth, top + panelHeight, 0xFF555555);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        centered(graphics, title, 6, TEXT);
        renderContent(graphics, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key != GLFW.GLFW_KEY_ESCAPE && getFocused() instanceof EditBox box && box.canConsumeInput()) {
            box.keyPressed(key, scanCode, modifiers);
            return true;
        }
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
