package de.lyserra.zahnmark.mint;

import de.lyserra.zahnmark.currency.Seal;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class SealStampItem extends Item {
    public SealStampItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(MintRegistry.Mint mint) {
        ItemStack stack = new ItemStack(ZmItems.SEAL_STAMP.get());
        stack.set(ZmDataComponents.SEAL, new Seal(mint.id(), mint.city()));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Seal seal = stack.get(ZmDataComponents.SEAL);
        tooltip.add(seal == null
                ? Component.translatable("zahnmark.seal_stamp.blank").withStyle(ChatFormatting.RED)
                : Component.translatable("zahnmark.seal_stamp.city", seal.city()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("zahnmark.seal_stamp.office").withStyle(ChatFormatting.DARK_GRAY));
    }
}
