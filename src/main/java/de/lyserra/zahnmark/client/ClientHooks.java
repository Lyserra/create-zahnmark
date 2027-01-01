package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.network.RegisterStatePayload;
import de.lyserra.zahnmark.network.InvoiceViewPayload;
import de.lyserra.zahnmark.network.SafePromptPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

/** Entry points for server messages that open or update screens. Only ever called on the client. */
public final class ClientHooks {
    private ClientHooks() {
    }

    public static void invoiceEditor(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new InvoiceEditScreen(hand));
    }

    public static void invoiceView(InvoiceViewPayload view) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof InvoiceScreen screen) {
            screen.update(view);
        } else {
            minecraft.setScreen(new InvoiceScreen(view));
        }
    }

    public static void safePrompt(SafePromptPayload prompt) {
        Minecraft.getInstance().setScreen(new SafeCodeScreen(prompt));
    }

    public static void registerState(RegisterStatePayload state) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof RegisterScreen screen && screen.pos().equals(state.pos())) {
            screen.update(state);
        } else if (state.open()) {
            minecraft.setScreen(new RegisterScreen(state));
        }
    }
}
