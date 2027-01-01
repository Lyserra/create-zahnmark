package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.network.SafeCodePayload;
import de.lyserra.zahnmark.network.SafePromptPayload;
import de.lyserra.zahnmark.safe.SafeCode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public class SafeCodeScreen extends PanelScreen {
    private final SafePromptPayload prompt;
    private EditBox code;

    public SafeCodeScreen(SafePromptPayload prompt) {
        super(Component.translatable(prompt.setup() ? "zahnmark.safe.set_code" : "zahnmark.safe.enter_code"), 140, 70);
        this.prompt = prompt;
    }

    @Override
    protected void init() {
        super.init();
        code = box(30, 22, 80, SafeCode.MAX_LENGTH, Component.translatable("zahnmark.safe.code_hint"));
        code.setFilter(value -> value.chars().allMatch(c -> c >= '0' && c <= '9'));
        code.setFormatter((value, position) -> Component.literal("*".repeat(value.length())).getVisualOrderText());
        button(Component.translatable("gui.ok"), 30, 44, 80, this::submit);
        setInitialFocus(code);
    }

    private void submit() {
        if (SafeCode.isValid(code.getValue())) {
            PacketDistributor.sendToServer(new SafeCodePayload(prompt.pos(), code.getValue(), prompt.setup()));
            onClose();
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            submit();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
    }
}
