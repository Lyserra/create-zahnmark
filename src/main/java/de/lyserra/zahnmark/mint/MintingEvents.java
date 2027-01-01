package de.lyserra.zahnmark.mint;

import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerRecipeSearchEvent;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import de.lyserra.zahnmark.Zahnmark;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.SubscribeEvent;

public final class MintingEvents {
    private static final ResourceLocation RECIPE_ID = Zahnmark.id("minting");
    private static final int PRIORITY = 150;

    private MintingEvents() {
    }

    /**
     * Lets a Deployer holding a motif or seal stamp mint the item in front of it. The recipe is built
     * on the spot because its result carries the motif or seal of that particular stamp.
     */
    @SubscribeEvent
    public static void onDeployerSearch(DeployerRecipeSearchEvent event) {
        ItemStack input = event.getInventory().getItem(0);
        ItemStack stamp = event.getInventory().getItem(1);
        event.addRecipe(() -> MintingLogic.result(stamp, input).map(result -> new RecipeHolder<>(RECIPE_ID,
                new ItemApplicationRecipe.Builder<>(DeployerApplicationRecipe::new, RECIPE_ID)
                        .require(Ingredient.of(input.getItem()))
                        .require(Ingredient.of(stamp.getItem()))
                        .output(result)
                        .toolNotConsumed()
                        .build())), PRIORITY);
    }
}
