package de.lyserra.zahnmark.post;

import de.lyserra.zahnmark.device.HeldDevice;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Letter paper to write on, the sealed envelope it becomes, and the letter its recipient takes out. */
public class LetterItem extends Item implements HeldDevice {
    public static final int MAX_TEXT = 400;

    public enum Stage {
        PAPER, SEALED, OPENED
    }

    private final Stage stage;

    public LetterItem(Stage stage, Properties properties) {
        super(properties);
        this.stage = stage;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        Address address = stack.get(ZmDataComponents.ADDRESS);
        if (stage == Stage.PAPER) {
            view(serverPlayer, "letter_write", "", null, "");
        } else if (address == null) {
            return InteractionResultHolder.pass(stack);
        } else if (stage == Stage.SEALED && !address.recipient().equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable("zahnmark.post.not_yours", address.recipientName()), true);
        } else {
            String text = stack.getOrDefault(ZmDataComponents.LETTER_TEXT, "");
            if (stage == Stage.SEALED) {
                ItemStack opened = new ItemStack(ZmItems.OPENED_LETTER.get());
                opened.set(ZmDataComponents.ADDRESS, address);
                opened.set(ZmDataComponents.LETTER_TEXT, text);
                player.setItemInHand(hand, opened);
            }
            view(serverPlayer, "letter_read", text, address, "");
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    private static void view(ServerPlayer player, String screen, String text, Address address, String messageKey) {
        CompoundTag data = new CompoundTag();
        data.putString("text", text);
        if (address != null) {
            data.putString("sender", address.sender());
            data.putString("recipient", address.recipientName());
        }
        data.putString("message", messageKey);
        DeviceViewPayload.send(player, BlockPos.ZERO, screen, data);
    }

    @Override
    public void request(ServerPlayer player, ItemStack held, ItemStack otherHand, String action, String text,
                        String extra, long number) {
        if (stage != Stage.PAPER || !action.equals("seal")) {
            return;
        }
        String body = text.strip();
        Optional<PostRegistry.Known> recipient = PostRegistry.get(player.server).resolve(player.server, extra);
        if (recipient.isEmpty() || body.isEmpty() || body.length() > MAX_TEXT) {
            view(player, "letter_write", text, null,
                    recipient.isEmpty() ? "zahnmark.post.unknown_recipient" : "zahnmark.post.empty_letter");
            return;
        }
        ItemStack letter = new ItemStack(ZmItems.SEALED_LETTER.get());
        letter.set(ZmDataComponents.ADDRESS, new Address(player.getGameProfile().getName(), recipient.get().id(),
                recipient.get().name()));
        letter.set(ZmDataComponents.LETTER_TEXT, body);
        held.shrink(1);
        player.getInventory().placeItemBackInInventory(letter);
        view(player, "letter_read", body, letter.get(ZmDataComponents.ADDRESS), "zahnmark.post.sealed");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Address address = stack.get(ZmDataComponents.ADDRESS);
        String postmark = stack.get(ZmDataComponents.POSTMARK);
        if (postmark != null) {
            tooltip.add(Component.translatable("zahnmark.post.franked",
                    Component.translatable("zahnmark.post.tier." + postmark)).withStyle(ChatFormatting.DARK_RED));
        }
        if (address != null) {
            tooltip.add(Component.translatable("zahnmark.post.from_to", address.sender(), address.recipientName())
                    .withStyle(ChatFormatting.GRAY));
        }
        if (stage == Stage.SEALED) {
            tooltip.add(Component.translatable("zahnmark.post.sealed_hint").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
