package de.lyserra.zahnmark.datagen;

import com.simibubi.create.AllItems;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.registry.Metal;
import de.lyserra.zahnmark.registry.ZmBlocks;
import de.lyserra.zahnmark.registry.ZmItems;
import de.lyserra.zahnmark.registry.ZmTags;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

final class MaterialRecipes extends RecipeProvider {
    MaterialRecipes(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput out) {
        for (Metal metal : Metal.values()) {
            ItemLike ingot = ZmItems.INGOTS.get(metal);
            compacting(out, ZmItems.NUGGETS.get(metal), ingot, metal.id() + "_ingot_from_nuggets", metal.id() + "_nugget");
            compacting(out, ingot, ZmBlocks.STORAGE_BLOCKS.get(metal), metal.id() + "_block", metal.id() + "_ingot_from_block");
        }
        cooking(out, Metal.TIN, AllItems.CRUSHED_TIN, 0.7f);
        cooking(out, Metal.SILVER, AllItems.CRUSHED_SILVER, 1.0f);
    }

    private void cooking(RecipeOutput out, Metal metal, ItemLike crushed, float xp) {
        ItemLike raw = ZmItems.RAW_MATERIALS.get(metal);
        ItemLike ingot = ZmItems.INGOTS.get(metal);
        compacting(out, raw, ZmBlocks.RAW_BLOCKS.get(metal), "raw_" + metal.id() + "_block", "raw_" + metal.id());

        smeltAndBlast(out, Ingredient.of(raw), raw, ingot, xp, metal.id() + "_ingot_from_raw");
        smeltAndBlast(out, Ingredient.of(ZmTags.ores(metal)), raw, ingot, xp, metal.id() + "_ingot_from_ore");
        smeltAndBlast(out, Ingredient.of(crushed), crushed, ingot, 0.1f, metal.id() + "_ingot_from_crushed");
    }

    private void compacting(RecipeOutput out, ItemLike small, ItemLike large, String packId, String unpackId) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, large)
                .pattern("###").pattern("###").pattern("###")
                .define('#', small)
                .unlockedBy("has_item", has(small))
                .save(out, Zahnmark.id("crafting/" + packId));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, small, 9)
                .requires(large)
                .unlockedBy("has_item", has(large))
                .save(out, Zahnmark.id("crafting/" + unpackId));
    }

    private void smeltAndBlast(RecipeOutput out, Ingredient input, ItemLike unlock, ItemLike result, float xp, String id) {
        SimpleCookingRecipeBuilder.smelting(input, RecipeCategory.MISC, result, xp, 200)
                .unlockedBy("has_item", has(unlock))
                .save(out, Zahnmark.id("smelting/" + id));
        SimpleCookingRecipeBuilder.blasting(input, RecipeCategory.MISC, result, xp, 100)
                .unlockedBy("has_item", has(unlock))
                .save(out, Zahnmark.id("blasting/" + id));
    }
}
