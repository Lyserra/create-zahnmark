package de.lyserra.zahnmark.commerce;

import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class InvoiceItem extends Item {
    public InvoiceItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            InvoiceActions.show(serverPlayer, hand, "");
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        InvoiceData invoice = stack.get(ZmDataComponents.INVOICE);
        if (invoice != null) {
            tooltip.add(Component.translatable("zahnmark.invoice.from_to", invoice.issuer(), invoice.recipient())
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("zahnmark.receipt.total", Money.format(Position.total(invoice.positions())))
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable(invoice.paid() ? "zahnmark.invoice.paid" : "zahnmark.invoice.open")
                    .withStyle(invoice.paid() ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
    }
}
