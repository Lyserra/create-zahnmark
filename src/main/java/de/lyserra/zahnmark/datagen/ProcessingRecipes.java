package de.lyserra.zahnmark.datagen;

import com.simibubi.create.AllItems;
import com.simibubi.create.api.data.recipe.DeployingRecipeGen;
import com.simibubi.create.api.data.recipe.PressingRecipeGen;
import com.simibubi.create.api.data.recipe.WashingRecipeGen;
import de.lyserra.zahnmark.currency.Denomination;
import de.lyserra.zahnmark.registry.ZmItems;
import de.lyserra.zahnmark.registry.ZmTags;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;

final class ProcessingRecipes {
    private ProcessingRecipes() {
    }

    static final class Pressing extends PressingRecipeGen {
        Pressing(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, String modId) {
            super(output, registries, modId);
            create("silver_sheet", b -> b.require(ZmTags.SILVER_INGOTS).output(ZmItems.SILVER_SHEET));
        }
    }

    static final class Deploying extends DeployingRecipeGen {
        Deploying(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, String modId) {
            super(output, registries, modId);
            for (Denomination denomination : Denomination.values()) {
                create(denomination.id() + "_blank", b -> b
                        .require(ZmTags.commonItem("plates/" + denomination.metal()))
                        .require(ZmItems.PUNCH_STAMP)
                        .toolNotConsumed()
                        .output(ZmItems.BLANKS.get(denomination), 4));
            }
        }
    }

    static final class Washing extends WashingRecipeGen {
        Washing(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, String modId) {
            super(output, registries, modId);
            create("crushed_raw_silver", b -> b.require(AllItems.CRUSHED_SILVER).output(ZmItems.SILVER_NUGGET, 9));
        }
    }
}
