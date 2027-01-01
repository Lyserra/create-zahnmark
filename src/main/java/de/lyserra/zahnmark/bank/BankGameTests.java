package de.lyserra.zahnmark.bank;

import java.util.Random;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import de.lyserra.zahnmark.Zahnmark;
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
}
