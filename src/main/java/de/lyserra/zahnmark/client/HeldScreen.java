package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.network.DeviceViewPayload;
import de.lyserra.zahnmark.network.HeldRequestPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** A dialog for an item in the player's hand. */
public abstract class HeldScreen extends DeviceScreen {
    protected HeldScreen(DeviceViewPayload view, Component title, int panelWidth, int panelHeight) {
        super(view, title, panelWidth, panelHeight);
    }

    protected void request(String action, String text, String extra, long number) {
        HeldRequestPayload.send(action, text, extra, number);
    }

    @Override
    protected void request(String action, String text, long number) {
        request(action, text, "", number);
    }

    /** Shows what the server answered to the last request. */
    protected void message(GuiGraphics graphics, int y) {
        String key = data.getString("message");
        if (!key.isEmpty()) {
            centered(graphics, Component.translatable(key), y, 0x8A3A14);
        }
    }
}
