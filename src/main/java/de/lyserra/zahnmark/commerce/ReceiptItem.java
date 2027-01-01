package de.lyserra.zahnmark.commerce;

import de.lyserra.zahnmark.bank.Iban;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class ReceiptItem extends Item {
    public ReceiptItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ReceiptData receipt = stack.get(ZmDataComponents.RECEIPT);
        if (receipt == null) {
            return;
        }
        tooltip.add(Component.literal(receipt.shop() + "  " + Iban.format(receipt.iban())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                .format(new Date(receipt.time()))).withStyle(ChatFormatting.DARK_GRAY));
        for (Position position : receipt.positions()) {
            tooltip.add(Component.literal(position.label() + ": " + Money.format(position.amount())));
        }
        tooltip.add(Component.translatable("zahnmark.receipt.total", Money.format(Position.total(receipt.positions())))
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(receipt.card() ? "zahnmark.receipt.card" : "zahnmark.receipt.cash")
                .withStyle(ChatFormatting.GRAY));
    }
}
