package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.network.DeviceViewPayload;
import de.lyserra.zahnmark.post.MailTier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Posting a letter or parcel: shows postage and delivery time of each service before anything is sent. */
public class MailScreen extends DeviceScreen {
    private EditBox recipient;

    public MailScreen(DeviceViewPayload view) {
        super(view, Component.translatable("zahnmark.post.send_title"), 220, 150);
    }

    @Override
    protected void init() {
        super.init();
        if (!data.contains("mail")) {
            return;
        }
        if (!data.getBoolean("addressed")) {
            String typed = recipient == null ? "" : recipient.getValue();
            recipient = box(10, 36, 200, 16, Component.translatable("zahnmark.post.recipient_hint"));
            recipient.setValue(typed);
        }
        for (MailTier tier : MailTier.values()) {
            button(Component.translatable("zahnmark.post.tier." + tier.name().toLowerCase(java.util.Locale.ROOT)),
                    10, 60 + tier.ordinal() * 20, 70, () -> request("send", recipient == null ? "" : recipient.getValue(), tier.ordinal()));
        }
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        if (data.contains("mail")) {
            label(graphics, data.getString("mail"), 10, 22, TEXT);
            if (data.getBoolean("addressed")) {
                label(graphics, Component.translatable("zahnmark.post.to", data.getString("recipient")).getString(), 10, 40, 0x606060);
            }
            for (MailTier tier : MailTier.values()) {
                int seconds = data.getInt("seconds" + tier.ordinal());
                label(graphics, Component.translatable("zahnmark.post.cost", data.getInt("stamps" + tier.ordinal()),
                        seconds == 0 ? Component.translatable("zahnmark.post.instant")
                                : Component.translatable("zahnmark.post.minutes", seconds / 60)).getString(),
                        86, 64 + tier.ordinal() * 20, TEXT);
            }
            labelRight(graphics, Component.translatable("zahnmark.post.owned", data.getInt("owned")).getString(), 210, 22, 0x606060);
        }
        String key = data.getString("message");
        if (!key.isEmpty()) {
            centered(graphics, Component.translatable(key), 128, 0x8A3A14);
        }
    }
}
