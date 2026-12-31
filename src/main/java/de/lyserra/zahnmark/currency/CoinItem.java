package de.lyserra.zahnmark.currency;

import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class CoinItem extends Item {
    private final Denomination denomination;

    public CoinItem(Denomination denomination, Properties properties) {
        super(properties);
        this.denomination = denomination;
    }

    public Denomination denomination() {
        return denomination;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("zahnmark.coin.value", Money.format(denomination.value()))
                .withStyle(ChatFormatting.GRAY));
        Minting minting = stack.get(ZmDataComponents.MINTING);
        if (minting == null) {
            return;
        }
        tooltip.add(Component.translatable("zahnmark.coin.motif", Component.translatable(minting.motif().translationKey()))
                .withStyle(ChatFormatting.GRAY));
        if (minting.seal().isEmpty()) {
            tooltip.add(Component.translatable("zahnmark.coin.unsealed").withStyle(ChatFormatting.RED));
        }
    }
}
