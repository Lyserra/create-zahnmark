package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.network.RegisterStatePayload;
import net.minecraft.client.Minecraft;

/** Entry points for server messages that open or update screens. Only ever called on the client. */
public final class ClientHooks {
    private ClientHooks() {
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
