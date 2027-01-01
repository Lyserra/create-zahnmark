package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.commerce.InvoiceActions;
import de.lyserra.zahnmark.commerce.InvoiceData;
import de.lyserra.zahnmark.commerce.Position;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.network.SignInvoicePayload;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

public class InvoiceEditScreen extends PanelScreen {
    private final InteractionHand hand;
    private final List<Position> positions = new ArrayList<>();
    private EditBox recipient;
    private EditBox iban;
    private EditBox dueDays;
    private EditBox label;
    private EditBox amount;
    private boolean invalid;

    public InvoiceEditScreen(InteractionHand hand) {
        super(Component.translatable("item.zahnmark.invoice_form"), 200, 214);
        this.hand = hand;
    }

    private static Component text(String key) {
        return Component.translatable("zahnmark.invoice." + key);
    }

    @Override
    protected void init() {
        super.init();
        recipient = box(8, 20, 184, InvoiceData.MAX_NAME_LENGTH, text("recipient_hint"));
        iban = box(8, 40, 130, 16, text("iban_hint"));
        dueDays = box(142, 40, 50, 3, text("due_hint"));
        dueDays.setFilter(value -> value.chars().allMatch(c -> c >= '0' && c <= '9'));
        label = box(8, 60, 90, Position.MAX_LABEL_LENGTH, Component.translatable("zahnmark.register.label_hint"));
        amount = box(102, 60, 60, 24, Component.translatable("zahnmark.bank.amount_hint"));
        button(Component.literal("+"), 166, 60, 26, () -> {
            OptionalLong value = Money.parse(amount.getValue());
            Position position = new Position(label.getValue().strip(), value.orElse(0));
            invalid = !position.valid() || positions.size() >= Position.MAX_POSITIONS;
            if (!invalid) {
                positions.add(position);
                label.setValue("");
                amount.setValue("");
            }
        });
        button(text("remove_last"), 8, 190, 90, () -> {
            if (!positions.isEmpty()) {
                positions.removeLast();
            }
        });
        button(text("sign"), 102, 190, 90, () -> {
            int days = dueDays.getValue().isEmpty() ? 0 : Integer.parseInt(dueDays.getValue());
            invalid = positions.isEmpty() || recipient.getValue().isBlank() || days > InvoiceActions.MAX_DUE_DAYS;
            if (!invalid) {
                PacketDistributor.sendToServer(new SignInvoicePayload(hand, recipient.getValue().strip(),
                        iban.getValue().strip(), days, List.copyOf(positions)));
                onClose();
            }
        });
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        int y = 82;
        long total = 0;
        for (Position position : positions) {
            label(graphics, position.label(), 10, y, TEXT);
            labelRight(graphics, Money.format(position.amount()), 190, y, TEXT);
            total += position.amount();
            y += 10;
        }
        graphics.fill(left + 8, top + y + 1, left + 192, top + y + 2, 0xFF555555);
        label(graphics, Component.translatable("zahnmark.register.total").getString(), 10, y + 5, TEXT);
        labelRight(graphics, Money.format(total), 190, y + 5, 0x206020);
        if (invalid) {
            centered(graphics, text("incomplete"), 178, 0xA02020);
        }
    }
}
