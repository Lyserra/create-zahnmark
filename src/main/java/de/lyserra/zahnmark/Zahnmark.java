package de.lyserra.zahnmark;

import com.simibubi.create.foundation.data.CreateRegistrate;
import de.lyserra.zahnmark.bank.Payroll;
import de.lyserra.zahnmark.post.Post;
import de.lyserra.zahnmark.colony.ColonyMints;
import de.lyserra.zahnmark.config.ZmConfig;
import de.lyserra.zahnmark.datagen.ZmDatagen;
import de.lyserra.zahnmark.mint.MintingEvents;
import de.lyserra.zahnmark.network.ZmNetwork;
import de.lyserra.zahnmark.registry.ZmBlockEntities;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmLang;
import de.lyserra.zahnmark.registry.ZmMenus;
import de.lyserra.zahnmark.registry.ZmRecipes;
import de.lyserra.zahnmark.safe.SafeActions;
import de.lyserra.zahnmark.wallet.WalletEvents;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import de.lyserra.zahnmark.registry.ZmBlocks;
import de.lyserra.zahnmark.registry.ZmCreativeTab;
import de.lyserra.zahnmark.registry.ZmItems;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Zahnmark.ID)
public final class Zahnmark {
    public static final String ID = "zahnmark";

    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(ID);

    public Zahnmark(IEventBus modEventBus, ModContainer container) {
        REGISTRATE.registerEventListeners(modEventBus);
        ZmDataComponents.register(modEventBus);
        ZmCreativeTab.register();
        ZmBlocks.register();
        ZmItems.register();
        ZmBlockEntities.register();
        ZmMenus.register();
        ZmLang.register();
        container.registerConfig(ModConfig.Type.SERVER, ZmConfig.SPEC);
        modEventBus.addListener(ZmDatagen::gatherData);
        modEventBus.addListener(ZmNetwork::register);
        modEventBus.addListener(ColonyMints::subscribe);
        modEventBus.addListener(ZmBlockEntities::registerCapabilities);
        ZmRecipes.register(modEventBus);
        NeoForge.EVENT_BUS.register(WalletEvents.class);
        NeoForge.EVENT_BUS.register(MintingEvents.class);
        NeoForge.EVENT_BUS.register(Payroll.class);
        NeoForge.EVENT_BUS.register(Post.class);
        NeoForge.EVENT_BUS.register(SafeActions.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
