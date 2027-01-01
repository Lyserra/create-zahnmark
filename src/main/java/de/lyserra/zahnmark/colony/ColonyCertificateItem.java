package de.lyserra.zahnmark.colony;

import de.lyserra.zahnmark.currency.Seal;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Handed out once per founder; crafting consumes it, so each colony ends up with exactly one currency stamp. */
public class ColonyCertificateItem extends Item {
    public ColonyCertificateItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(MintRegistry.Mint mint) {
        ItemStack stack = new ItemStack(ZmItems.COLONY_CERTIFICATE.get());
        stack.set(ZmDataComponents.SEAL, new Seal(mint.id(), mint.city()));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Seal seal = stack.get(ZmDataComponents.SEAL);
        if (seal == null) {
            tooltip.add(Component.translatable("zahnmark.certificate.blank").withStyle(ChatFormatting.RED));
            return;
        }
        tooltip.add(Component.translatable("zahnmark.certificate.city", seal.city()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("zahnmark.certificate.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
