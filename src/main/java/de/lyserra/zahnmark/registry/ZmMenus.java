package de.lyserra.zahnmark.registry;

import com.tterrag.registrate.util.entry.MenuEntry;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.bank.BankMenu;
import de.lyserra.zahnmark.client.BankScreen;
import de.lyserra.zahnmark.client.MintingPressScreen;
import de.lyserra.zahnmark.client.SafeScreen;
import de.lyserra.zahnmark.safe.SafeMenu;
import de.lyserra.zahnmark.client.WalletScreen;
import de.lyserra.zahnmark.mint.press.MintingPressMenu;
import de.lyserra.zahnmark.wallet.WalletMenu;

public final class ZmMenus {
    public static final MenuEntry<MintingPressMenu> MINTING_PRESS = Zahnmark.REGISTRATE
            .menu("minting_press", MintingPressMenu::client, () -> MintingPressScreen::new)
            .register();

    public static final MenuEntry<WalletMenu> WALLET = Zahnmark.REGISTRATE
            .menu("wallet", WalletMenu::client, () -> WalletScreen::new)
            .register();

    public static final MenuEntry<BankMenu> BANK = Zahnmark.REGISTRATE
            .menu("bank", BankMenu::client, () -> BankScreen::new)
            .register();

    public static final MenuEntry<SafeMenu> SAFE = Zahnmark.REGISTRATE
            .menu("safe", SafeMenu::client, () -> SafeScreen::new)
            .register();

    private ZmMenus() {
    }

    public static void register() {
    }
}
