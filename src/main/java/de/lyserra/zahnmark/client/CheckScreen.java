package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Presenting a check at a bank counter. */
public class CheckScreen extends DeviceScreen {
    private EditBox iban;

    public CheckScreen(DeviceViewPayload view) {
        super(view, Component.translatable("item.zahnmark.check"), 200, 140);
    }

    @Override
    protected void init() {
        super.init();
        if (!data.getBoolean("open")) {
            return;
        }
        iban = box(10, 80, 180, 16, Component.translatable("zahnmark.bank.iban_hint"));
        button(Component.translatable("zahnmark.check.to_account"), 10, 100, 88, () -> request("redeem_account", iban.getValue(), 0));
        button(Component.translatable("zahnmark.check.to_cash"), 102, 100, 88, () -> request("redeem_cash"));
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        if (data.contains("number")) {
            label(graphics, Component.translatable("zahnmark.check.number", data.getLong("number")).getString(), 10, 22, 0x606060);
            labelRight(graphics, Money.format(data.getLong("amount")), 190, 22, 0x8A6A14);
            label(graphics, Component.translatable("zahnmark.check.from", data.getString("issuer"), data.getString("iban")).getString(),
                    10, 36, TEXT);
            String payee = data.getString("payee");
            label(graphics, (payee.isEmpty() ? Component.translatable("zahnmark.check.bearer")
                    : Component.translatable("zahnmark.check.payee", payee)).getString(), 10, 48, TEXT);
            label(graphics, data.getString("note"), 10, 60, 0x606060);
        }
        String key = data.getString("message");
        if (!key.isEmpty()) {
            centered(graphics, Component.translatable(key), 124, 0x8A3A14);
        }
    }
}
