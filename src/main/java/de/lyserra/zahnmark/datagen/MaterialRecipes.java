package de.lyserra.zahnmark.datagen;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.note.NoteValue;
import de.lyserra.zahnmark.post.MailTier;
import de.lyserra.zahnmark.post.ParcelSize;
import de.lyserra.zahnmark.colony.SealStampRecipe;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import de.lyserra.zahnmark.registry.ZmBlocks;
import de.lyserra.zahnmark.registry.ZmItems;
import de.lyserra.zahnmark.registry.ZmTags;
import de.lyserra.zahnmark.safe.SafeTier;
import de.lyserra.zahnmark.wallet.WalletTier;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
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

        TagKey<Item> ironSheet = ZmTags.commonItem("plates/iron");
        TagKey<Item> brassSheet = ZmTags.commonItem("plates/brass");
        SpecialRecipeBuilder.special(SealStampRecipe::new).save(out, Zahnmark.id("crafting/seal_stamp"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ZmItems.PUNCH_STAMP)
                .pattern("A").pattern("I").pattern("I")
                .define('A', AllItems.ANDESITE_ALLOY).define('I', ironSheet)
                .unlockedBy("has_item", has(AllItems.ANDESITE_ALLOY))
                .save(out, Zahnmark.id("crafting/punch_stamp"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ZmItems.MOTIF_STAMP)
                .pattern("A").pattern("I").pattern("B")
                .define('A', AllItems.ANDESITE_ALLOY).define('I', ironSheet).define('B', brassSheet)
                .unlockedBy("has_item", has(brassSheet))
                .save(out, Zahnmark.id("crafting/motif_stamp"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ZmItems.LOUPE)
                .pattern("NGN").pattern(" S ")
                .define('N', ZmTags.commonItem("nuggets/brass")).define('G', Tags.Items.GLASS_PANES)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/loupe"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ZmItems.WALLETS.get(WalletTier.SMALL))
                .pattern(" S ").pattern("L L").pattern(" L ")
                .define('S', Tags.Items.STRINGS).define('L', Tags.Items.LEATHERS)
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/small_wallet"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ZmItems.WALLETS.get(WalletTier.MEDIUM))
                .pattern(" S ").pattern("LBL").pattern("LLL")
                .define('S', Tags.Items.STRINGS).define('B', brassSheet).define('L', Tags.Items.LEATHERS)
                .unlockedBy("has_item", has(ZmItems.WALLETS.get(WalletTier.SMALL)))
                .save(out, Zahnmark.id("crafting/wallet"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ZmItems.WALLETS.get(WalletTier.LARGE))
                .pattern("LSL").pattern("LGL").pattern("LLL")
                .define('S', Tags.Items.STRINGS).define('G', ZmTags.commonItem("plates/gold")).define('L', Tags.Items.LEATHERS)
                .unlockedBy("has_item", has(ZmItems.WALLETS.get(WalletTier.MEDIUM)))
                .save(out, Zahnmark.id("crafting/large_wallet"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.MINT_OFFICE)
                .pattern("BHB").pattern("GCG").pattern("BSB")
                .define('B', brassSheet).define('H', Items.HOPPER).define('G', Tags.Items.INGOTS_GOLD)
                .define('C', AllBlocks.BRASS_CASING).define('S', AllBlocks.SHAFT)
                .unlockedBy("has_item", has(ZmItems.COLONY_CERTIFICATE))
                .save(out, Zahnmark.id("crafting/mint_office"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.PRINTING_PRESS)
                .pattern("BPB").pattern("ACA").pattern("ASA")
                .define('B', brassSheet).define('P', AllBlocks.MECHANICAL_PRESS).define('A', AllItems.ANDESITE_ALLOY)
                .define('C', AllBlocks.ANDESITE_CASING).define('S', AllBlocks.SHAFT)
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/printing_press"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.PRINTING_INK, 4)
                .requires(Items.INK_SAC).requires(Items.GREEN_DYE).requires(Items.GLASS_BOTTLE)
                .unlockedBy("has_item", has(Items.INK_SAC))
                .save(out, Zahnmark.id("crafting/printing_ink"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.NOTE_PLATES.get(NoteValue.TEN))
                .requires(brassSheet).requires(ZmTags.commonItem("nuggets/copper"))
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/note_plate_10"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.NOTE_PLATES.get(NoteValue.FIFTY))
                .requires(brassSheet).requires(ZmTags.commonItem("nuggets/silver"))
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/note_plate_50"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.NOTE_PLATES.get(NoteValue.HUNDRED))
                .requires(brassSheet).requires(Tags.Items.NUGGETS_GOLD)
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/note_plate_100"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.MINT_LINK)
                .requires(brassSheet).requires(Items.CHAIN)
                .unlockedBy("has_item", has(ZmItems.COLONY_CERTIFICATE))
                .save(out, Zahnmark.id("crafting/mint_link"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmItems.FORGED_SEAL_STAMP)
                .pattern("DND").pattern("BAB").pattern("BBB")
                .define('D', Tags.Items.GEMS_DIAMOND).define('N', Tags.Items.INGOTS_NETHERITE)
                .define('B', ZmTags.commonItem("ingots/brass")).define('A', AllItems.ANDESITE_ALLOY)
                .unlockedBy("has_item", has(Tags.Items.INGOTS_NETHERITE))
                .save(out, Zahnmark.id("crafting/forged_seal_stamp"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.VERIFIER_UPGRADE)
                .requires(ZmItems.LOUPE).requires(brassSheet).requires(AllItems.ELECTRON_TUBE)
                .unlockedBy("has_item", has(ZmItems.LOUPE))
                .save(out, Zahnmark.id("crafting/verifier_upgrade"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.CHECKBOOK)
                .requires(Items.PAPER, 3).requires(Items.LEATHER).requires(Items.INK_SAC)
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/checkbook"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmBlocks.COIN_SLOT)
                .requires(brassSheet).requires(Items.REDSTONE).requires(AllItems.ANDESITE_ALLOY)
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/coin_slot"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.LETTER_PAPER, 3)
                .requires(Items.PAPER, 3).requires(Items.FEATHER)
                .unlockedBy("has_item", has(Items.PAPER))
                .save(out, Zahnmark.id("crafting/letter_paper"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.PARCELS.get(ParcelSize.SMALL), 2)
                .requires(Items.PAPER, 2).requires(Items.STRING)
                .unlockedBy("has_item", has(Items.PAPER))
                .save(out, Zahnmark.id("crafting/small_parcel"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.PARCELS.get(ParcelSize.MEDIUM), 2)
                .requires(Items.PAPER, 4).requires(Items.STRING)
                .unlockedBy("has_item", has(Items.PAPER))
                .save(out, Zahnmark.id("crafting/medium_parcel"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmItems.PARCELS.get(ParcelSize.LARGE), 2)
                .pattern("PSP").pattern("P P").pattern("PPP")
                .define('P', Items.PAPER).define('S', Items.STRING)
                .unlockedBy("has_item", has(Items.PAPER))
                .save(out, Zahnmark.id("crafting/large_parcel"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.MAILBOX)
                .pattern(" B ").pattern("ICI").pattern("III")
                .define('B', brassSheet).define('I', AllItems.IRON_SHEET).define('C', Tags.Items.CHESTS_WOODEN)
                .unlockedBy("has_item", has(Items.PAPER))
                .save(out, Zahnmark.id("crafting/mailbox"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.POST_OFFICE)
                .pattern("BBB").pattern("CAC").pattern("PPP")
                .define('B', brassSheet).define('C', Tags.Items.CHESTS_WOODEN).define('A', AllBlocks.ANDESITE_CASING)
                .define('P', net.minecraft.tags.ItemTags.PLANKS)
                .unlockedBy("has_item", has(Items.PAPER))
                .save(out, Zahnmark.id("crafting/post_office"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.PNEUMATIC_TUBE, 8)
                .pattern("BGB")
                .define('B', brassSheet).define('G', Tags.Items.GLASS_BLOCKS)
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/pneumatic_tube"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.TUBE_STATION)
                .pattern(" T ").pattern("BCB").pattern(" P ")
                .define('T', ZmBlocks.PNEUMATIC_TUBE).define('B', brassSheet).define('C', AllBlocks.BRASS_CASING)
                .define('P', Items.PISTON)
                .unlockedBy("has_item", has(ZmBlocks.PNEUMATIC_TUBE))
                .save(out, Zahnmark.id("crafting/tube_station"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.STAMP_PAPER, 3)
                .requires(Items.PAPER, 3).requires(Items.SLIME_BALL)
                .unlockedBy("has_item", has(Items.PAPER))
                .save(out, Zahnmark.id("crafting/stamp_paper"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.STAMP_PAPER, 3)
                .requires(Items.PAPER, 3).requires(Items.HONEY_BOTTLE)
                .unlockedBy("has_item", has(Items.PAPER))
                .save(out, Zahnmark.id("crafting/stamp_paper_from_honey"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.STAMP_INKS.get(MailTier.FAST))
                .requires(Items.INK_SAC).requires(Items.RED_DYE).requires(Items.REDSTONE).requires(Items.GLASS_BOTTLE)
                .unlockedBy("has_item", has(Items.INK_SAC))
                .save(out, Zahnmark.id("crafting/red_printing_ink"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.STAMP_INKS.get(MailTier.EXPRESS))
                .requires(Items.INK_SAC).requires(Items.YELLOW_DYE).requires(Items.GLOWSTONE_DUST)
                .requires(Tags.Items.NUGGETS_GOLD).requires(Items.GLASS_BOTTLE)
                .unlockedBy("has_item", has(Items.INK_SAC))
                .save(out, Zahnmark.id("crafting/gold_printing_ink"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.STAMP_PLATES.get(MailTier.NORMAL))
                .requires(brassSheet).requires(Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_item", has(ZmItems.STAMP_PAPER))
                .save(out, Zahnmark.id("crafting/stamp_plate_normal"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.STAMP_PLATES.get(MailTier.FAST))
                .requires(brassSheet).requires(Tags.Items.NUGGETS_GOLD).requires(Items.REDSTONE)
                .unlockedBy("has_item", has(ZmItems.STAMP_PAPER))
                .save(out, Zahnmark.id("crafting/stamp_plate_fast"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.STAMP_PLATES.get(MailTier.EXPRESS))
                .requires(brassSheet).requires(Tags.Items.GEMS_DIAMOND).requires(ZmTags.commonItem("nuggets/silver"))
                .unlockedBy("has_item", has(ZmItems.STAMP_PAPER))
                .save(out, Zahnmark.id("crafting/stamp_plate_express"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.BANK_COUNTER)
                .pattern("BBB").pattern("PCP").pattern("PPP")
                .define('B', brassSheet).define('C', AllBlocks.ANDESITE_CASING).define('P', ItemTags.PLANKS)
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/bank_counter"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.BLANK_CARD)
                .requires(Items.PAPER).requires(brassSheet)
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/blank_card"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.CASH_REGISTER)
                .pattern("BGB").pattern("ICI").pattern("III")
                .define('B', brassSheet).define('G', Tags.Items.GLASS_PANES).define('I', ironSheet)
                .define('C', AllBlocks.ANDESITE_CASING)
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/cash_register"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.MONEY_COUNTER)
                .pattern("BLB").pattern("ICI")
                .define('B', brassSheet).define('L', ZmItems.LOUPE).define('I', ironSheet)
                .define('C', AllBlocks.ANDESITE_CASING)
                .unlockedBy("has_item", has(ZmItems.LOUPE))
                .save(out, Zahnmark.id("crafting/money_counter"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.SAFES.get(SafeTier.SMALL))
                .pattern("III").pattern("ICI").pattern("III")
                .define('I', ironSheet).define('C', Tags.Items.CHESTS_WOODEN)
                .unlockedBy("has_item", has(ironSheet))
                .save(out, Zahnmark.id("crafting/small_safe"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.SAFES.get(SafeTier.MEDIUM))
                .pattern("BBB").pattern("BSB").pattern("BBB")
                .define('B', brassSheet).define('S', ZmBlocks.SAFES.get(SafeTier.SMALL))
                .unlockedBy("has_item", has(ZmBlocks.SAFES.get(SafeTier.SMALL)))
                .save(out, Zahnmark.id("crafting/safe"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ZmBlocks.SAFES.get(SafeTier.LARGE))
                .pattern("GGG").pattern("GSG").pattern("GGG")
                .define('G', ZmTags.commonItem("plates/gold")).define('S', ZmBlocks.SAFES.get(SafeTier.MEDIUM))
                .unlockedBy("has_item", has(ZmBlocks.SAFES.get(SafeTier.MEDIUM)))
                .save(out, Zahnmark.id("crafting/large_safe"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ZmItems.INVOICE_FORM)
                .requires(Items.PAPER).requires(Items.INK_SAC)
                .unlockedBy("has_item", has(ZmTags.COINS))
                .save(out, Zahnmark.id("crafting/invoice_form"));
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
