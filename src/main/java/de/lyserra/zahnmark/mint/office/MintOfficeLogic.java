package de.lyserra.zahnmark.mint.office;

import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.currency.Denomination;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.mint.MintingLogic;
import de.lyserra.zahnmark.note.NoteItem;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

/** What a mint office makes of one item. The treasury is only changed when {@code simulate} is false. */
public final class MintOfficeLogic {
    private MintOfficeLogic() {
    }

    /** Empty if the item has to wait or can never be worked on. */
    public static Optional<List<ItemStack>> process(MinecraftServer server, MintRegistry.Mint mint, ItemStack input,
                                                    boolean simulate) {
        if (!(input.getItem() instanceof NoteItem note)) {
            return MintingLogic.seal(mint.id(), input).map(List::of);
        }
        MintRegistry registry = MintRegistry.get(server);
        MintRegistry.Treasury treasury = registry.treasury(mint.id());
        long value = note.value().value();
        if (!note.sealed()) {
            if (treasury.cover() < value || (!simulate && !registry.back(mint.id(), value))) {
                return Optional.empty();
            }
            return Optional.of(List.of(NoteItem.sealed(note.value(), mint.id(), input.get(ZmDataComponents.MOTIF), 1)));
        }
        if (!mint.id().equals(input.get(ZmDataComponents.NOTE_SEAL)) || treasury.backing() < value
                || (!simulate && !registry.redeem(mint.id(), value))) {
            return Optional.empty();
        }
        List<ItemStack> coins = new ArrayList<>();
        for (int left = note.value().dukats(); left > 0; left -= 64) {
            coins.add(Currency.circulating(Denomination.DUKAT, Math.min(64, left)));
        }
        return Optional.of(coins);
    }

    /** Coins paid in as cover have to be real money. */
    public static long coverValue(MinecraftServer server, ItemStack stack) {
        return Currency.denomination(stack).isPresent() ? Currency.legalValue(server, stack) : 0;
    }
}
