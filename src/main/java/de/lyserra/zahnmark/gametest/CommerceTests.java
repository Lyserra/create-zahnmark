package de.lyserra.zahnmark.gametest;

import com.mojang.authlib.GameProfile;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.bank.Bank;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.commerce.CashRegisterBlockEntity;
import de.lyserra.zahnmark.commerce.InvoiceActions;
import de.lyserra.zahnmark.commerce.InvoiceData;
import de.lyserra.zahnmark.commerce.Position;
import de.lyserra.zahnmark.commerce.RegisterActions;
import de.lyserra.zahnmark.currency.Authenticity;
import de.lyserra.zahnmark.slot.CoinSlotBlock;
import de.lyserra.zahnmark.slot.CoinSlotBlockEntity;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.mint.MintingLogic;
import de.lyserra.zahnmark.note.NoteValue;
import de.lyserra.zahnmark.bank.Result;
import de.lyserra.zahnmark.currency.Denomination;
import de.lyserra.zahnmark.currency.Minting;
import de.lyserra.zahnmark.currency.Motif;
import de.lyserra.zahnmark.network.PayInvoicePayload;
import de.lyserra.zahnmark.network.RegisterActionPayload;
import de.lyserra.zahnmark.network.SignInvoicePayload;
import de.lyserra.zahnmark.registry.ZmBlocks;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import de.lyserra.zahnmark.safe.SafeBlock;
import de.lyserra.zahnmark.safe.SafeBlockEntity;
import de.lyserra.zahnmark.safe.SafeCode;
import de.lyserra.zahnmark.safe.SafeTier;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Zahnmark.ID)
@PrefixGameTestTemplate(false)
public final class CommerceTests {
    private static final String EMPTY = "empty";
    private static final BlockPos SPOT = new BlockPos(0, 1, 0);

    private static ServerPlayer player(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.getInventory().clearContent();
        BlockPos at = helper.absolutePos(SPOT);
        player.setPos(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5);
        return player;
    }

    private static int count(ServerPlayer player, Denomination denomination) {
        return player.getInventory().countItem(ZmItems.COINS.get(denomination).get());
    }

    @GameTest(template = EMPTY)
    public static void coinSlotSignalsOnlyForRealMoney(GameTestHelper helper) {
        Ledger ledger = Bank.get(helper.getLevel().getServer());
        ServerPlayer owner = player(helper, "zm-slot-owner");
        ServerPlayer guest = player(helper, "zm-slot-guest");
        String iban = ledger.open(owner.getUUID(), "zm-slot-owner", "Automat", 3, new Random()).account().iban();
        helper.setBlock(SPOT, ZmBlocks.COIN_SLOT.get());
        CoinSlotBlockEntity slot = (CoinSlotBlockEntity) helper.getBlockEntity(SPOT);
        slot.setOwner(owner.getUUID());
        helper.assertTrue(slot.configure(guest, 15, 1, iban) == Result.NOT_OWNER, "only the owner sets it up");
        helper.assertTrue(slot.configure(owner, 15, 1, iban).ok(), "the owner sets price and account");

        ItemStack forged = MintingLogic.result(new ItemStack(ZmItems.FORGED_SEAL_STAMP.get()),
                MintingLogic.result(new ItemStack(ZmItems.MOTIF_STAMP.get()),
                        new ItemStack(ZmItems.BLANKS.get(Denomination.TALER).get())).orElseThrow()).orElseThrow();
        helper.assertTrue(!slot.pay(guest, forged).ok() && forged.getCount() == 1
                && !helper.getBlockState(SPOT).getValue(CoinSlotBlock.POWERED), "forged coins buy nothing");
        ItemStack small = Currency.circulating(Denomination.STUEBER, 14);
        helper.assertTrue(!slot.pay(guest, small).ok() && small.getCount() == 14, "too little buys nothing");
        ItemStack coins = Currency.circulating(Denomination.GROSCHEN, 3);
        helper.assertTrue(slot.pay(guest, coins).ok() && coins.getCount() == 1
                && count(guest, Denomination.STUEBER) == 5 && ledger.find(iban).orElseThrow().balance() == 15,
                "the price is taken, change returned, the account credited");
        helper.assertTrue(helper.getBlockState(SPOT).getValue(CoinSlotBlock.POWERED), "the signal is on");
        helper.assertTrue(!slot.pay(guest, coins).ok() && coins.getCount() == 1, "no second payment while it runs");
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(!helper.getBlockState(SPOT).getValue(CoinSlotBlock.POWERED), "and off again after its time");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void forgeriesFoolOnlyRegistersWithoutVerifier(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        Ledger ledger = Bank.get(server);
        ServerPlayer seller = player(helper, "zm-gullible");
        ServerPlayer forger = player(helper, "zm-forger");
        String shop = ledger.open(seller.getUUID(), "zm-gullible", "Laden", 3, new Random()).account().iban();
        helper.setBlock(SPOT, ZmBlocks.CASH_REGISTER.get());
        CashRegisterBlockEntity register = (CashRegisterBlockEntity) helper.getBlockEntity(SPOT);
        register.setOwner(seller.getUUID());
        register.setIban(shop);

        ItemStack embossed = MintingLogic.result(new ItemStack(ZmItems.MOTIF_STAMP.get()),
                new ItemStack(ZmItems.BLANKS.get(Denomination.TALER).get())).orElseThrow();
        ItemStack stamp = new ItemStack(ZmItems.FORGED_SEAL_STAMP.get());
        ItemStack forged = MintingLogic.result(stamp, embossed).orElseThrow();
        helper.assertTrue(Currency.authenticity(server, forged) == Authenticity.COUNTERFEIT
                && Currency.legalValue(server, forged) == 0, "a forged seal makes no money");
        ItemStack forgedNote = MintingLogic.result(stamp, new ItemStack(ZmItems.RAW_NOTES.get(NoteValue.TEN).get())).orElseThrow();
        helper.assertTrue(forgedNote.is(ZmItems.NOTES.get(NoteValue.TEN).get())
                && Currency.authenticity(server, forgedNote) == Authenticity.COUNTERFEIT, "forged notes need no cover");

        forged.setCount(2);
        forger.getInventory().add(forged);
        forger.getInventory().add(Currency.circulating(Denomination.GROSCHEN, 5));
        register.addPosition(new Position("Schwert", 130));
        helper.assertTrue(RegisterActions.payCash(ledger, register, forger, ledger.find(shop).orElseThrow(), 130, "f", 0).ok(),
                "without a verifier the sale goes through");
        helper.assertTrue(ledger.find(shop).orElseThrow().balance() == 30, "only real money reaches the account");
        helper.assertTrue(register.drawer().getStackInSlot(0).getCount() == 1
                && count(forger, Denomination.TALER) == 1 && count(forger, Denomination.GROSCHEN) == 2,
                "one forged coin lies in the drawer, no change was made from it");
        RegisterActions.emptyDrawer(forger, register);
        helper.assertTrue(register.drawer().getStackInSlot(0).getCount() == 1, "only the owner empties the drawer");
        RegisterActions.emptyDrawer(seller, register);
        helper.assertTrue(count(seller, Denomination.TALER) == 1, "the owner finds the forgery");

        register.installVerifier();
        helper.assertTrue(RegisterActions.payCash(ledger, register, forger, ledger.find(shop).orElseThrow(), 100, "f", 0)
                == Result.INSUFFICIENT_FUNDS && count(forger, Denomination.TALER) == 1, "a verifier rejects it");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void cashPaymentTakesCoinsAndGivesChange(GameTestHelper helper) {
        Ledger ledger = Bank.get(helper.getLevel().getServer());
        ServerPlayer seller = player(helper, "zm-seller");
        ServerPlayer customer = player(helper, "zm-customer");
        String shop = ledger.open(seller.getUUID(), "zm-seller", "Laden", 3, new Random()).account().iban();

        helper.setBlock(SPOT, ZmBlocks.CASH_REGISTER.get());
        CashRegisterBlockEntity register = (CashRegisterBlockEntity) helper.getBlockEntity(SPOT);
        register.setOwner(seller.getUUID());
        register.setIban(shop);
        register.addPosition(new Position("Brot", 15));
        register.addPosition(new Position("Schwert", 100));

        customer.getInventory().add(Currency.circulating(Denomination.TALER, 1));
        customer.getInventory().add(Currency.circulating(Denomination.GROSCHEN, 3));
        ItemStack fake = Currency.circulating(Denomination.DUKAT, 1);
        fake.set(ZmDataComponents.MINTING, new Minting(Motif.STAR, Optional.of(UUID.randomUUID())));
        customer.getInventory().add(fake);

        RegisterActions.handle(new RegisterActionPayload(helper.absolutePos(SPOT),
                RegisterActionPayload.Action.PAY_CASH, "", 115), customer);

        helper.assertTrue(ledger.find(shop).orElseThrow().balance() == 115, "shop received the price");
        helper.assertTrue(count(customer, Denomination.TALER) == 0 && count(customer, Denomination.GROSCHEN) == 1
                && count(customer, Denomination.STUEBER) == 5, "customer keeps exactly the change");
        helper.assertTrue(count(customer, Denomination.DUKAT) == 1, "counterfeit coin is not accepted");
        helper.assertTrue(customer.getInventory().countItem(ZmItems.RECEIPT.get()) == 1, "receipt handed out");
        helper.assertTrue(register.positions().isEmpty(), "sale is cleared");

        ServerPlayer surprised = player(helper, "zm-surprised");
        register.addPosition(new Position("Teuer", 100));
        surprised.getInventory().add(Currency.circulating(Denomination.TALER, 1));
        RegisterActions.handle(new RegisterActionPayload(helper.absolutePos(SPOT),
                RegisterActionPayload.Action.PAY_CASH, "", 5), surprised);
        helper.assertTrue(count(surprised, Denomination.TALER) == 1, "a price other than the one shown is not charged");
        register.clearPositions();

        ServerPlayer broke = player(helper, "zm-broke");
        register.addPosition(new Position("Brot", 15));
        broke.getInventory().add(Currency.circulating(Denomination.STUEBER, 14));
        RegisterActions.handle(new RegisterActionPayload(helper.absolutePos(SPOT),
                RegisterActionPayload.Action.PAY_CASH, "", 15), broke);
        helper.assertTrue(count(broke, Denomination.STUEBER) == 14 && ledger.find(shop).orElseThrow().balance() == 115,
                "too little cash changes nothing");

        ServerPlayer stranger = player(helper, "zm-stranger");
        RegisterActions.handle(new RegisterActionPayload(helper.absolutePos(SPOT),
                RegisterActionPayload.Action.CLEAR, "", 0), stranger);
        helper.assertTrue(register.positions().size() == 1, "only the seller may change the sale");

        helper.setBlock(SPOT, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void invoiceIsPaidExactlyOnce(GameTestHelper helper) {
        Ledger ledger = Bank.get(helper.getLevel().getServer());
        ServerPlayer issuer = player(helper, "zm-issuer");
        ServerPlayer payer = player(helper, "zm-payer");
        ServerPlayer partner = player(helper, "zm-partner");
        String income = ledger.open(issuer.getUUID(), "zm-issuer", "Firma", 3, new Random()).account().iban();
        String wallet = ledger.open(payer.getUUID(), "zm-payer", "Privat", 3, new Random()).account().iban();
        ledger.deposit(wallet, payer.getUUID(), "zm-payer", 1000, 0);
        ledger.addMember(wallet, payer.getUUID(), partner.getUUID(), "zm-partner");

        issuer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZmItems.INVOICE_FORM.get()));
        InvoiceActions.sign(new SignInvoicePayload(InteractionHand.MAIN_HAND, "zm-payer", income, 7,
                List.of(new Position("Steine", 300), new Position("Lieferung", 50))), issuer);
        ItemStack invoice = ItemStack.EMPTY;
        for (int slot = 0; slot < issuer.getInventory().getContainerSize(); slot++) {
            if (issuer.getInventory().getItem(slot).is(ZmItems.INVOICE.get())) {
                invoice = issuer.getInventory().getItem(slot);
            }
        }
        helper.assertTrue(!invoice.isEmpty(), "signing turns the form into an invoice");
        helper.assertTrue(issuer.getInventory().countItem(ZmItems.INVOICE_FORM.get()) == 0, "form is used up");

        ItemStack forged = invoice.copy();
        InvoiceData data = forged.get(ZmDataComponents.INVOICE);
        forged.set(ZmDataComponents.INVOICE, new InvoiceData(data.id(), data.issuer(), data.recipient(), wallet,
                List.of(new Position("Steine", 1)), data.issuedAt(), data.dueAt(), false));

        ServerPlayer victim = player(helper, "zm-victim");
        ledger.addMember(wallet, payer.getUUID(), victim.getUUID(), "zm-victim");
        victim.setItemInHand(InteractionHand.MAIN_HAND, forged);
        InvoiceActions.pay(new PayInvoicePayload(InteractionHand.MAIN_HAND, wallet), victim);
        helper.assertTrue(ledger.find(wallet).orElseThrow().balance() == 1000, "a copy with altered text is refused");

        payer.setItemInHand(InteractionHand.MAIN_HAND, invoice.copy());
        InvoiceActions.pay(new PayInvoicePayload(InteractionHand.MAIN_HAND, wallet), payer);
        helper.assertTrue(ledger.find(income).orElseThrow().balance() == 350
                && ledger.find(wallet).orElseThrow().balance() == 650, "the signed sum goes to the signed account");

        partner.setItemInHand(InteractionHand.MAIN_HAND, invoice.copy());
        InvoiceActions.pay(new PayInvoicePayload(InteractionHand.MAIN_HAND, wallet), partner);
        helper.assertTrue(ledger.find(wallet).orElseThrow().balance() == 650, "a copy cannot be paid again");
        helper.assertTrue(partner.getMainHandItem().get(ZmDataComponents.INVOICE).paid(), "copy is shown as paid");

        ServerPlayer outsider = player(helper, "zm-outsider");
        outsider.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZmItems.INVOICE_FORM.get()));
        InvoiceActions.sign(new SignInvoicePayload(InteractionHand.MAIN_HAND, "x", income, 0,
                List.of(new Position("Betrug", 5))), outsider);
        helper.assertTrue(outsider.getMainHandItem().is(ZmItems.INVOICE_FORM.get()), "foreign accounts cannot be billed to");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void safeKeepsStrangersOut(GameTestHelper helper) {
        ServerPlayer owner = player(helper, "zm-owner");
        ServerPlayer thief = player(helper, "zm-thief");
        helper.setBlock(SPOT, ZmBlocks.SAFES.get(SafeTier.LARGE).get());
        SafeBlockEntity safe = (SafeBlockEntity) helper.getBlockEntity(SPOT);
        BlockPos at = helper.absolutePos(SPOT);
        safe.setOwner(owner.getUUID());
        safe.setCode(SafeCode.of("271828", new Random()));
        safe.items().setItem(107, new ItemStack(ZmItems.SILVER_INGOT.get(), 5));

        helper.assertTrue(safe.items().getContainerSize() == 108, "large safe has 108 slots");
        helper.assertTrue(!(safe instanceof Container), "hoppers see no container");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, at, null) == null,
                "no item handler for pipes and funnels");
        helper.assertTrue(!SafeBlock.mayBreak(helper.getLevel(), at, thief) && SafeBlock.mayBreak(helper.getLevel(), at, owner),
                "only the owner may break it");
        helper.assertTrue(helper.getLevel().getBlockState(at).getDestroyProgress(thief, helper.getLevel(), at) == 0,
                "strangers make no mining progress");
        helper.assertTrue(helper.getLevel().getBlockState(at).getBlock().getExplosionResistance() >= 3_600_000,
                "blast proof");

        long time = helper.getLevel().getGameTime();
        helper.assertTrue(!safe.tryCode(thief, "0000", time) && !safe.tryCode(thief, "1111", time)
                && !safe.tryCode(thief, "2222", time), "wrong codes fail");
        helper.assertTrue(safe.lockedFor(thief, time) > 0, "three wrong codes lock the player out");
        helper.assertTrue(!safe.tryCode(thief, "271828", time), "even the right code is refused while locked out");
        helper.assertTrue(safe.tryCode(owner, "271828", time), "others are not affected and the right code opens");
        helper.assertTrue(!SafeCode.isValid("123") && !SafeCode.isValid("123456789") && !SafeCode.isValid("12a4"),
                "codes need 4 to 8 digits");

        safe.items().clearContent();
        helper.setBlock(SPOT, Blocks.AIR);
        helper.succeed();
    }
}
