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
import de.lyserra.zahnmark.mint.office.MintOfficeBlock;
import de.lyserra.zahnmark.mint.office.MintOfficeLogic;
import de.lyserra.zahnmark.note.NoteItem;
import de.lyserra.zahnmark.note.NoteValue;
import de.lyserra.zahnmark.mint.office.MintOfficeBlockEntity;
import de.lyserra.zahnmark.registry.ZmBlocks;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.items.IItemHandler;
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

        ItemStack sealed = MintingLogic.seal(mint.id(), embossed).orElseThrow();
        helper.assertTrue(Currency.authenticity(server, sealed) == Authenticity.GENUINE, "a colony's seal is genuine");
        helper.assertTrue(Currency.legalValue(server, sealed) == 1, "genuine Stüber is worth one");

        ItemStack forged = MintingLogic.seal(UUID.randomUUID(), embossed).orElseThrow();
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
        ItemStack sealed = MintingLogic.seal(first.id(), embossed).orElseThrow();
        helper.assertTrue(MintingLogic.seal(second.id(), sealed).isEmpty(), "second seal is refused");

        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void deployerEmbossesButNeverSeals(GameTestHelper helper) {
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
            helper.assertTrue(deployer.getRecipe(embossed) == null, "a deployer cannot seal, only the mint office can");

            deployer.getPlayer().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ZmItems.MOTIF_STAMP.get()));
            var recipe = deployer.getRecipe(new ItemStack(ZmItems.BLANKS.get(Denomination.TALER).get()));
            helper.assertTrue(recipe != null, "a deployer holding a motif stamp embosses blanks");
            List<ItemStack> results = RecipeApplier.applyRecipeOn(helper.getLevel(),
                    new ItemStack(ZmItems.BLANKS.get(Denomination.TALER).get()), recipe.value(), true);
            helper.assertTrue(results.size() == 1 && Currency.legalValue(server, results.get(0)) == 0,
                    "the result is one coin that is not money yet");
            helper.assertTrue(deployer.getRecipe(Currency.circulating(Denomination.TALER, 1)) == null,
                    "finished coins are left alone");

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

    @GameTest(template = EMPTY, timeoutTicks = 200, batch = "office")
    public static void mintOfficeSealsCoinsAndKeepsStrangersOut(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        MintRegistry registry = MintRegistry.get(server);
        ServerPlayer owner = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "stadtherr"));
        ServerPlayer stranger = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "fremder"));
        BlockPos spot = new BlockPos(0, 1, 0);
        owner.getInventory().clearContent();
        IColony colony = IMinecoloniesAPI.getInstance().getColonyManager()
                .createColony(helper.getLevel(), helper.absolutePos(spot), owner, "Amtsstadt", "");
        ColonyMints.grant(owner, colony);
        MintRegistry.Mint mint = registry.byOwner(owner.getUUID()).orElseThrow();
        MintRegistry.Mint elsewhere = registry.found(stranger.getUUID(), "Anderswo").orElseThrow();
        helper.setBlock(spot, ZmBlocks.MINT_OFFICE.get());
        MintOfficeBlockEntity office = (MintOfficeBlockEntity) helper.getBlockEntity(spot);
        BlockPos at = helper.absolutePos(spot);
        helper.assertTrue(MintOfficeBlock.mayBreak(helper.getLevel(), at, stranger), "an empty office belongs to nobody");

        ItemStack forgedStamp = SealStampItem.create(new MintRegistry.Mint(UUID.randomUUID(), "Nirgendwo", UUID.randomUUID()));
        office.useItem(stranger, forgedStamp);
        helper.assertTrue(!office.hasSeal() && forgedStamp.getCount() == 1, "a stamp of no colony is refused");
        ItemStack foreign = SealStampItem.create(elsewhere);
        office.useItem(stranger, foreign);
        helper.assertTrue(!office.hasSeal(), "a city cannot seal an office outside its own colony");
        ItemStack stamp = SealStampItem.create(mint);
        office.useItem(stranger, stamp);
        helper.assertTrue(!office.hasSeal(), "only the city's officials install its seal");
        office.useItem(owner, stamp);
        helper.assertTrue(office.hasSeal() && stamp.isEmpty(), "the seal goes into the office");
        helper.assertTrue(!MintOfficeBlock.mayBreak(helper.getLevel(), at, stranger), "strangers cannot take it apart");
        helper.assertTrue(MintOfficeBlock.mayBreak(helper.getLevel(), at, owner), "the city's owner can");

        ItemStack embossed = MintingLogic.result(new ItemStack(ZmItems.MOTIF_STAMP.get()),
                new ItemStack(ZmItems.BLANKS.get(Denomination.TALER).get())).orElseThrow();
        embossed.setCount(3);
        IItemHandler top = office.handler(Direction.UP);
        IItemHandler bottom = office.handler(Direction.DOWN);
        IItemHandler side = office.handler(Direction.NORTH);
        helper.assertTrue(top.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1
                && top.insertItem(0, NoteItem.sealed(NoteValue.TEN, elsewhere.id(), null, 1), false).getCount() == 1,
                "nothing that cannot be worked on gets in");
        helper.assertTrue(top.insertItem(0, embossed, false).isEmpty(), "work goes in at the top");
        helper.assertTrue(top.extractItem(0, 64, true).isEmpty() && bottom.insertItem(0, embossed.copy(), true).getCount() == 3,
                "nothing comes out of the top or goes into the bottom");
        helper.assertTrue(side.insertItem(0, Currency.circulating(Denomination.DUKAT, 2), false).isEmpty()
                && registry.treasury(mint.id()).cover() == 2000, "coins through the side become cover");
        helper.assertTrue(side.insertItem(0, embossed.copy(), false).getCount() == 3, "unsealed coins are no cover");
        ItemStack raw = MintingLogic.result(new ItemStack(ZmItems.MOTIF_STAMP.get()),
                new ItemStack(ZmItems.RAW_NOTES.get(NoteValue.TEN).get())).orElseThrow();
        helper.assertTrue(Currency.legalValue(server, raw) == 0, "a raw note is worth nothing");
        helper.assertTrue(MintOfficeLogic.process(server, mint, raw, true).isEmpty(), "no note without cover");
        registry.addCover(mint.id(), NoteValue.TEN.value());
        ItemStack note = MintOfficeLogic.process(server, mint, raw, false).orElseThrow().get(0);
        helper.assertTrue(Currency.legalValue(server, note) == NoteValue.TEN.value()
                && note.get(ZmDataComponents.MOTIF) == raw.get(ZmDataComponents.MOTIF)
                && registry.treasury(mint.id()).cover() == 2000
                && registry.treasury(mint.id()).backing() == NoteValue.TEN.value(), "the cover now backs the note");
        helper.assertTrue(MintOfficeLogic.process(server, mint,
                NoteItem.sealed(NoteValue.TEN, UUID.randomUUID(), null, 1), false).isEmpty(), "foreign notes are not redeemed");
        List<ItemStack> back = MintOfficeLogic.process(server, mint, note, false).orElseThrow();
        helper.assertTrue(back.size() == 1 && Currency.legalValue(server, back.get(0)) == NoteValue.TEN.value()
                && registry.treasury(mint.id()).backing() == 0, "the note turns back into its coins");
        helper.assertTrue(MintOfficeLogic.process(server, mint, note, false).isEmpty(), "but only while backing is left");

        var ledger = de.lyserra.zahnmark.bank.Bank.get(server);
        String cityIban = registry.treasury(mint.id()).iban();
        helper.assertTrue(ledger.find(cityIban).isPresent(), "sealing the office opens the city account");
        office.request(stranger, "tax", "", 100);
        helper.assertTrue(registry.treasury(mint.id()).taxPermille() == 0, "strangers set no taxes");
        office.request(owner, "tax", "", 100);
        String shop = ledger.open(stranger.getUUID(), "fremder", "Laden", 3, new java.util.Random()).account().iban();
        helper.setBlock(spot.east(), ZmBlocks.CASH_REGISTER.get());
        var register = (de.lyserra.zahnmark.commerce.CashRegisterBlockEntity) helper.getBlockEntity(spot.east());
        register.setOwner(stranger.getUUID());
        register.setIban(shop);
        register.addPosition(new de.lyserra.zahnmark.commerce.Position("Brot", 100));
        ServerPlayer customer = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "kunde"));
        customer.getInventory().clearContent();
        customer.setPos(helper.absolutePos(spot.east()).getCenter());
        customer.getInventory().add(Currency.circulating(Denomination.TALER, 1));
        de.lyserra.zahnmark.commerce.RegisterActions.handle(new de.lyserra.zahnmark.network.RegisterActionPayload(
                helper.absolutePos(spot.east()), de.lyserra.zahnmark.network.RegisterActionPayload.Action.PAY_CASH, "", 100), customer);
        helper.assertTrue(ledger.find(shop).orElseThrow().balance() == 90 && ledger.find(cityIban).orElseThrow().balance() == 10,
                "a tenth of the sale goes to the city");

        helper.setBlock(spot.south(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(com.simibubi.create.content.kinetics.motor.CreativeMotorBlock.FACING, Direction.NORTH));
        helper.runAfterDelay(150, () -> {
            ItemStack out = bottom.extractItem(0, 64, false);
            helper.assertTrue(out.getCount() == 3 && Currency.legalValue(server, out) == 300, "three genuine Taler come out");
            helper.assertTrue(top.getStackInSlot(0).isEmpty(), "the input is used up");

            office.request(stranger, "withdraw_cover", "1d", 0);
            helper.assertTrue(registry.treasury(mint.id()).cover() == 2000, "strangers cannot take cover");
            owner.getInventory().clearContent();
            office.request(owner, "withdraw_cover", "1d", 0);
            helper.assertTrue(registry.treasury(mint.id()).cover() == 1000
                    && owner.getInventory().countItem(ZmItems.COINS.get(Denomination.DUKAT).get()) == 1, "the owner can");
            office.request(owner, "withdraw_cover", "5d", 0);
            helper.assertTrue(registry.treasury(mint.id()).cover() == 1000, "never more than there is");
            helper.setBlock(spot, Blocks.AIR);
            helper.assertTrue(registry.treasury(mint.id()).cover() == 1000, "cover survives the office");
            IMinecoloniesAPI.getInstance().getColonyManager().deleteColonyByDimension(colony.getID(), false, colony.getDimension());
            helper.succeed();
        });
    }
}
