package de.lyserra.zahnmark.datagen;

import com.simibubi.create.AllItems;
import de.lyserra.zahnmark.Zahnmark;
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
        ItemLike raw = ZmItems.RAW_SILVER;
        ItemLike ingot = ZmItems.SILVER_INGOT;
        ItemLike crushed = AllItems.CRUSHED_SILVER;

        compacting(out, ZmItems.SILVER_NUGGET, ingot, "silver_ingot_from_nuggets", "silver_nugget");
        compacting(out, ingot, ZmBlocks.SILVER_BLOCK, "silver_block", "silver_ingot_from_block");
        compacting(out, raw, ZmBlocks.RAW_SILVER_BLOCK, "raw_silver_block", "raw_silver");

        smeltAndBlast(out, Ingredient.of(raw), raw, ingot, 1.0f, "silver_ingot_from_raw");
        smeltAndBlast(out, Ingredient.of(ZmTags.SILVER_ORES), raw, ingot, 1.0f, "silver_ingot_from_ore");
        smeltAndBlast(out, Ingredient.of(crushed), crushed, ingot, 0.1f, "silver_ingot_from_crushed");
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
