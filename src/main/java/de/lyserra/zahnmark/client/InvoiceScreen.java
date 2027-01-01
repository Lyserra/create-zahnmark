package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.bank.Iban;
import de.lyserra.zahnmark.bank.Result;
import de.lyserra.zahnmark.commerce.InvoiceData;
import de.lyserra.zahnmark.commerce.Position;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.network.InvoiceViewPayload;
import de.lyserra.zahnmark.network.PayInvoicePayload;
import java.text.DateFormat;
import java.util.Date;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class InvoiceScreen extends PanelScreen {
    private InvoiceViewPayload view;
    private int selected;
    private Button payButton;

    public InvoiceScreen(InvoiceViewPayload view) {
        super(Component.translatable("item.zahnmark.invoice"), 200, 214);
        this.view = view;
    }

    public void update(InvoiceViewPayload newView) {
        view = newView;
    }

    private static Component text(String key) {
        return Component.translatable("zahnmark.invoice." + key);
    }

    private InvoiceViewPayload.Option account() {
        if (view.accounts().isEmpty()) {
            return null;
        }
        selected = Math.floorMod(selected, view.accounts().size());
        return view.accounts().get(selected);
    }

    @Override
    protected void init() {
        super.init();
        button(Component.literal("<"), 8, 170, 14, () -> selected--);
        button(Component.literal(">"), 178, 170, 14, () -> selected++);
        payButton = button(text("pay"), 8, 190, 184, () -> {
            InvoiceViewPayload.Option account = account();
            if (account != null) {
                PacketDistributor.sendToServer(new PayInvoicePayload(view.hand(), account.iban()));
            }
        });
    }

    private static String date(long time) {
        return DateFormat.getDateInstance(DateFormat.SHORT).format(new Date(time));
    }

    @Override
    protected void renderContent(GuiGraphics graphics, int mouseX, int mouseY) {
        InvoiceData invoice = view.invoice();
        label(graphics, text("from").getString() + " " + invoice.issuer(), 10, 20, TEXT);
        label(graphics, text("to").getString() + " " + invoice.recipient(), 10, 30, TEXT);
        label(graphics, Iban.format(invoice.iban()), 10, 40, 0x707070);
        labelRight(graphics, date(invoice.issuedAt()), 190, 20, 0x707070);
        labelRight(graphics, text("due").getString() + " " + date(invoice.dueAt()), 190, 40,
                !invoice.paid() && System.currentTimeMillis() > invoice.dueAt() ? 0xA02020 : 0x707070);
        int y = 56;
        for (Position position : invoice.positions()) {
            label(graphics, position.label(), 10, y, TEXT);
            labelRight(graphics, Money.format(position.amount()), 190, y, TEXT);
            y += 10;
        }
        graphics.fill(left + 8, top + y + 1, left + 192, top + y + 2, 0xFF555555);
        label(graphics, Component.translatable("zahnmark.register.total").getString(), 10, y + 5, TEXT);
        labelRight(graphics, Money.format(Position.total(invoice.positions())), 190, y + 5, 0x206020);

        InvoiceViewPayload.Option account = account();
        payButton.active = view.known() && !invoice.paid() && account != null;
        Component status = !view.known() ? text("unknown") : invoice.paid() ? text("paid")
                : view.messageKey().isEmpty() || view.messageKey().equals(Result.OK.translationKey()) ? text("open")
                : Component.translatable(view.messageKey());
        centered(graphics, status, 156, invoice.paid() ? 0x206020 : 0xA02020);
        centered(graphics, account == null ? Component.translatable("zahnmark.bank.no_account")
                : Component.literal(account.name() + "  " + Money.format(account.balance())), 174, TEXT);
    }
}
