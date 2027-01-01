package de.lyserra.zahnmark.mint;

import de.lyserra.zahnmark.currency.Motif;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class MotifStampItem extends Item {
    public MotifStampItem(Properties properties) {
        super(properties);
    }

    public static Motif motif(ItemStack stack) {
        return stack.getOrDefault(ZmDataComponents.MOTIF, Motif.SWORD);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            Motif next = motif(stack).next();
            stack.set(ZmDataComponents.MOTIF, next);
            player.displayClientMessage(Component.translatable("zahnmark.coin.motif",
                    Component.translatable(next.translationKey())), true);
            player.playSound(SoundEvents.UI_STONECUTTER_SELECT_RECIPE, 0.6f, 1.2f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("zahnmark.coin.motif", Component.translatable(motif(stack).translationKey()))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("zahnmark.motif_stamp.hint").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("zahnmark.stamp.deployer").withStyle(ChatFormatting.DARK_GRAY));
    }
}
