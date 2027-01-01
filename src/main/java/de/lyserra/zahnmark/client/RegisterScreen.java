package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.bank.Iban;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.bank.Result;
import de.lyserra.zahnmark.commerce.Position;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.network.RegisterActionPayload;
import de.lyserra.zahnmark.network.RegisterActionPayload.Action;
import de.lyserra.zahnmark.network.RegisterStatePayload;
import java.util.OptionalLong;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class RegisterScreen extends PanelScreen {
    private static final int LIST_TOP = 62;
    private RegisterStatePayload state;
    private String localMessage = "";
    private EditBox iban;
    private EditBox label;
    private EditBox amount;
    private EditBox pin;

    public RegisterScreen(RegisterStatePayload state) {
        super(Component.translatable("block.zahnmark.cash_register"), 200, 200);
        this.state = state;
    }

    public BlockPos pos() {
        return state.pos();
    }

    public void update(RegisterStatePayload newState) {
        boolean roleChanged = newState.seller() != state.seller();
        state = newState;
        localMessage = "";
        if (roleChanged) {
            rebuildWidgets();
        }
    }

    private static Component text(String key) {
        return Component.translatable("zahnmark.register." + key);
    }

    private void send(Action action, String value, long number) {
        PacketDistributor.sendToServer(new RegisterActionPayload(state.pos(), action, value.strip(), number));
    }

    @Override
    protected void init() {
        super.init();
        if (state.seller()) {
            iban = box(8, 20, 120, 16, Component.translatable("zahnmark.register.iban_hint"));
            iban.setValue(Iban.format(state.iban()));
            button(text("link"), 132, 20, 60, () -> send(Action.LINK, iban.getValue(), 0));
            label = box(8, 40, 90, Position.MAX_LABEL_LENGTH, text("label_hint"));
            amount = box(102, 40, 60, 24, Component.translatable("zahnmark.bank.amount_hint"));
            button(Component.literal("+"), 166, 40, 26, () -> {
                OptionalLong value = Money.parse(amount.getValue());
                if (value.isEmpty() || label.getValue().isBlank()) {
                    localMessage = Result.INVALID_AMOUNT.translationKey();
                    return;
                }
                send(Action.ADD, label.getValue(), value.getAsLong());
                label.setValue("");
                amount.setValue("");
            });
            button(text("clear"), 8, 176, 184, () -> send(Action.CLEAR, "", 0));
        } else {
            button(text("pay_cash"), 8, 156, 184, () -> send(Action.PAY_CASH, "", Position.total(state.positions())));
            pin = box(8, 176, 40, Ledger.PIN_LENGTH, Component.translatable("zahnmark.bank.pin_hint"));
            pin.setFilter(value -> value.chars().allMatch(c -> c >= '0' && c <= '9'));
            button(text("pay_card"), 52, 176, 140, () -> {
                send(Action.PAY_CARD, pin.getValue(), Position.total(state.positions()));
                pin.setValue("");
            });
        }
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!state.seller()) {
            centered(graphics, state.iban().isEmpty() ? text("not_linked")
                    : Component.literal(state.shop() + "  " + Iban.format(state.iban())), 24, 0x707070);
        }
        int y = state.seller() ? LIST_TOP : 40;
        long total = 0;
        for (Position position : state.positions()) {
            label(graphics, position.label(), 10, y, TEXT);
            labelRight(graphics, Money.format(position.amount()), 190, y, TEXT);
            total += position.amount();
            y += 10;
        }
        graphics.fill(left + 8, top + y + 1, left + 192, top + y + 2, 0xFF555555);
        label(graphics, text("total").getString(), 10, y + 5, TEXT);
        labelRight(graphics, Money.format(total), 190, y + 5, 0x206020);
        String key = localMessage.isEmpty() ? state.messageKey() : localMessage;
        if (!key.isEmpty()) {
            centered(graphics, Component.translatable(key), y + 18,
                    key.equals(Result.OK.translationKey()) ? 0x206020 : 0xA02020);
        }
    }
}
