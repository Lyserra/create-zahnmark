package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class PostOfficeScreen extends DeviceScreen {
    public PostOfficeScreen(DeviceViewPayload view) {
        super(view, Component.translatable("block.zahnmark.post_office"), 200, 120);
    }

    @Override
    protected void init() {
        super.init();
        button(Component.translatable("zahnmark.post.buy", 1), 10, 40, 88, () -> request("buy", "", 1));
        button(Component.translatable("zahnmark.post.buy", 8), 102, 40, 88, () -> request("buy", "", 8));
        if (data.getInt("waiting") > 0) {
            button(Component.translatable("zahnmark.post.collect"), 10, 76, 180, () -> request("collect"));
        }
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        label(graphics, Component.translatable("zahnmark.post.stamp_price", Money.format(data.getLong("price"))).getString(), 10, 26, TEXT);
        int waiting = data.getInt("waiting");
        label(graphics, Component.translatable(waiting < 0 ? "zahnmark.post.use_mailbox"
                : waiting == 0 ? "zahnmark.post.no_mail" : "zahnmark.post.waiting", waiting).getString(), 10, 64, 0x606060);
        String key = data.getString("message");
        if (!key.isEmpty()) {
            centered(graphics, Component.translatable(key), 100, 0x8A3A14);
        }
    }
}
