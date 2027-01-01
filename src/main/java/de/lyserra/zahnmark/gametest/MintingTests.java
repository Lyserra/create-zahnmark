package de.lyserra.zahnmark.gametest;

import com.simibubi.create.AllBlocks;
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
        MintRegistry.Mint mint = registry.create("Teststadt-" + UUID.randomUUID(), UUID.randomUUID()).orElseThrow();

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
        helper.assertTrue(Currency.authenticity(server, sealed) == Authenticity.COUNTERFEIT, "unverified seal is counterfeit");
        helper.assertTrue(Currency.legalValue(server, sealed) == 0, "counterfeit coin has no value");

        registry.setVerified(mint.id(), true);
        helper.assertTrue(Currency.authenticity(server, sealed) == Authenticity.GENUINE, "verified seal is genuine");
        helper.assertTrue(Currency.legalValue(server, sealed) == 1, "genuine Stüber is worth one");

        registry.remove(mint.id());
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
        MintRegistry.Mint first = registry.create("A-" + UUID.randomUUID(), UUID.randomUUID()).orElseThrow();
        MintRegistry.Mint second = registry.create("B-" + UUID.randomUUID(), UUID.randomUUID()).orElseThrow();

        ItemStack blank = new ItemStack(ZmItems.BLANKS.get(Denomination.DUKAT).get());
        ItemStack embossed = MintingLogic.result(new ItemStack(ZmItems.MOTIF_STAMP.get()), blank).orElseThrow();
        ItemStack sealed = MintingLogic.result(SealStampItem.create(first), embossed).orElseThrow();
        helper.assertTrue(MintingLogic.result(SealStampItem.create(second), sealed).isEmpty(), "second seal is refused");

        registry.remove(first.id());
        registry.remove(second.id());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void deployerSealsCoinsWithItsStamp(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        MintRegistry registry = MintRegistry.get(server);
        MintRegistry.Mint mint = registry.create("Werk-" + UUID.randomUUID(), UUID.randomUUID()).orElseThrow();
        registry.setVerified(mint.id(), true);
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
            registry.remove(mint.id());
            helper.setBlock(spot, Blocks.AIR);
            helper.succeed();
        });
    }
}
