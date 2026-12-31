package de.lyserra.zahnmark;

import com.simibubi.create.foundation.data.CreateRegistrate;
import de.lyserra.zahnmark.datagen.ZmDatagen;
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

    public Zahnmark(IEventBus modEventBus) {
        REGISTRATE.registerEventListeners(modEventBus);
        ZmCreativeTab.register();
        ZmBlocks.register();
        ZmItems.register();
        modEventBus.addListener(ZmDatagen::gatherData);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
