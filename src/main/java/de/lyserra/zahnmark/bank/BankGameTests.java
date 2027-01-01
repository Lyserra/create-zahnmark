package de.lyserra.zahnmark.bank;

import java.util.Random;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.note.NoteItem;
import de.lyserra.zahnmark.note.NoteValue;
import de.lyserra.zahnmark.registry.ZmBlocks;
import de.lyserra.zahnmark.registry.ZmMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import de.lyserra.zahnmark.currency.Denomination;
import de.lyserra.zahnmark.registry.ZmItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Zahnmark.ID)
@PrefixGameTestTemplate(false)
public final class BankGameTests {
    @GameTest(template = "empty")
    public static void everythingSurvivesSavingAndLoading(GameTestHelper helper) {
        Ledger ledger = new Ledger(() -> 10, () -> { });
        Random random = new Random(7);
        UUID anna = UUID.randomUUID();
        UUID ben = UUID.randomUUID();
        String first = ledger.open(anna, "Anna", "Laden", 3, random).account().iban();
        String second = ledger.open(ben, "Ben", "Privat", 3, random).account().iban();
        ledger.deposit(first, anna, "Anna", 900, 1);
        ledger.addMember(first, anna, ben, "Ben");
        UUID card = ledger.issueCard(first, anna, "1234", random).card();
        ledger.payByCard(first, card, "0000", second, "Ben", 5, "", Transaction.Type.CARD, 2);
        ledger.transfer(first, second, ben, "Ben", 150, "Lohn", Transaction.Type.TRANSFER, 3);

        Bank source = new Bank();
        source.ledger().accounts.putAll(ledger.accounts);
        Ledger loaded = Bank.load(source.save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess()).ledger();

        Account account = loaded.find(first).orElseThrow();
        helper.assertTrue(java.util.Objects.equals(750L, account.balance()), "account.balance");
        helper.assertTrue(java.util.Objects.equals("Laden", account.name()), "account.name");
        helper.assertTrue(java.util.Objects.equals("Anna", account.ownerName()), "account.ownerName");
        helper.assertTrue(account.canUse(ben) && account.isOwner(anna), "access kept");
        helper.assertTrue(java.util.Objects.equals(2, account.history().size()), "account.history");
        helper.assertTrue(java.util.Objects.equals("Lohn", account.history().iterator().next().note()), "account.history");
        helper.assertTrue(java.util.Objects.equals(150L, loaded.find(second).orElseThrow().balance()), "loaded.find");
        helper.assertTrue(java.util.Objects.equals(Result.WRONG_PIN, loaded.payByCard(first, card, "0000", second, "x", 5, "", Transaction.Type.CARD, 4)), "loaded.payByCard");
        helper.assertTrue(java.util.Objects.equals(Result.CARD_LOCKED, loaded.payByCard(first, card, "0000", second, "x", 5, "", Transaction.Type.CARD, 4)), "loaded.payByCard");
        helper.assertTrue(java.util.Objects.equals(Result.OK, loaded.setCardLocked(first, anna, card, false)), "loaded.setCardLocked");
        helper.assertTrue(java.util.Objects.equals(Result.OK, loaded.payByCard(first, card, "1234", second, "x", 5, "", Transaction.Type.CARD, 4)), "loaded.payByCard");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void payOutHandsOverExactCoins(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "zm-bank"));
        player.getInventory().clearContent();
        BankActions.payOut(player, 70_305);
        long dukats = player.getInventory().countItem(ZmItems.COINS.get(Denomination.DUKAT).get());
        long taler = player.getInventory().countItem(ZmItems.COINS.get(Denomination.TALER).get());
        long stueber = player.getInventory().countItem(ZmItems.COINS.get(Denomination.STUEBER).get());
        helper.assertTrue(dukats == 70 && taler == 3 && stueber == 5, "70 dukats, 3 taler, 5 stüber");
        helper.assertTrue(player.getInventory().countItem(ZmItems.COINS.get(Denomination.GROSCHEN).get()) == 0, "no groschen");
        player.getInventory().clearContent();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void notesGoThroughALinkedCounterOnly(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var owner = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(UUID.randomUUID(), "bankier"));
        MintRegistry registry = MintRegistry.get(server);
        MintRegistry.Mint mint = registry.found(owner.getUUID(), "Scheinstadt").orElseThrow();
        Ledger ledger = Bank.get(server);
        String iban = ledger.open(owner.getUUID(), "bankier", "Scheine", 3, Bank.random()).account().iban();
        BlockPos spot = new BlockPos(0, 1, 0);
        helper.setBlock(spot, ZmBlocks.BANK_COUNTER.get());
        BankCounterBlockEntity counter = (BankCounterBlockEntity) helper.getBlockEntity(spot);
        BankMenu menu = new BankMenu(ZmMenus.BANK.get(), 1, owner.getInventory(),
                ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(spot)), helper.absolutePos(spot));

        ItemStack notes = NoteItem.sealed(NoteValue.FIFTY, mint.id(), null, 3);
        menu.deposit().setItem(0, notes);
        helper.assertTrue(BankActions.deposit(ledger, menu, owner, iban, 0) == Result.NOTHING_TO_DEPOSIT
                && menu.deposit().getItem(0).getCount() == 3, "an unlinked counter takes no notes");
        helper.assertTrue(BankActions.withdrawNotes(ledger, menu, owner, iban, NoteValue.TEN.value(), 0) == Result.NOT_LINKED,
                "and hands none out");

        counter.link(mint.id());
        menu.deposit().setItem(1, NoteItem.sealed(NoteValue.TEN, UUID.randomUUID(), null, 1));
        helper.assertTrue(BankActions.deposit(ledger, menu, owner, iban, 0).ok(), "a linked counter takes notes");
        helper.assertTrue(ledger.find(iban).orElseThrow().balance() == 3 * NoteValue.FIFTY.value()
                && menu.deposit().getItem(1).getCount() == 1, "their value is credited, forged notes stay out");
        helper.assertTrue(BankActions.withdrawNotes(ledger, menu, owner, iban, NoteValue.TEN.value(), 0) == Result.NO_NOTES,
                "only notes in stock can be paid out");
        owner.getInventory().clearContent();
        helper.assertTrue(BankActions.withdrawNotes(ledger, menu, owner, iban, 2 * NoteValue.FIFTY.value(), 0).ok(),
                "stocked notes can be withdrawn");
        ItemStack paid = owner.getInventory().getItem(0);
        helper.assertTrue(paid.getCount() == 2 && Currency.legalValue(server, paid) == 2 * NoteValue.FIFTY.value()
                && ledger.find(iban).orElseThrow().balance() == NoteValue.FIFTY.value(), "two genuine notes, account debited");
        helper.assertTrue(BankActions.withdrawNotes(ledger, menu, owner, iban, 2 * NoteValue.FIFTY.value(), 0) == Result.NO_NOTES
                && ledger.find(iban).orElseThrow().balance() == NoteValue.FIFTY.value(), "never more notes than were paid in");
        helper.succeed();
    }
}
