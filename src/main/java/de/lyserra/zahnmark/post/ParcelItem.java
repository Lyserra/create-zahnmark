package de.lyserra.zahnmark.post;

import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/**
 * A box for the post. Packed without a screen: what is in the other hand goes in, sneaking takes the last
 * item out. Once addressed it stays shut until its recipient opens it.
 */
public class ParcelItem extends Item {
    private final ParcelSize size;

    public ParcelItem(ParcelSize size, Properties properties) {
        super(properties);
        this.size = size;
    }

    public ParcelSize size() {
        return size;
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    public static List<ItemStack> contents(ItemStack parcel) {
        List<ItemStack> items = new ArrayList<>();
        parcel.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemsCopy().forEach(items::add);
        return items;
    }

    private static void store(ItemStack parcel, List<ItemStack> items) {
        if (items.isEmpty()) {
            parcel.remove(DataComponents.CONTAINER);
        } else {
            parcel.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        }
    }

    private static boolean packable(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem().canFitInsideContainerItems()
                && !stack.has(DataComponents.CONTAINER) && !stack.has(DataComponents.BUNDLE_CONTENTS);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack parcel = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer) || parcel.getCount() != 1) {
            return InteractionResultHolder.sidedSuccess(parcel, level.isClientSide);
        }
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack other = player.getItemInHand(otherHand);
        List<ItemStack> items = contents(parcel);
        Address address = parcel.get(ZmDataComponents.ADDRESS);
        if (address != null) {
            if (!address.recipient().equals(player.getUUID())) {
                player.displayClientMessage(Component.translatable("zahnmark.post.not_yours", address.recipientName()), true);
                return InteractionResultHolder.fail(parcel);
            }
            player.setItemInHand(hand, ItemStack.EMPTY);
            items.forEach(player.getInventory()::placeItemBackInInventory);
            return InteractionResultHolder.success(ItemStack.EMPTY);
        }
        if (player.isShiftKeyDown()) {
            if (!items.isEmpty()) {
                ItemStack last = items.remove(items.size() - 1);
                store(parcel, items);
                player.getInventory().placeItemBackInInventory(last);
            }
        } else if (packable(other) && items.size() < size.slots()) {
            items.add(other.copy());
            player.setItemInHand(otherHand, ItemStack.EMPTY);
            store(parcel, items);
        } else {
            player.displayClientMessage(Component.translatable(items.size() >= size.slots()
                    ? "zahnmark.parcel.full" : "zahnmark.parcel.hint"), true);
        }
        return InteractionResultHolder.success(parcel);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Address address = stack.get(ZmDataComponents.ADDRESS);
        String postmark = stack.get(ZmDataComponents.POSTMARK);
        if (postmark != null) {
            tooltip.add(Component.translatable("zahnmark.post.franked",
                    Component.translatable("zahnmark.post.tier." + postmark)).withStyle(ChatFormatting.DARK_RED));
        }
        int used = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).getSlots();
        if (address != null) {
            tooltip.add(Component.translatable("zahnmark.post.from_to", address.sender(), address.recipientName())
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("zahnmark.post.sealed_hint").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("zahnmark.parcel.slots", used, size.slots()).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("zahnmark.parcel.hint").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
