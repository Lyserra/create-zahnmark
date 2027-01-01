package de.lyserra.zahnmark.check;

import de.lyserra.zahnmark.bank.Result;
import de.lyserra.zahnmark.commerce.InvoiceData;
import de.lyserra.zahnmark.commerce.InvoiceRegistry;
import de.lyserra.zahnmark.device.HeldDevice;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import de.lyserra.zahnmark.registry.ZmDataComponents;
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

public class CheckbookItem extends Item implements HeldDevice {
    public CheckbookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack book = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            if (book.has(ZmDataComponents.CHECKBOOK)) {
                show(serverPlayer, book, player.getItemInHand(hand == InteractionHand.MAIN_HAND
                        ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND), "");
            } else {
                player.displayClientMessage(Component.translatable("zahnmark.checkbook.blank"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(book, level.isClientSide);
    }

    private static long openInvoice(ServerPlayer player, ItemStack other) {
        InvoiceData invoice = other.get(ZmDataComponents.INVOICE);
        InvoiceRegistry.Entry entry = invoice == null ? null : InvoiceRegistry.get(player.server).find(invoice.id());
        return entry == null || entry.paid() ? 0 : entry.total();
    }

    private static void show(ServerPlayer player, ItemStack book, ItemStack other, String messageKey) {
        CheckbookData data = book.get(ZmDataComponents.CHECKBOOK);
        CompoundTag view = new CompoundTag();
        view.putString("iban", data == null ? "" : data.iban());
        view.putInt("leaves", data == null ? 0 : data.leaves());
        view.putLong("invoice", openInvoice(player, other));
        view.putString("message", messageKey);
        DeviceViewPayload.send(player, BlockPos.ZERO, "checkbook", view);
    }

    @Override
    public void request(ServerPlayer player, ItemStack held, ItemStack otherHand, String action, String text,
                        String extra, long number) {
        if (!action.equals("sign")) {
            return;
        }
        String[] fields = extra.split("\n", 2);
        boolean attach = number == 1;
        String payeeName = fields[0].strip();
        ServerPlayer payee = payeeName.isEmpty() ? null : player.server.getPlayerList().getPlayerByName(payeeName);
        Result result = !payeeName.isEmpty() && payee == null ? Result.UNKNOWN_PLAYER
                : CheckActions.write(player, held, text, Optional.ofNullable(payee).map(ServerPlayer::getGameProfile),
                fields.length > 1 ? fields[1] : "", attach ? otherHand : ItemStack.EMPTY);
        show(player, held, otherHand, result.translationKey());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CheckbookData data = stack.get(ZmDataComponents.CHECKBOOK);
        if (data == null) {
            tooltip.add(Component.translatable("zahnmark.checkbook.blank").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(Component.literal(data.iban()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("zahnmark.checkbook.leaves", data.leaves()).withStyle(ChatFormatting.GRAY));
    }
}
