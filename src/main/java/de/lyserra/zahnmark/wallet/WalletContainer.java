package de.lyserra.zahnmark.wallet;

import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.util.function.Supplier;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Working copy of a wallet's coins that is written back to the wallet item after every change. */
public final class WalletContainer extends SimpleContainer {
    private final Supplier<ItemStack> wallet;

    public WalletContainer(int size, Supplier<ItemStack> wallet) {
        super(size);
        this.wallet = wallet;
        NonNullList<ItemStack> stored = NonNullList.withSize(size, ItemStack.EMPTY);
        wallet.get().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(stored);
        for (int slot = 0; slot < size; slot++) {
            super.setItem(slot, stored.get(slot));
        }
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        super.setItem(slot, circulating(stack));
    }

    /** Coins lose motif and seal when they enter a wallet, so equal coins stack. */
    private static ItemStack circulating(ItemStack stack) {
        if (!stack.has(ZmDataComponents.MINTING)) {
            return stack;
        }
        return Currency.denomination(stack)
                .map(denomination -> Currency.circulating(denomination, stack.getCount()))
                .orElse(stack);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        ItemStack target = wallet.get();
        if (!target.isEmpty()) {
            target.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
        }
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(getItems(), slot, amount);
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }
}
