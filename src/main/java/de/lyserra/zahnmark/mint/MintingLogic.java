package de.lyserra.zahnmark.mint;

import de.lyserra.zahnmark.currency.CoinItem;
import de.lyserra.zahnmark.currency.Denomination;
import de.lyserra.zahnmark.currency.Minting;
import de.lyserra.zahnmark.currency.Motif;
import de.lyserra.zahnmark.note.NoteItem;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;

/**
 * What the motif stamp and the seal do to one item. Punching blanks out of sheets is an ordinary
 * deploying recipe; embossing depends on what the stamp itself carries.
 */
public final class MintingLogic {
    /** The seal every forgery carries. No city ever has this id, so forged money is never legal tender. */
    public static final UUID FORGED_SEAL = new UUID(0L, 0L);

    private MintingLogic() {
    }

    public static Optional<ItemStack> result(ItemStack stamp, ItemStack input) {
        if (stamp.isEmpty() || input.isEmpty()) {
            return Optional.empty();
        }
        if (stamp.is(ZmItems.MOTIF_STAMP.get())) {
            return emboss(MotifStampItem.motif(stamp), input);
        }
        if (stamp.is(ZmItems.FORGED_SEAL_STAMP.get())) {
            if (input.getItem() instanceof NoteItem note && !note.sealed()) {
                return Optional.of(NoteItem.sealed(note.value(), FORGED_SEAL, input.get(ZmDataComponents.MOTIF), 1));
            }
            return seal(FORGED_SEAL, input);
        }
        return Optional.empty();
    }

    private static Optional<ItemStack> emboss(Motif motif, ItemStack blank) {
        for (Denomination denomination : Denomination.values()) {
            if (blank.is(ZmItems.BLANKS.get(denomination).get())) {
                ItemStack coin = new ItemStack(ZmItems.COINS.get(denomination).get());
                coin.set(ZmDataComponents.MINTING, new Minting(motif, Optional.empty()));
                return Optional.of(coin);
            }
        }
        if (blank.getItem() instanceof NoteItem note && !note.sealed() && !blank.has(ZmDataComponents.MOTIF)) {
            ItemStack printed = blank.copyWithCount(1);
            printed.set(ZmDataComponents.MOTIF, motif);
            return Optional.of(printed);
        }
        return Optional.empty();
    }

    /** Seals one embossed coin. Only a mint office with the city's stamp does this. */
    public static Optional<ItemStack> seal(UUID mint, ItemStack coin) {
        Minting minting = coin.get(ZmDataComponents.MINTING);
        if (!(coin.getItem() instanceof CoinItem) || minting == null || minting.seal().isPresent()) {
            return Optional.empty();
        }
        ItemStack sealed = coin.copyWithCount(1);
        sealed.set(ZmDataComponents.MINTING, minting.sealedBy(mint));
        return Optional.of(sealed);
    }
}
