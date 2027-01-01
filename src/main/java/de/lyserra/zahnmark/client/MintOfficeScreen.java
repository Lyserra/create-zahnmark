package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class MintOfficeScreen extends DeviceScreen {
    private EditBox amount;

    public MintOfficeScreen(DeviceViewPayload view) {
        super(view, Component.translatable("block.zahnmark.mint_office"), 200, 132);
    }

    @Override
    protected void init() {
        super.init();
        if (!data.getBoolean("official")) {
            return;
        }
        amount = box(10, 78, 110, 24, Component.translatable("zahnmark.bank.amount_hint"));
        button(Component.translatable("zahnmark.mint_office.withdraw"), 124, 78, 66, () -> request("withdraw_cover", amount.getValue(), 0));
        button(Component.literal("-"), 124, 104, 20, () -> request("tax", "", data.getInt("tax") - 5));
        button(Component.literal("+"), 170, 104, 20, () -> request("tax", "", data.getInt("tax") + 5));
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!data.contains("city")) {
            centered(graphics, Component.translatable("zahnmark.mint_office.no_seal"), 50, 0xA02A2A);
            return;
        }
        centered(graphics, Component.translatable("zahnmark.seal_stamp.city", data.getString("city")), 22, 0x8A6A14);
        label(graphics, Component.translatable("zahnmark.mint_office.cover").getString(), 10, 40, TEXT);
        labelRight(graphics, Money.format(data.getLong("cover")), 190, 40, TEXT);
        label(graphics, Component.translatable("zahnmark.mint_office.backing").getString(), 10, 52, TEXT);
        labelRight(graphics, Money.format(data.getLong("backing")), 190, 52, TEXT);
        if (!data.getString("iban").isEmpty()) {
            label(graphics, data.getString("iban"), 10, 64, 0x606060);
        }
        label(graphics, Component.translatable("zahnmark.mint_office.tax").getString(), 10, 108, TEXT);
        int tax = data.getInt("tax");
        label(graphics, tax / 10 + "," + tax % 10 + " %", 100, 108, TEXT);
    }
}
