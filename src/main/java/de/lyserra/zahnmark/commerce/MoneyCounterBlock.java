package de.lyserra.zahnmark.commerce;

import de.lyserra.zahnmark.block.FacingBlock;

import de.lyserra.zahnmark.currency.CoinItem;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.wallet.WalletItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Counts money without taking it: the held coins or wallet, or with an empty hand everything carried. */
public class MoneyCounterBlock extends FacingBlock {
    public MoneyCounterBlock(Properties properties) {
        super(properties);
    }

    private record Count(long value, int invalidCoins) {
        Count plus(Count other) {
            return new Count(value + other.value, invalidCoins + other.invalidCoins);
        }
    }

    private static Count count(ServerPlayer player, ItemStack stack) {
        if (stack.getItem() instanceof WalletItem) {
            return new Count(WalletItem.balance(stack), 0);
        }
        if (stack.getItem() instanceof CoinItem) {
            long value = Currency.legalValue(player.server, stack);
            return new Count(value, value > 0 ? 0 : stack.getCount());
        }
        return new Count(0, 0);
    }

    private static void report(ServerPlayer player, Count count) {
        player.displayClientMessage(count.invalidCoins > 0
                ? Component.translatable("zahnmark.money_counter.result_invalid", Money.format(count.value), count.invalidCoins)
                : Component.translatable("zahnmark.money_counter.result", Money.format(count.value)), true);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof CoinItem) && !(stack.getItem() instanceof WalletItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            report(serverPlayer, count(serverPlayer, stack));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            Count total = new Count(0, 0);
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                total = total.plus(count(serverPlayer, inventory.getItem(slot)));
            }
            report(serverPlayer, total);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
