package de.lyserra.zahnmark.gametest;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.currency.Denomination;
import de.lyserra.zahnmark.currency.Minting;
import de.lyserra.zahnmark.currency.Motif;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import de.lyserra.zahnmark.wallet.WalletContainer;
import de.lyserra.zahnmark.wallet.WalletItem;
import de.lyserra.zahnmark.wallet.WalletTier;
import com.mojang.authlib.GameProfile;
import de.lyserra.zahnmark.wallet.WalletEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Zahnmark.ID)
@PrefixGameTestTemplate(false)
public final class WalletTests {
    private static final String EMPTY = "empty";

    @GameTest(template = EMPTY)
    public static void walletStoresAndUnifiesCoins(GameTestHelper helper) {
        ItemStack wallet = new ItemStack(ZmItems.WALLETS.get(WalletTier.SMALL).get());
        WalletContainer coins = new WalletContainer(WalletTier.SMALL.slots(), () -> wallet);

        ItemStack minted = Currency.circulating(Denomination.TALER, 3);
        minted.set(ZmDataComponents.MINTING, new Minting(Motif.CROWN, Optional.of(UUID.randomUUID())));
        coins.setItem(0, minted);
        coins.setItem(1, Currency.circulating(Denomination.STUEBER, 7));

        helper.assertTrue(!coins.getItem(0).has(ZmDataComponents.MINTING), "coins lose motif and seal in a wallet");
        helper.assertTrue(WalletItem.balance(wallet) == 307, "balance is written to the wallet item");

        WalletContainer reopened = new WalletContainer(WalletTier.SMALL.slots(), () -> wallet);
        helper.assertTrue(reopened.getItem(0).getCount() == 3 && reopened.getItem(1).getCount() == 7, "contents persist");
        reopened.removeItem(0, 2);
        helper.assertTrue(WalletItem.balance(wallet) == 107, "taking coins lowers the balance");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lostWalletReceivesNoWrites(GameTestHelper helper) {
        ItemStack wallet = new ItemStack(ZmItems.WALLETS.get(WalletTier.SMALL).get());
        ItemStack[] current = {wallet};
        WalletContainer coins = new WalletContainer(WalletTier.SMALL.slots(), () -> current[0]);
        coins.setItem(0, Currency.circulating(Denomination.DUKAT, 1));
        current[0] = ItemStack.EMPTY;
        coins.setItem(1, Currency.circulating(Denomination.DUKAT, 5));
        helper.assertTrue(WalletItem.balance(wallet) == 1000, "a wallet that left its place is not modified");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void walletDropsOnDeathDespiteKeepInventory(GameTestHelper helper) {
        GameRules rules = helper.getLevel().getGameRules();
        boolean before = rules.getBoolean(GameRules.RULE_KEEPINVENTORY);
        rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true, helper.getLevel().getServer());
        try {
            ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "zm-test"));
            ItemStack wallet = new ItemStack(ZmItems.WALLETS.get(WalletTier.LARGE).get());
            new WalletContainer(WalletTier.LARGE.slots(), () -> wallet).setItem(0, Currency.circulating(Denomination.TALER, 2));
            player.getInventory().add(wallet);
            player.getInventory().add(Currency.circulating(Denomination.STUEBER, 4));

            List<ItemEntity> drops = new ArrayList<>();
            WalletEvents.onDrops(new LivingDropsEvent(player, helper.getLevel().damageSources().genericKill(), drops, false));

            helper.assertTrue(!player.getInventory().hasAnyMatching(stack -> stack.getItem() instanceof WalletItem),
                    "wallet left the inventory");
            helper.assertTrue(player.getInventory().hasAnyMatching(stack -> stack.is(ZmItems.COINS.get(Denomination.STUEBER).get())),
                    "everything else is kept");
            helper.assertTrue(drops.size() == 1 && WalletItem.balance(drops.get(0).getItem()) == 200,
                    "wallet drops with its coins");
            player.getInventory().clearContent();
        } finally {
            rules.getRule(GameRules.RULE_KEEPINVENTORY).set(before, helper.getLevel().getServer());
        }
        helper.succeed();
    }
}
