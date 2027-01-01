package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.check.CheckData;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class CheckbookScreen extends HeldScreen {
    private EditBox amount;
    private EditBox payee;
    private EditBox note;
    private boolean attach;

    public CheckbookScreen(DeviceViewPayload view) {
        super(view, Component.translatable("item.zahnmark.checkbook"), 200, 140);
    }

    @Override
    protected void init() {
        super.init();
        if (data.getInt("leaves") <= 0) {
            return;
        }
        long invoice = data.getLong("invoice");
        attach &= invoice > 0;
        amount = box(10, 38, 180, 24, Component.translatable("zahnmark.bank.amount_hint"));
        amount.setEditable(!attach);
        if (attach) {
            amount.setValue(Money.format(invoice));
        }
        payee = box(10, 58, 180, CheckData.MAX_PAYEE, Component.translatable("zahnmark.check.payee_hint"));
        note = box(10, 78, 180, Ledger.MAX_NOTE_LENGTH, Component.translatable("zahnmark.bank.note_hint"));
        if (invoice > 0) {
            button(Component.translatable(attach ? "zahnmark.check.detach" : "zahnmark.check.attach"), 10, 100, 88, () -> {
                attach = !attach;
                rebuildWidgets();
            });
        }
        button(Component.translatable("zahnmark.check.sign"), 102, 100, 88,
                () -> request("sign", amount.getValue(), payee.getValue() + "\n" + note.getValue(), attach ? 1 : 0));
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        label(graphics, data.getString("iban"), 10, 22, 0x606060);
        labelRight(graphics, Component.translatable("zahnmark.checkbook.leaves", data.getInt("leaves")).getString(), 190, 22, TEXT);
        message(graphics, 124);
    }
}
