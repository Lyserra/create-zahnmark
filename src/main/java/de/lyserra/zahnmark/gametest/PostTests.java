package de.lyserra.zahnmark.gametest;

import com.mojang.authlib.GameProfile;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.currency.Denomination;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import de.lyserra.zahnmark.note.PrintingPressBlockEntity;
import de.lyserra.zahnmark.post.Address;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.items.IItemHandler;
import de.lyserra.zahnmark.post.MailTier;
import de.lyserra.zahnmark.post.ParcelItem;
import de.lyserra.zahnmark.post.ParcelSize;
import de.lyserra.zahnmark.post.Post;
import de.lyserra.zahnmark.post.PostBlockEntity;
import de.lyserra.zahnmark.post.PostRegistry;
import de.lyserra.zahnmark.registry.ZmBlocks;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import de.lyserra.zahnmark.tube.TubeNetwork;
import de.lyserra.zahnmark.tube.TubeStationBlockEntity;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Zahnmark.ID)
@PrefixGameTestTemplate(false)
public final class PostTests {
    private static ServerPlayer player(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        return player;
    }

    @GameTest(template = "empty", timeoutTicks = 1400)
    public static void mailNeedsStampsAndReachesOnlyItsRecipient(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        PostRegistry registry = PostRegistry.get(server);
        ServerPlayer sender = player(helper, "zm_sender");
        ServerPlayer recipient = player(helper, "zm_recipient");
        ServerPlayer nosy = player(helper, "zm_nosy");
        registry.remember(recipient.getUUID(), "zm_recipient");

        ItemStack parcel = new ItemStack(ZmItems.PARCELS.get(ParcelSize.SMALL).get());
        sender.setItemInHand(InteractionHand.MAIN_HAND, parcel);
        sender.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ZmItems.PARCELS.get(ParcelSize.LARGE).get()));
        parcel.use(helper.getLevel(), sender, InteractionHand.MAIN_HAND);
        helper.assertTrue(ParcelItem.contents(parcel).isEmpty(), "parcels do not go into parcels");
        for (int i = 0; i < 4; i++) {
            sender.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND, 1 + i));
            parcel.use(helper.getLevel(), sender, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(ParcelItem.contents(parcel).size() == 3 && sender.getOffhandItem().getCount() == 4,
                "a small parcel holds three stacks, the fourth stays out");
        sender.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

        helper.assertTrue(Post.send(sender, parcel, "zm_nobody", MailTier.EXPRESS) == Post.Outcome.UNKNOWN_RECIPIENT,
                "the recipient must be known");
        helper.assertTrue(Post.send(sender, parcel, "zm_recipient", MailTier.EXPRESS) == Post.Outcome.NOT_FRANKED
                && !parcel.isEmpty(), "no stamps, no delivery");
        sender.getInventory().add(new ItemStack(ZmItems.STAMPS.get(MailTier.NORMAL).get(), 12));
        sender.getInventory().add(new ItemStack(ZmItems.STAMPS.get(MailTier.FAST).get(), 2));
        helper.assertTrue(Post.send(sender, parcel, "zm_recipient", MailTier.EXPRESS) == Post.Outcome.NOT_FRANKED,
                "slower stamps do not pay for express");
        sender.getInventory().add(new ItemStack(ZmItems.STAMPS.get(MailTier.EXPRESS).get(), 3));
        ItemStack large = new ItemStack(ZmItems.PARCELS.get(ParcelSize.LARGE).get());
        helper.assertTrue(Post.stampsNeeded(parcel) == 1 && Post.stampsNeeded(large) == 3, "bigger parcels need more stamps");
        helper.assertTrue(Post.send(sender, parcel, "zm_recipient", MailTier.EXPRESS) == Post.Outcome.SENT && parcel.isEmpty()
                && Post.stamps(sender, MailTier.EXPRESS) == 2 && Post.stamps(sender, MailTier.NORMAL) == 12,
                "one express stamp is used up");
        helper.assertTrue(registry.waiting(recipient.getUUID()) == 1, "express arrives at once");

        ItemStack letter = new ItemStack(ZmItems.SEALED_LETTER.get());
        letter.set(ZmDataComponents.ADDRESS, new Address("zm_sender", recipient.getUUID(), "zm_recipient"));
        letter.set(ZmDataComponents.LETTER_TEXT, "Hallo");
        sender.setItemInHand(InteractionHand.MAIN_HAND, letter);
        helper.assertTrue(Post.send(sender, letter, "zm_nosy", MailTier.FAST) == Post.Outcome.SENT
                && registry.waiting(recipient.getUUID()) == 1 && registry.load(recipient.getUUID()) == 2
                && registry.load(nosy.getUUID()) == 0, "a letter travels to whom it was written for, and takes its time");

        BlockPos spot = new BlockPos(0, 1, 0);
        helper.setBlock(spot, ZmBlocks.MAILBOX.get());
        PostBlockEntity box = (PostBlockEntity) helper.getBlockEntity(spot);
        box.setOwner(recipient.getUUID());
        registry.setMailbox(recipient.getUUID(), GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(spot)));
        box.open(nosy);
        helper.assertTrue(registry.waiting(recipient.getUUID()) == 1 && nosy.getInventory().isEmpty(),
                "a stranger gets nothing out of the mailbox");
        helper.setBlock(spot.above(), ZmBlocks.POST_OFFICE.get());
        ((PostBlockEntity) helper.getBlockEntity(spot.above())).request(recipient, "collect", "", 0);
        helper.assertTrue(registry.waiting(recipient.getUUID()) == 1, "with a mailbox, mail is not handed out at the counter");
        box.open(recipient);
        ItemStack received = recipient.getInventory().getItem(0);
        helper.assertTrue(received.getItem() instanceof ParcelItem && registry.waiting(recipient.getUUID()) == 0,
                "the owner takes the parcel out");

        nosy.setItemInHand(InteractionHand.MAIN_HAND, received.copy());
        nosy.getMainHandItem().use(helper.getLevel(), nosy, InteractionHand.MAIN_HAND);
        helper.assertTrue(nosy.getInventory().countItem(Items.DIAMOND) == 0, "nobody else can open it");
        recipient.getInventory().clearContent();
        recipient.setItemInHand(InteractionHand.MAIN_HAND, received);
        received.use(helper.getLevel(), recipient, InteractionHand.MAIN_HAND);
        helper.assertTrue(recipient.getInventory().countItem(Items.DIAMOND) == 6
                && recipient.getInventory().countItem(ZmItems.PARCELS.get(ParcelSize.SMALL).get()) == 0,
                "the recipient unpacks everything, once");

        helper.runAfterDelay(MailTier.FAST.ticks() + 25, () -> {
            helper.assertTrue(registry.waiting(recipient.getUUID()) == 1, "the letter arrives after its delivery time");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void tubesCarryPaperAndMoneyBetweenJoinedStations(GameTestHelper helper) {
        ServerPlayer clerk = player(helper, "zm_clerk");
        BlockPos from = new BlockPos(0, 1, 0);
        BlockPos to = new BlockPos(2, 1, 0);
        helper.setBlock(from, ZmBlocks.TUBE_STATION.get());
        helper.setBlock(to, ZmBlocks.TUBE_STATION.get());
        helper.setBlock(from.above(), ZmBlocks.PNEUMATIC_TUBE.get());
        helper.setBlock(to.above(), ZmBlocks.PNEUMATIC_TUBE.get());
        TubeStationBlockEntity source = (TubeStationBlockEntity) helper.getBlockEntity(from);
        TubeStationBlockEntity target = (TubeStationBlockEntity) helper.getBlockEntity(to);
        target.setOwner(clerk.getUUID());
        BlockPos targetPos = helper.absolutePos(to);

        clerk.setItemInHand(InteractionHand.MAIN_HAND, Currency.circulating(Denomination.TALER, 5));
        helper.assertTrue(TubeNetwork.reachable(helper.getLevel(), helper.absolutePos(from)).isEmpty()
                && !source.send(clerk, targetPos) && clerk.getMainHandItem().getCount() == 5, "a gap in the tube stops everything");
        helper.setBlock(new BlockPos(1, 2, 0), ZmBlocks.PNEUMATIC_TUBE.get());
        helper.assertTrue(TubeNetwork.reachable(helper.getLevel(), helper.absolutePos(from)).getOrDefault(targetPos, 0) == 3,
                "three joined tubes reach the other station");
        clerk.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ZmItems.PARCELS.get(ParcelSize.SMALL).get()));
        helper.assertTrue(source.send(clerk, targetPos) && clerk.getMainHandItem().isEmpty()
                && target.arrived().getStackInSlot(0).getCount() == 5, "money travels");
        helper.assertTrue(!source.send(clerk, targetPos) && !clerk.getOffhandItem().isEmpty(), "parcels do not fit");
        ServerPlayer nosy = player(helper, "zm_tube_nosy");
        target.request(nosy, "take", "", 0);
        helper.assertTrue(target.arrived().getStackInSlot(0).getCount() == 5, "only the owner empties a station");
        clerk.getInventory().clearContent();
        target.request(clerk, "take", "", 0);
        helper.assertTrue(clerk.getInventory().countItem(ZmItems.COINS.get(Denomination.TALER).get()) == 5
                && target.arrived().getStackInSlot(0).isEmpty(), "the owner does");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void pressPrintsStampSheetsWithTheRightInk(GameTestHelper helper) {
        BlockPos spot = new BlockPos(1, 1, 1);
        helper.setBlock(spot, ZmBlocks.PRINTING_PRESS.get());
        PrintingPressBlockEntity press = (PrintingPressBlockEntity) helper.getBlockEntity(spot);
        ServerPlayer printer = player(helper, "zm_printer");
        ItemStack plate = new ItemStack(ZmItems.STAMP_PLATES.get(MailTier.FAST).get());
        press.useItem(printer, plate);
        press.useItem(printer, new ItemStack(ZmItems.PRINTING_INK.get()));
        IItemHandler top = press.handler(Direction.UP);
        IItemHandler bottom = press.handler(Direction.DOWN);
        helper.assertTrue(!top.insertItem(0, new ItemStack(Items.PAPER), false).isEmpty(), "plain paper is not stamp paper");
        top.insertItem(0, new ItemStack(ZmItems.STAMP_PAPER.get(), 2), false);
        helper.setBlock(spot.south(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(CreativeMotorBlock.FACING, Direction.NORTH));
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(bottom.getStackInSlot(0).isEmpty() && top.getStackInSlot(0).getCount() == 2,
                    "green ink does not print priority stamps");
            press.useItem(printer, new ItemStack(ZmItems.STAMP_INKS.get(MailTier.FAST).get()));
            helper.runAfterDelay(150, () -> {
                helper.assertTrue(bottom.getStackInSlot(0).is(ZmItems.STAMP_SHEETS.get(MailTier.FAST).get())
                        && bottom.getStackInSlot(0).getCount() == 2, "two sheets are printed with red ink");
                helper.succeed();
            });
        });
    }
}
