package de.lyserra.zahnmark.check;

import com.mojang.authlib.GameProfile;
import de.lyserra.zahnmark.bank.Account;
import de.lyserra.zahnmark.bank.Bank;
import de.lyserra.zahnmark.bank.BankActions;
import de.lyserra.zahnmark.bank.Iban;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.bank.Result;
import de.lyserra.zahnmark.bank.Transaction;
import de.lyserra.zahnmark.colony.CityAccounts;
import de.lyserra.zahnmark.commerce.InvoiceData;
import de.lyserra.zahnmark.commerce.InvoiceRegistry;
import de.lyserra.zahnmark.config.ZmConfig;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Writing and redeeming checks. */
public final class CheckActions {
    private CheckActions() {
    }

    /** Binds a blank checkbook from the player's inventory to an account they may use. */
    public static Result issueBook(Ledger ledger, ServerPlayer player, String iban) {
        Account account = ledger.find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (!account.canWithdraw(player.getUUID())) {
            return Result.NO_ACCESS;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ZmItems.CHECKBOOK.get()) && !stack.has(ZmDataComponents.CHECKBOOK)) {
                stack.shrink(1);
                ItemStack book = new ItemStack(ZmItems.CHECKBOOK.get());
                book.set(ZmDataComponents.CHECKBOOK, new CheckbookData(account.iban(), CheckbookData.LEAVES));
                player.getInventory().placeItemBackInInventory(book);
                return Result.OK;
            }
        }
        return Result.NO_CHECKBOOK;
    }

    /**
     * Tears a signed check out of the book. With an invoice given, the check is made out for exactly what the
     * bank knows that invoice to be worth, and redeeming it settles the invoice.
     */
    public static Result write(ServerPlayer player, ItemStack book, String amountText, Optional<GameProfile> payee,
                               String note, ItemStack invoiceStack) {
        CheckbookData data = book.get(ZmDataComponents.CHECKBOOK);
        if (data == null) {
            return Result.NO_CHECKBOOK;
        }
        CityAccounts.refresh(player.server);
        Ledger ledger = Bank.get(player.server);
        Account account = ledger.find(data.iban()).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (!account.canWithdraw(player.getUUID())) {
            return Result.NO_ACCESS;
        }
        Optional<UUID> invoice = Optional.empty();
        long amount;
        if (invoiceStack.isEmpty()) {
            OptionalLong parsed = Money.parse(amountText);
            amount = parsed.isPresent() ? parsed.getAsLong() : 0;
        } else {
            InvoiceData written = invoiceStack.get(ZmDataComponents.INVOICE);
            InvoiceRegistry.Entry entry = written == null ? null : InvoiceRegistry.get(player.server).find(written.id());
            if (entry == null || entry.paid()) {
                return Result.NO_INVOICE;
            }
            invoice = Optional.of(written.id());
            amount = entry.total();
        }
        if (amount <= 0 || amount > Money.MAX_PAYOUT) {
            return Result.INVALID_AMOUNT;
        }
        String cleanNote = Ledger.clean(note);
        cleanNote = cleanNote.length() > Ledger.MAX_NOTE_LENGTH ? cleanNote.substring(0, Ledger.MAX_NOTE_LENGTH) : cleanNote;
        UUID id = UUID.randomUUID();
        CheckRegistry.Entry entry = CheckRegistry.get(player.server).sign(id, account.iban(),
                player.getUUID(), amount, payee.map(GameProfile::getId), invoice);
        ItemStack check = new ItemStack(ZmItems.CHECK.get());
        check.set(ZmDataComponents.CHECK, new CheckData(id, entry.number(), account.iban(),
                player.getGameProfile().getName(), payee.map(GameProfile::getName).orElse(""), amount, cleanNote, false));
        if (data.leaves() <= 1) {
            book.shrink(1);
        } else {
            book.set(ZmDataComponents.CHECKBOOK, new CheckbookData(data.iban(), data.leaves() - 1));
        }
        player.getInventory().placeItemBackInInventory(check);
        return Result.CHECK_ISSUED;
    }

    /**
     * Pays a check out in cash, or into the account named. A check written for an invoice only ever pays
     * that invoice's account. A check that is not covered is stamped and can
     * never be presented again; its issuer pays a fee to the city the counter works for.
     */
    public static Result redeem(ServerPlayer player, ItemStack stack, String targetIban, Optional<UUID> city) {
        CheckData written = stack.get(ZmDataComponents.CHECK);
        CheckRegistry registry = CheckRegistry.get(player.server);
        CheckRegistry.Entry entry = written == null ? null : registry.find(written.id()).orElse(null);
        if (entry == null || entry.status() == CheckRegistry.Status.REDEEMED) {
            return Result.CHECK_INVALID;
        }
        if (entry.status() == CheckRegistry.Status.BOUNCED) {
            stack.set(ZmDataComponents.CHECK, written.asBounced());
            return Result.CHECK_BOUNCED;
        }
        String name = player.getGameProfile().getName();
        if (entry.payee().isPresent() && !entry.payee().get().equals(player.getUUID())) {
            return Result.CHECK_NOT_YOURS;
        }
        Ledger ledger = Bank.get(player.server);
        CityAccounts.refresh(player.server);
        boolean signerStillEntitled = ledger.find(entry.iban()).map(account -> account.canWithdraw(entry.signer())).orElse(true);
        if (!signerStillEntitled) {
            return Result.CHECK_INVALID;
        }
        InvoiceRegistry invoices = InvoiceRegistry.get(player.server);
        InvoiceRegistry.Entry invoice = entry.invoice().map(invoices::find).orElse(null);
        if (entry.invoice().isPresent() && (invoice == null || invoice.paid())) {
            return Result.CHECK_INVALID;
        }
        boolean cash = invoice == null && targetIban.isBlank();
        Account target = cash ? null : ledger.find(invoice == null ? targetIban : invoice.iban()).orElse(null);
        if (!cash && target == null) {
            return Result.NO_ACCOUNT;
        }
        if (!cash && target.iban().equals(Iban.normalize(entry.iban()))) {
            return Result.SAME_ACCOUNT;
        }
        if (!cash && !ledger.checkCredit(target.iban(), entry.amount()).ok()) {
            return Result.INVALID_AMOUNT;
        }
        long now = System.currentTimeMillis();
        String note = "#" + entry.number();
        Result paid = cash
                ? ledger.debit(entry.iban(), name, entry.amount(), note, Transaction.Type.CHECK, now)
                : ledger.collect(entry.iban(), target.iban(), name, entry.amount(), note, Transaction.Type.CHECK, now);
        if (!paid.ok()) {
            registry.settle(written.id(), CheckRegistry.Status.BOUNCED);
            stack.set(ZmDataComponents.CHECK, written.asBounced());
            chargeFee(player, ledger, entry, city, note, now);
            return Result.CHECK_BOUNCED;
        }
        registry.settle(written.id(), CheckRegistry.Status.REDEEMED);
        stack.shrink(1);
        entry.invoice().ifPresent(invoices::markPaid);
        if (cash) {
            BankActions.payOut(player, entry.amount());
        }
        return Result.CHECK_REDEEMED;
    }

    private static void chargeFee(ServerPlayer player, Ledger ledger, CheckRegistry.Entry entry, Optional<UUID> city,
                                  String note, long now) {
        Account issuer = ledger.find(entry.iban()).orElse(null);
        Account treasury = city.flatMap(id -> CityAccounts.find(player.server, id)).orElse(null);
        if (issuer == null || treasury == null || issuer == treasury) {
            return;
        }
        long fee = Math.min(ZmConfig.CHECK_BOUNCE_FEE.get(), issuer.balance());
        if (fee > 0) {
            ledger.collect(issuer.iban(), treasury.iban(), "", fee, note, Transaction.Type.FEE, now);
        }
    }
}
