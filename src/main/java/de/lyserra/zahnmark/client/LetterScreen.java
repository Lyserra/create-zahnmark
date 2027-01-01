package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.network.DeviceViewPayload;
import de.lyserra.zahnmark.post.LetterItem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Writing a letter, or reading one. */
public class LetterScreen extends HeldScreen {
    private final boolean writing;
    private MultiLineEditBox body;
    private EditBox recipient;
    private String draft = "";
    private String draftRecipient = "";

    public LetterScreen(DeviceViewPayload view, boolean writing) {
        super(view, Component.translatable(writing ? "item.zahnmark.letter_paper" : "item.zahnmark.opened_letter"), 220, 170);
        this.writing = writing;
    }

    public boolean writing() {
        return writing;
    }

    @Override
    protected void init() {
        super.init();
        if (!writing) {
            return;
        }
        if (body != null) {
            draft = body.getValue();
            draftRecipient = recipient.getValue();
        }
        body = addRenderableWidget(new MultiLineEditBox(font, left + 10, top + 22, 200, 90,
                Component.translatable("zahnmark.post.text_hint"), Component.empty()));
        body.setCharacterLimit(LetterItem.MAX_TEXT);
        body.setValue(draft.isEmpty() ? data.getString("text") : draft);
        recipient = box(10, 118, 110, 16, Component.translatable("zahnmark.post.recipient_hint"));
        recipient.setValue(draftRecipient);
        button(Component.translatable("zahnmark.post.seal"), 124, 118, 86, () -> request("seal", body.getValue(), recipient.getValue(), 0));
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (writing && body.isFocused() && key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            body.keyPressed(key, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!writing) {
            label(graphics, Component.translatable("zahnmark.post.from_to", data.getString("sender"),
                    data.getString("recipient")).getString(), 10, 22, 0x606060);
            int y = 38;
            for (FormattedCharSequence line : font.split(Component.literal(data.getString("text")), 200)) {
                graphics.drawString(font, line, left + 10, top + y, TEXT, false);
                y += 10;
            }
        }
        message(graphics, 146);
    }
}
