package de.lyserra.zahnmark;

import com.simibubi.create.foundation.data.CreateRegistrate;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Zahnmark.ID)
public final class Zahnmark {
    public static final String ID = "zahnmark";

    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(ID);

    public Zahnmark(IEventBus modEventBus) {
        REGISTRATE.registerEventListeners(modEventBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
