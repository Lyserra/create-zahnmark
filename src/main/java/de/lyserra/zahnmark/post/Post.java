package de.lyserra.zahnmark.post;

import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Sending, delivering and collecting mail. */
public final class Post {
    public enum Outcome {
        SENT, NOTHING_TO_SEND, UNKNOWN_RECIPIENT, NOT_FRANKED, BOX_FULL;

        public String translationKey() {
            return "zahnmark.post." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final int LETTER_STAMPS = 1;

    private Post() {
    }

    public static boolean isMail(ItemStack stack) {
        return stack.is(ZmItems.SEALED_LETTER.get()) || (stack.getItem() instanceof ParcelItem && stack.getCount() == 1
                && !stack.has(ZmDataComponents.ADDRESS));
    }

    public static ItemStack heldMail(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (isMail(player.getItemInHand(hand))) {
                return player.getItemInHand(hand);
            }
        }
        return ItemStack.EMPTY;
    }

    public static int stampsNeeded(ItemStack mail) {
        return mail.getItem() instanceof ParcelItem parcel ? parcel.size().stamps() : LETTER_STAMPS;
    }

    public static int stamps(ServerPlayer player, MailTier tier) {
        return player.getInventory().countItem(ZmItems.STAMPS.get(tier).get());
    }

    /** Franks the mail with stamps from the sender's inventory and hands it to the post. */
    public static Outcome send(ServerPlayer player, ItemStack mail, String recipientName, MailTier tier) {
        if (!isMail(mail)) {
            return Outcome.NOTHING_TO_SEND;
        }
        PostRegistry registry = PostRegistry.get(player.server);
        Address address = mail.get(ZmDataComponents.ADDRESS);
        if (address == null) {
            Optional<PostRegistry.Known> recipient = registry.resolve(player.server, recipientName);
            if (recipient.isEmpty()) {
                return Outcome.UNKNOWN_RECIPIENT;
            }
            address = new Address(player.getGameProfile().getName(), recipient.get().id(), recipient.get().name());
        }
        int needed = stampsNeeded(mail);
        if (stamps(player, tier) < needed) {
            return Outcome.NOT_FRANKED;
        }
        ItemStack sent = mail.copyWithCount(1);
        sent.set(ZmDataComponents.ADDRESS, address);
        sent.set(ZmDataComponents.POSTMARK, tier.id());
        if (!registry.send(address.recipient(), sent, player.server.overworld().getGameTime() + tier.ticks())) {
            return Outcome.BOX_FULL;
        }
        mail.shrink(1);
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize() && needed > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(ZmItems.STAMPS.get(tier).get())) {
                int used = Math.min(needed, stack.getCount());
                stack.shrink(used);
                needed -= used;
            }
        }
        deliver(player.server);
        return Outcome.SENT;
    }

    public static int collect(ServerPlayer player) {
        List<ItemStack> mail = PostRegistry.get(player.server).collect(player.getUUID());
        mail.forEach(player.getInventory()::placeItemBackInInventory);
        return mail.size();
    }

    private static void deliver(MinecraftServer server) {
        for (UUID recipient : PostRegistry.get(server).deliver(server.overworld().getGameTime())) {
            ServerPlayer player = server.getPlayerList().getPlayer(recipient);
            if (player != null) {
                player.displayClientMessage(Component.translatable("zahnmark.post.arrived").withStyle(ChatFormatting.GOLD), false);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 == 0) {
            deliver(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PostRegistry registry = PostRegistry.get(player.server);
            registry.remember(player.getUUID(), player.getGameProfile().getName());
            if (registry.waiting(player.getUUID()) > 0) {
                player.displayClientMessage(Component.translatable("zahnmark.post.arrived").withStyle(ChatFormatting.GOLD), false);
            }
        }
    }
}
