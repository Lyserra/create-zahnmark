package de.lyserra.zahnmark.wallet;

import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.currency.Money;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

public class WalletItem extends Item {
    private final WalletTier tier;

    public WalletItem(WalletTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public WalletTier tier() {
        return tier;
    }

    /** Everything in a wallet was checked when it went in, so the plain coin value is the balance. */
    public static long balance(ItemStack wallet) {
        long sum = 0;
        for (ItemStack coin : wallet.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems()) {
            sum += Currency.denomination(coin).map(d -> Money.value(d, coin.getCount())).orElse(0L);
        }
        return sum;
    }

    /** Keeps wallets out of bundles and shulker boxes, where the death drop would miss them. */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : Inventory.SLOT_OFFHAND;
            WalletMenu.open(serverPlayer, new WalletLocator.InventorySlot(slot));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("zahnmark.wallet.balance", Money.format(balance(stack)))
                .withStyle(ChatFormatting.GRAY));
    }
}
