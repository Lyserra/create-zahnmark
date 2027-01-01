package de.lyserra.zahnmark.commerce;

import de.lyserra.zahnmark.bank.Account;
import de.lyserra.zahnmark.bank.Bank;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.bank.Result;
import de.lyserra.zahnmark.bank.Throttle;
import de.lyserra.zahnmark.bank.Transaction;
import de.lyserra.zahnmark.network.InvoiceViewPayload;
import de.lyserra.zahnmark.network.PayInvoicePayload;
import de.lyserra.zahnmark.network.SignInvoicePayload;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public final class InvoiceActions {
    public static final int MAX_DUE_DAYS = 365;
    private static final int MAX_ACCOUNTS_SHOWN = 64;

    private InvoiceActions() {
    }

    public static void sign(SignInvoicePayload request, ServerPlayer player) {
        ItemStack form = player.getItemInHand(request.hand());
        if (!player.isAlive() || !Throttle.allow(player) || !form.is(ZmItems.INVOICE_FORM.get())) {
            return;
        }
        Result result = trySign(request, player, form);
        if (!result.ok()) {
            player.displayClientMessage(Component.translatable(result.translationKey()), true);
        }
    }

    private static Result trySign(SignInvoicePayload request, ServerPlayer player, ItemStack form) {
        List<Position> positions = request.positions().stream().map(Position::cleaned).toList();
        String recipient = Ledger.clean(request.recipient());
        if (recipient.isEmpty() || positions.isEmpty() || positions.size() > Position.MAX_POSITIONS
                || !positions.stream().allMatch(Position::valid)
                || request.dueDays() < 0 || request.dueDays() > MAX_DUE_DAYS) {
            return Result.INVALID_AMOUNT;
        }
        long total;
        try {
            total = Position.total(positions);
        } catch (ArithmeticException e) {
            return Result.INVALID_AMOUNT;
        }
        Account account = Bank.get(player.server).find(request.iban()).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (!account.canCollect(player.getUUID())) {
            return Result.NO_ACCESS;
        }
        long now = System.currentTimeMillis();
        UUID id = new UUID(Bank.random().nextLong(), Bank.random().nextLong());
        InvoiceRegistry.get(player.server).sign(id, account.iban(), total);
        ItemStack invoice = new ItemStack(ZmItems.INVOICE.get());
        invoice.set(ZmDataComponents.INVOICE, new InvoiceData(id, player.getGameProfile().getName(),
                recipient, account.iban(), List.copyOf(positions), now,
                now + TimeUnit.DAYS.toMillis(request.dueDays()), false));
        form.shrink(1);
        player.getInventory().placeItemBackInInventory(invoice);
        return Result.OK;
    }

    /** A copy only counts if it says what was signed, so nobody pays more than the paper in their hand shows. */
    private static boolean matches(InvoiceRegistry.Entry entry, InvoiceData invoice) {
        return entry != null && entry.iban().equals(invoice.iban()) && entry.total() == Position.total(invoice.positions());
    }

    public static void pay(PayInvoicePayload request, ServerPlayer player) {
        ItemStack stack = player.getItemInHand(request.hand());
        InvoiceData invoice = stack.get(ZmDataComponents.INVOICE);
        if (!player.isAlive() || !Throttle.allow(player) || invoice == null) {
            return;
        }
        InvoiceRegistry registry = InvoiceRegistry.get(player.server);
        InvoiceRegistry.Entry entry = registry.find(invoice.id());
        Result result;
        if (!matches(entry, invoice)) {
            result = Result.NO_ACCOUNT;
        } else if (entry.paid()) {
            result = Result.ALREADY_PAID;
        } else {
            result = Bank.get(player.server).transfer(request.iban(), entry.iban(), player.getUUID(),
                    player.getGameProfile().getName(), entry.total(), invoice.recipient(), Transaction.Type.INVOICE,
                    System.currentTimeMillis());
            if (result.ok()) {
                registry.markPaid(invoice.id());
            }
        }
        show(player, request.hand(), result.translationKey());
    }

    /** Sends the invoice as the bank knows it, so a stale or forged copy cannot claim to be paid or unpaid. */
    public static void show(ServerPlayer player, InteractionHand hand, String messageKey) {
        ItemStack stack = player.getItemInHand(hand);
        InvoiceData invoice = stack.get(ZmDataComponents.INVOICE);
        if (invoice == null) {
            return;
        }
        InvoiceRegistry.Entry entry = InvoiceRegistry.get(player.server).find(invoice.id());
        boolean paid = entry != null && entry.paid();
        if (paid != invoice.paid()) {
            invoice = invoice.withPaid(paid);
            stack.set(ZmDataComponents.INVOICE, invoice);
        }
        Ledger ledger = Bank.get(player.server);
        List<InvoiceViewPayload.Option> accounts = ledger.accountsOf(player.getUUID()).stream()
                .limit(MAX_ACCOUNTS_SHOWN)
                .map(account -> new InvoiceViewPayload.Option(account.iban(), account.name(), account.balance()))
                .toList();
        PacketDistributor.sendToPlayer(player, new InvoiceViewPayload(hand, invoice, matches(entry, invoice), accounts, messageKey));
    }
}
