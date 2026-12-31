package de.lyserra.zahnmark.registry;

import com.tterrag.registrate.util.entry.MenuEntry;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.client.MintingPressScreen;
import de.lyserra.zahnmark.mint.press.MintingPressMenu;

public final class ZmMenus {
    public static final MenuEntry<MintingPressMenu> MINTING_PRESS = Zahnmark.REGISTRATE
            .menu("minting_press", MintingPressMenu::client, () -> MintingPressScreen::new)
            .register();

    private ZmMenus() {
    }

    public static void register() {
    }
}
