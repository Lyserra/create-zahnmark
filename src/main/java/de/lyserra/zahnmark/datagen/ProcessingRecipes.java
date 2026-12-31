package de.lyserra.zahnmark.datagen;

import com.simibubi.create.AllItems;
import com.simibubi.create.api.data.recipe.MixingRecipeGen;
import com.simibubi.create.api.data.recipe.PressingRecipeGen;
import com.simibubi.create.api.data.recipe.WashingRecipeGen;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import de.lyserra.zahnmark.registry.Metal;
import de.lyserra.zahnmark.registry.ZmItems;
import de.lyserra.zahnmark.registry.ZmTags;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.Tags;

final class ProcessingRecipes {
    private ProcessingRecipes() {
    }

    static final class Pressing extends PressingRecipeGen {
        Pressing(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, String modId) {
            super(output, registries, modId);
            for (Metal metal : Metal.values()) {
                create(metal.id() + "_sheet", b -> b.require(ZmTags.ingots(metal)).output(ZmItems.SHEETS.get(metal)));
            }
        }
    }

    static final class Washing extends WashingRecipeGen {
        Washing(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, String modId) {
            super(output, registries, modId);
            create("crushed_raw_tin", b -> b.require(AllItems.CRUSHED_TIN).output(ZmItems.NUGGETS.get(Metal.TIN), 9));
            create("crushed_raw_silver", b -> b.require(AllItems.CRUSHED_SILVER).output(ZmItems.NUGGETS.get(Metal.SILVER), 9));
        }
    }

    static final class Mixing extends MixingRecipeGen {
        Mixing(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, String modId) {
            super(output, registries, modId);
            create("bronze_ingot", b -> b
                    .require(Tags.Items.INGOTS_COPPER).require(Tags.Items.INGOTS_COPPER).require(Tags.Items.INGOTS_COPPER)
                    .require(ZmTags.ingots(Metal.TIN))
                    .requiresHeat(HeatCondition.HEATED)
                    .output(ZmItems.INGOTS.get(Metal.BRONZE), 4));
        }
    }
}
