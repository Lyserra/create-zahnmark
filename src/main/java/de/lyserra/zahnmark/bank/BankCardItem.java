package de.lyserra.zahnmark.bank;

import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class BankCardItem extends Item {
    public BankCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CardData card = stack.get(ZmDataComponents.CARD);
        if (card != null) {
            tooltip.add(Component.literal(Iban.format(card.iban())).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("zahnmark.card.number", CardData.shortId(card.id()))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
