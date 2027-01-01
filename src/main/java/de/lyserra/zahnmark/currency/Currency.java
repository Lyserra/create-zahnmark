package de.lyserra.zahnmark.currency;

import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

public final class Currency {
    private Currency() {
    }

    public static Optional<Denomination> denomination(ItemStack stack) {
        return stack.getItem() instanceof CoinItem coin ? Optional.of(coin.denomination()) : Optional.empty();
    }

    public static Authenticity authenticity(MinecraftServer server, ItemStack coin) {
        Minting minting = coin.get(ZmDataComponents.MINTING);
        if (minting == null) {
            return Authenticity.CIRCULATING;
        }
        if (minting.seal().isEmpty()) {
            return Authenticity.UNSEALED;
        }
        return MintRegistry.get(server).byId(minting.seal().get()).isPresent()
                ? Authenticity.GENUINE
                : Authenticity.COUNTERFEIT;
    }

    /** Value in Stüber, or zero if the stack is no coin or not accepted as payment. */
    public static long legalValue(MinecraftServer server, ItemStack stack) {
        Optional<Denomination> denomination = denomination(stack);
        if (denomination.isEmpty() || !authenticity(server, stack).legalTender()) {
            return 0;
        }
        return Money.value(denomination.get(), stack.getCount());
    }

    public static ItemStack circulating(Denomination denomination, int count) {
        return new ItemStack(ZmItems.COINS.get(denomination).get(), count);
    }
}
