package de.lyserra.zahnmark.datagen;

import de.lyserra.zahnmark.Zahnmark;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class ZmDatagen {
    private ZmDatagen() {
    }

    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        CompletableFuture<HolderLookup.Provider> registries = event.getLookupProvider();
        boolean server = event.includeServer();

        generator.addProvider(server, new MaterialRecipes(output, registries));
        generator.addProvider(server, new ProcessingRecipes.Pressing(output, registries, Zahnmark.ID));
        generator.addProvider(server, new ProcessingRecipes.Washing(output, registries, Zahnmark.ID));
        generator.addProvider(server, new ProcessingRecipes.Deploying(output, registries, Zahnmark.ID));
        generator.addProvider(server, new ProcessingRecipes.Mixing(output, registries, Zahnmark.ID));
        generator.addProvider(server, new ProcessingRecipes.Cutting(output, registries, Zahnmark.ID));
    }
}
