package de.lyserra.zahnmark.registry;

import de.lyserra.zahnmark.Zahnmark;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;

public final class ZmCreativeTab {
    private static final String NAME = "main";
    private static final String TITLE_KEY = "itemGroup." + Zahnmark.ID + "." + NAME;

    private ZmCreativeTab() {
    }

    public static void register() {
        Zahnmark.REGISTRATE.addRawLang(TITLE_KEY, "Create: Zahnmark");
        Zahnmark.REGISTRATE.simple(NAME, Registries.CREATIVE_MODE_TAB, () -> CreativeModeTab.builder()
                .title(Component.translatable(TITLE_KEY))
                .icon(() -> ZmItems.INGOTS.get(Metal.SILVER).asStack())
                .build());
        Zahnmark.REGISTRATE.defaultCreativeTab(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Zahnmark.id(NAME)));
    }
}
