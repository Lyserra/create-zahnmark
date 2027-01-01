package de.lyserra.zahnmark.gametest;

import com.mojang.authlib.GameProfile;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.bank.Bank;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.bank.Result;
import de.lyserra.zahnmark.check.CheckActions;
import de.lyserra.zahnmark.check.CheckData;
import de.lyserra.zahnmark.check.CheckbookData;
import de.lyserra.zahnmark.colony.CityAccounts;
import de.lyserra.zahnmark.commerce.InvoiceData;
import de.lyserra.zahnmark.commerce.InvoiceRegistry;
import de.lyserra.zahnmark.config.ZmConfig;
import de.lyserra.zahnmark.currency.Denomination;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Zahnmark.ID)
@PrefixGameTestTemplate(false)
public final class CheckTests {
    private static ServerPlayer player(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.getInventory().clearContent();
        return player;
    }

    private static ItemStack find(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).has(ZmDataComponents.CHECK)) {
                return player.getInventory().getItem(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    @GameTest(template = "empty")
    public static void checksPayOnceAndBounceWhenUncovered(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        Ledger ledger = Bank.get(server);
        ServerPlayer issuer = player(helper, "zm_issuer");
        ServerPlayer payee = player(helper, "zm_payee");
        ServerPlayer thief = player(helper, "zm_thief");
        String from = ledger.open(issuer.getUUID(), "zm_issuer", "Giro", 3, Bank.random()).account().iban();
        String to = ledger.open(payee.getUUID(), "zm_payee", "Giro", 3, Bank.random()).account().iban();
        ledger.credit(from, "test", 500, "", de.lyserra.zahnmark.bank.Transaction.Type.DEPOSIT, 0);
        MintRegistry.Mint city = MintRegistry.get(server).found(UUID.randomUUID(), "Scheckstadt").orElseThrow();
        String treasury = CityAccounts.ensure(server, city).orElseThrow().iban();
        helper.assertTrue(CityAccounts.ensure(server, city).orElseThrow().iban().equals(treasury), "a city has one account");
        helper.assertTrue(ledger.close(treasury, city.owner()) == Result.NO_ACCESS, "which cannot be closed");

        issuer.getInventory().add(new ItemStack(ZmItems.CHECKBOOK.get()));
        helper.assertTrue(CheckActions.issueBook(ledger, thief, from) == Result.NO_ACCESS, "no checkbook for a stranger's account");
        helper.assertTrue(CheckActions.issueBook(ledger, issuer, from).ok(), "the bank binds a blank checkbook");
        ItemStack book = issuer.getInventory().getItem(0);
        helper.assertTrue(book.get(ZmDataComponents.CHECKBOOK).leaves() == CheckbookData.LEAVES, "ten leaves");
        helper.assertTrue(CheckActions.write(thief, book, "100", Optional.empty(), "", ItemStack.EMPTY) == Result.NO_ACCESS,
                "a stolen checkbook signs nothing");
        helper.assertTrue(CheckActions.write(issuer, book, "0", Optional.empty(), "", ItemStack.EMPTY) == Result.INVALID_AMOUNT, "no empty checks");

        helper.assertTrue(CheckActions.write(issuer, book, "300", Optional.of(payee.getGameProfile()), "Miete", ItemStack.EMPTY) == Result.CHECK_ISSUED,
                "a check is written");
        ItemStack check = find(issuer);
        helper.assertTrue(book.get(ZmDataComponents.CHECKBOOK).leaves() == CheckbookData.LEAVES - 1, "one leaf is gone");
        helper.assertTrue(CheckActions.redeem(thief, check, "", Optional.empty()) == Result.CHECK_NOT_YOURS, "only the payee redeems it");
        CheckData honest = check.get(ZmDataComponents.CHECK);
        ItemStack copy = check.copy();
        check.set(ZmDataComponents.CHECK, new CheckData(honest.id(), honest.number(), honest.iban(), honest.issuer(), "",
                9_000, "", false));
        helper.assertTrue(CheckActions.redeem(payee, check, to, Optional.empty()) == Result.CHECK_REDEEMED
                && ledger.find(to).orElseThrow().balance() == 300 && ledger.find(from).orElseThrow().balance() == 200,
                "the signed sum is paid, whatever the paper says");
        helper.assertTrue(check.isEmpty() && CheckActions.redeem(payee, copy, "", Optional.empty()) == Result.CHECK_INVALID,
                "a check pays once, copies are worthless");

        InvoiceRegistry invoices = InvoiceRegistry.get(server);
        UUID invoiceId = UUID.randomUUID();
        invoices.sign(invoiceId, to, 150);
        ItemStack invoice = new ItemStack(ZmItems.INVOICE.get());
        invoice.set(ZmDataComponents.INVOICE, new InvoiceData(invoiceId, "zm_payee", "zm_issuer", to, List.of(), 0, 0, false));
        helper.assertTrue(CheckActions.write(issuer, book, "1", Optional.empty(), "", invoice) == Result.CHECK_ISSUED, "a check for an invoice");
        ItemStack forInvoice = find(issuer);
        helper.assertTrue(forInvoice.get(ZmDataComponents.CHECK).amount() == 150 && !invoices.find(invoiceId).paid(),
                "it is made out for the invoice, which stays open");
        helper.assertTrue(CheckActions.redeem(issuer, forInvoice, "", Optional.empty()) == Result.CHECK_REDEEMED
                && invoices.find(invoiceId).paid() && ledger.find(to).orElseThrow().balance() == 450
                && issuer.getInventory().countItem(ZmItems.COINS.get(Denomination.TALER).get()) == 0,
                "whoever presents it, the money goes to the invoice's account");
        String third = ledger.open(thief.getUUID(), "zm_thief", "Giro", 3, Bank.random()).account().iban();
        ledger.addMember(from, issuer.getUUID(), thief.getUUID(), "zm_thief");
        thief.getInventory().add(new ItemStack(ZmItems.CHECKBOOK.get()));
        CheckActions.issueBook(ledger, thief, from);
        ItemStack thiefBook = thief.getInventory().getItem(0);
        helper.assertTrue(thiefBook.has(ZmDataComponents.CHECKBOOK)
                && CheckActions.write(thief, thiefBook, "20", Optional.empty(), "", ItemStack.EMPTY) == Result.CHECK_ISSUED,
                "a member signs for a shared account");
        ledger.removeMember(from, issuer.getUUID(), thief.getUUID());
        helper.assertTrue(CheckActions.redeem(thief, find(thief), third, Optional.empty()) == Result.CHECK_INVALID
                && ledger.find(from).orElseThrow().balance() == 50, "checks of a removed member are void");
        thief.getInventory().clearContent();

        helper.assertTrue(CheckActions.write(issuer, book, "400", Optional.empty(), "", ItemStack.EMPTY) == Result.CHECK_ISSUED, "an uncovered check");
        ItemStack bad = find(issuer);
        long fee = ZmConfig.CHECK_BOUNCE_FEE.get();
        helper.assertTrue(CheckActions.redeem(payee, bad, to, Optional.of(city.id())) == Result.CHECK_BOUNCED
                && bad.get(ZmDataComponents.CHECK).bounced(), "it bounces and is stamped");
        helper.assertTrue(ledger.find(from).orElseThrow().balance() == 50 - fee
                && ledger.find(treasury).orElseThrow().balance() == fee, "the issuer pays the fee to the city");
        ledger.credit(from, "test", 1_000, "", de.lyserra.zahnmark.bank.Transaction.Type.DEPOSIT, 0);
        helper.assertTrue(CheckActions.redeem(payee, bad, to, Optional.of(city.id())) == Result.CHECK_BOUNCED
                && ledger.find(treasury).orElseThrow().balance() == fee, "a bounced check stays worthless and costs no second fee");
        helper.succeed();
    }
}
