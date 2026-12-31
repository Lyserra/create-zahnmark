package de.lyserra.zahnmark.gametest;

import com.simibubi.create.AllItems;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.currency.Authenticity;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.currency.Denomination;
import de.lyserra.zahnmark.currency.Motif;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.mint.SealStampItem;
import de.lyserra.zahnmark.mint.press.MintingLogic;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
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

        ItemStack blanks = MintingLogic.result(new ItemStack(ZmItems.PUNCH_STAMP.get()), new ItemStack(AllItems.BRASS_SHEET.get()))
                .orElseThrow();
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
        ItemStack punch = new ItemStack(ZmItems.PUNCH_STAMP.get());
        ItemStack motifStamp = new ItemStack(ZmItems.MOTIF_STAMP.get());
        ItemStack coin = Currency.circulating(Denomination.TALER, 1);

        helper.assertTrue(MintingLogic.result(punch, new ItemStack(Items.IRON_INGOT)).isEmpty(), "punch ignores ingots");
        helper.assertTrue(MintingLogic.result(punch, coin).isEmpty(), "punch ignores coins");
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
}
