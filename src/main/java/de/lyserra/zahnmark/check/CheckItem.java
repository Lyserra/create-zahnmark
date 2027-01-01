package de.lyserra.zahnmark.check;

import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class CheckItem extends Item {
    public CheckItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CheckData check = stack.get(ZmDataComponents.CHECK);
        if (check == null) {
            return;
        }
        tooltip.add(Component.translatable("zahnmark.check.number", check.number()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal(Money.format(check.amount())).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("zahnmark.check.from", check.issuer(), check.iban()).withStyle(ChatFormatting.GRAY));
        tooltip.add((check.payee().isEmpty() ? Component.translatable("zahnmark.check.bearer")
                : Component.translatable("zahnmark.check.payee", check.payee())).withStyle(ChatFormatting.GRAY));
        if (!check.note().isEmpty()) {
            tooltip.add(Component.literal(check.note()).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (check.bounced()) {
            tooltip.add(Component.translatable("zahnmark.check.bounced").withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.translatable("zahnmark.check.redeem_hint").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
