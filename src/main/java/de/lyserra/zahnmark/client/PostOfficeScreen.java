package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.network.DeviceViewPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class PostOfficeScreen extends DeviceScreen {
    public PostOfficeScreen(DeviceViewPayload view) {
        super(view, Component.translatable("block.zahnmark.post_office"), 200, 100);
    }

    @Override
    protected void init() {
        super.init();
        if (data.getInt("waiting") > 0) {
            button(Component.translatable("zahnmark.post.collect"), 10, 56, 180, () -> request("collect"));
        }
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        label(graphics, Component.translatable("zahnmark.post.office_hint").getString(), 10, 26, TEXT);
        int waiting = data.getInt("waiting");
        label(graphics, Component.translatable(waiting < 0 ? "zahnmark.post.use_mailbox"
                : waiting == 0 ? "zahnmark.post.no_mail" : "zahnmark.post.waiting", waiting).getString(), 10, 42, 0x606060);
        String key = data.getString("message");
        if (!key.isEmpty()) {
            centered(graphics, Component.translatable(key), 82, 0x8A3A14);
        }
    }
}
