package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class CoinSlotScreen extends DeviceScreen {
    private EditBox price;
    private EditBox seconds;
    private EditBox iban;

    public CoinSlotScreen(DeviceViewPayload view) {
        super(view, Component.translatable("block.zahnmark.coin_slot"), 200, 124);
    }

    @Override
    protected void init() {
        super.init();
        price = box(10, 24, 110, 24, Component.translatable("zahnmark.bank.amount_hint"));
        if (data.getLong("price") > 0) {
            price.setValue(Money.format(data.getLong("price")));
        }
        seconds = box(150, 24, 40, 3, Component.translatable("zahnmark.coin_slot.seconds"));
        seconds.setValue(Integer.toString(data.getInt("seconds")));
        seconds.setFilter(text -> text.chars().allMatch(Character::isDigit));
        iban = box(10, 48, 180, 16, Component.translatable("zahnmark.bank.iban_hint"));
        iban.setValue(data.getString("iban"));
        button(Component.translatable("zahnmark.coin_slot.save"), 10, 72, 180, () -> request("configure",
                price.getValue() + "\n" + iban.getValue(), seconds.getValue().isEmpty() ? 0 : Long.parseLong(seconds.getValue())));
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        label(graphics, "s", 126 + 16, 28, TEXT);
        String key = data.getString("message");
        if (!key.isEmpty()) {
            centered(graphics, Component.translatable(key), 100, 0x8A3A14);
        }
    }
}
