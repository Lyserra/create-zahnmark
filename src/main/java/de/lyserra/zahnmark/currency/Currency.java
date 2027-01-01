package de.lyserra.zahnmark.currency;

import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.note.NoteItem;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

public final class Currency {
    private Currency() {
    }

    public static Optional<Denomination> denomination(ItemStack stack) {
        return stack.getItem() instanceof CoinItem coin ? Optional.of(coin.denomination()) : Optional.empty();
    }

    /** Coins and sealed banknotes, whether genuine or not. */
    public static boolean isMoney(ItemStack stack) {
        return stack.getItem() instanceof CoinItem || (stack.getItem() instanceof NoteItem note && note.sealed());
    }

    /** What one item claims to be worth in Stüber, without checking that it is real. */
    public static long unitValue(ItemStack stack) {
        if (stack.getItem() instanceof CoinItem coin) {
            return coin.denomination().value();
        }
        return stack.getItem() instanceof NoteItem note && note.sealed() ? note.value().value() : 0;
    }

    public static long faceValue(ItemStack stack) {
        return Math.multiplyExact(unitValue(stack), (long) stack.getCount());
    }

    /** The mint whose seal the item carries. */
    public static Optional<UUID> seal(ItemStack stack) {
        if (stack.getItem() instanceof NoteItem) {
            return Optional.ofNullable(stack.get(ZmDataComponents.NOTE_SEAL));
        }
        Minting minting = stack.get(ZmDataComponents.MINTING);
        return minting == null ? Optional.empty() : minting.seal();
    }

    public static Authenticity authenticity(MinecraftServer server, ItemStack money) {
        boolean note = money.getItem() instanceof NoteItem;
        if (!note && !money.has(ZmDataComponents.MINTING)) {
            return Authenticity.CIRCULATING;
        }
        Optional<UUID> seal = seal(money);
        if (seal.isEmpty()) {
            return Authenticity.UNSEALED;
        }
        return MintRegistry.get(server).byId(seal.get()).isPresent() ? Authenticity.GENUINE : Authenticity.COUNTERFEIT;
    }

    /** Value in Stüber, or zero if the stack is no money or not accepted as payment. */
    public static long legalValue(MinecraftServer server, ItemStack stack) {
        return isMoney(stack) && authenticity(server, stack).legalTender() ? faceValue(stack) : 0;
    }

    public static ItemStack circulating(Denomination denomination, int count) {
        return new ItemStack(ZmItems.COINS.get(denomination).get(), count);
    }
}
