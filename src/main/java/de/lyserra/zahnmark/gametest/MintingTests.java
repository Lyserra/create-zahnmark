package de.lyserra.zahnmark.gametest;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.permissions.IPermissions;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import de.lyserra.zahnmark.colony.ColonyCertificateItem;
import de.lyserra.zahnmark.colony.ColonyMints;
import de.lyserra.zahnmark.colony.SealStampRecipe;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.currency.Authenticity;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.currency.Denomination;
import de.lyserra.zahnmark.currency.Motif;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.mint.SealStampItem;
import de.lyserra.zahnmark.mint.MintingLogic;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Zahnmark.ID)
@PrefixGameTestTemplate(false)
public final class MintingTests {
    private static final String EMPTY = "empty";

    @GameTest(template = EMPTY)
    public static void coinPassesThroughAllThreeSteps(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        MintRegistry registry = MintRegistry.get(server);
        MintRegistry.Mint mint = registry.found(UUID.randomUUID(), "Teststadt").orElseThrow();

        ItemStack blanks = helper.getLevel().getRecipeManager().byKey(Zahnmark.id("deploying/stueber_blank"))
                .orElseThrow().value().getResultItem(helper.getLevel().registryAccess());
        helper.assertTrue(blanks.is(ZmItems.BLANKS.get(Denomination.STUEBER).get()) && blanks.getCount() == 4,
                "one brass sheet yields four Stüber blanks");

        ItemStack motifStamp = new ItemStack(ZmItems.MOTIF_STAMP.get());
        motifStamp.set(ZmDataComponents.MOTIF, Motif.CROWN);
        ItemStack embossed = MintingLogic.result(motifStamp, blanks).orElseThrow();
        helper.assertTrue(embossed.getCount() == 1, "embossing yields one coin per blank");
        helper.assertTrue(Currency.authenticity(server, embossed) == Authenticity.UNSEALED, "embossed coin is unsealed");
        helper.assertTrue(Currency.legalValue(server, embossed) == 0, "unsealed coin has no value");

        ItemStack sealed = MintingLogic.result(SealStampItem.create(mint), embossed).orElseThrow();
        helper.assertTrue(Currency.authenticity(server, sealed) == Authenticity.GENUINE, "a colony's seal is genuine");
        helper.assertTrue(Currency.legalValue(server, sealed) == 1, "genuine Stüber is worth one");

        ItemStack forgedStamp = SealStampItem.create(new MintRegistry.Mint(UUID.randomUUID(), "Teststadt", UUID.randomUUID()));
        ItemStack forged = MintingLogic.result(forgedStamp, embossed).orElseThrow();
        helper.assertTrue(Currency.authenticity(server, forged) == Authenticity.COUNTERFEIT, "a seal no colony owns is counterfeit");
        helper.assertTrue(Currency.legalValue(server, forged) == 0, "counterfeit coin has no value");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void stampsRejectWrongInputs(GameTestHelper helper) {
        ItemStack motifStamp = new ItemStack(ZmItems.MOTIF_STAMP.get());
        ItemStack coin = Currency.circulating(Denomination.TALER, 1);

        helper.assertTrue(MintingLogic.result(motifStamp, coin).isEmpty(), "finished coins cannot be embossed again");
        helper.assertTrue(MintingLogic.result(new ItemStack(ZmItems.SEAL_STAMP.get()), coin).isEmpty(),
                "a seal stamp without city does nothing");
        helper.assertTrue(MintingLogic.result(ItemStack.EMPTY, coin).isEmpty(), "no stamp, no result");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void sealedCoinCannotBeSealedAgain(GameTestHelper helper) {
        MintRegistry registry = MintRegistry.get(helper.getLevel().getServer());
        MintRegistry.Mint first = registry.found(UUID.randomUUID(), "Teststadt").orElseThrow();
        MintRegistry.Mint second = registry.found(UUID.randomUUID(), "Teststadt").orElseThrow();

        ItemStack blank = new ItemStack(ZmItems.BLANKS.get(Denomination.DUKAT).get());
        ItemStack embossed = MintingLogic.result(new ItemStack(ZmItems.MOTIF_STAMP.get()), blank).orElseThrow();
        ItemStack sealed = MintingLogic.result(SealStampItem.create(first), embossed).orElseThrow();
        helper.assertTrue(MintingLogic.result(SealStampItem.create(second), sealed).isEmpty(), "second seal is refused");

        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void deployerSealsCoinsWithItsStamp(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        MintRegistry registry = MintRegistry.get(server);
        MintRegistry.Mint mint = registry.found(UUID.randomUUID(), "Teststadt").orElseThrow();
        BlockPos spot = new BlockPos(0, 1, 0);
        helper.setBlock(spot, AllBlocks.DEPLOYER.get());
        helper.runAfterDelay(5, () -> {
            DeployerBlockEntity deployer = (DeployerBlockEntity) helper.getBlockEntity(spot);
            ItemStack embossed = MintingLogic.result(new ItemStack(ZmItems.MOTIF_STAMP.get()),
                    new ItemStack(ZmItems.BLANKS.get(Denomination.TALER).get())).orElseThrow();

            deployer.getPlayer().setItemInHand(InteractionHand.MAIN_HAND, SealStampItem.create(mint));
            var recipe = deployer.getRecipe(embossed);
            helper.assertTrue(recipe != null, "a deployer holding a seal stamp accepts embossed coins");
            List<ItemStack> results = RecipeApplier.applyRecipeOn(helper.getLevel(), embossed.copyWithCount(1), recipe.value(), true);
            helper.assertTrue(results.size() == 1 && Currency.legalValue(server, results.get(0)) == 100,
                    "the result is one genuine Taler");
            helper.assertTrue(deployer.getRecipe(Currency.circulating(Denomination.TALER, 1)) == null,
                    "finished coins are left alone");
            helper.assertTrue(deployer.getRecipe(results.get(0)) == null, "sealed coins are left alone");

            deployer.getPlayer().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZmItems.PUNCH_STAMP.get()));
            var punching = deployer.getRecipe(new ItemStack(ZmItems.SILVER_SHEET.get()));
            helper.assertTrue(punching != null, "a deployer holding a punch stamp cuts sheets");
            List<ItemStack> blanks = RecipeApplier.applyRecipeOn(helper.getLevel(), new ItemStack(ZmItems.SILVER_SHEET.get()), punching.value(), true);
            helper.assertTrue(blanks.stream().mapToInt(ItemStack::getCount).sum() == 4
                    && blanks.get(0).is(ZmItems.BLANKS.get(Denomination.TALER).get()), "four Taler blanks per silver sheet");
            helper.assertTrue(deployer.getRecipe(embossed) == null, "a punch stamp does nothing to coins");

            deployer.getPlayer().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.setBlock(spot, Blocks.AIR);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void certificateYieldsExactlyOneStamp(GameTestHelper helper) {
        MintRegistry registry = MintRegistry.get(helper.getLevel().getServer());
        UUID founder = UUID.randomUUID();
        MintRegistry.Mint mint = registry.found(founder, "Erzhausen").orElseThrow();
        helper.assertTrue(registry.found(founder, "Zweitstadt").isEmpty(), "a founder never gets a second mint");

        SealStampRecipe recipe = new SealStampRecipe(CraftingBookCategory.MISC);
        ItemStack certificate = ColonyCertificateItem.create(mint);
        ItemStack brass = new ItemStack(AllItems.BRASS_INGOT.get());
        ItemStack alloy = new ItemStack(AllItems.ANDESITE_ALLOY.get());
        ItemStack stamp = recipe.assemble(CraftingInput.of(3, 1, List.of(certificate, brass, alloy)), helper.getLevel().registryAccess());
        helper.assertTrue(stamp.is(ZmItems.SEAL_STAMP.get()) && mint.id().equals(stamp.get(ZmDataComponents.SEAL).mint()),
                "the stamp carries the colony's seal");
        helper.assertTrue(recipe.getRemainingItems(CraftingInput.of(3, 1, List.of(certificate, brass, alloy))).stream().allMatch(ItemStack::isEmpty),
                "the certificate is used up");
        helper.assertTrue(recipe.assemble(CraftingInput.of(3, 1, List.of(certificate, certificate.copy(), brass)), helper.getLevel().registryAccess()).isEmpty(),
                "two certificates do not craft");
        helper.assertTrue(recipe.assemble(CraftingInput.of(3, 1, List.of(new ItemStack(ZmItems.COLONY_CERTIFICATE.get()), brass, alloy)),
                helper.getLevel().registryAccess()).isEmpty(), "a blank certificate does not craft");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(Zahnmark.id("crafting/seal_stamp")).isPresent(), "the recipe is loaded");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void foundingAColonyHandsOutOneCertificate(GameTestHelper helper) {
        ServerPlayer founder = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "gruender"));
        founder.getInventory().clearContent();
        IColony colony = IMinecoloniesAPI.getInstance().getColonyManager()
                .createColony(helper.getLevel(), helper.absolutePos(new BlockPos(0, 1, 0)), founder, "Silberfurt", "");
        helper.assertTrue(colony != null, "the colony was created");
        helper.assertTrue(founder.getUUID().equals(colony.getPermissions().getOwner()), "the founder owns it");
        ColonyMints.grant(founder, colony);
        ColonyMints.grant(founder, colony);
        helper.assertTrue(founder.getInventory().countItem(ZmItems.COLONY_CERTIFICATE.get()) == 1,
                "founding hands out exactly one certificate");
        MintRegistry.Mint mint = MintRegistry.get(helper.getLevel().getServer()).byOwner(founder.getUUID()).orElseThrow();
        helper.assertTrue(mint.city().equals("Silberfurt"), "the mint is named after the colony");

        ServerPlayer officer = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "offizier"));
        officer.getInventory().clearContent();
        colony.getPermissions().addPlayer(officer.getGameProfile(), colony.getPermissions().getRank(IPermissions.OFFICER_RANK_ID));
        IColony second = IMinecoloniesAPI.getInstance().getColonyManager()
                .createColony(helper.getLevel(), helper.absolutePos(new BlockPos(0, 1, 0)).offset(2000, 0, 2000), officer, "Nebenan", "");
        helper.assertTrue(second != null, "the second colony was created");
        ColonyMints.grant(officer, second);
        helper.assertTrue(officer.getInventory().countItem(ZmItems.COLONY_CERTIFICATE.get()) == 0,
                "a member of another colony gets no certificate of their own");

        colony.setName("Goldfurt");
        ColonyMints.onRenamed(colony);
        helper.assertTrue(MintRegistry.get(helper.getLevel().getServer()).byId(mint.id()).orElseThrow().city().equals("Goldfurt"),
                "renaming the colony renames the mint");
        IMinecoloniesAPI.getInstance().getColonyManager().deleteColonyByDimension(second.getID(), false, second.getDimension());
        IMinecoloniesAPI.getInstance().getColonyManager().deleteColonyByDimension(colony.getID(), false, colony.getDimension());
        helper.succeed();
    }
}
