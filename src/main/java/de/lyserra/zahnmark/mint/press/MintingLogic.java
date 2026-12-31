package de.lyserra.zahnmark.mint.press;

import de.lyserra.zahnmark.config.ZmConfig;
import de.lyserra.zahnmark.currency.CoinItem;
import de.lyserra.zahnmark.currency.Denomination;
import de.lyserra.zahnmark.currency.Minting;
import de.lyserra.zahnmark.currency.Seal;
import de.lyserra.zahnmark.mint.MotifStampItem;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import de.lyserra.zahnmark.registry.ZmTags;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;

/** Each operation consumes exactly one input item and leaves the stamp untouched. */
public final class MintingLogic {
    private MintingLogic() {
    }

    public static boolean isStamp(ItemStack stack) {
        return stack.is(ZmItems.PUNCH_STAMP.get()) || stack.is(ZmItems.MOTIF_STAMP.get())
                || (stack.is(ZmItems.SEAL_STAMP.get()) && stack.has(ZmDataComponents.SEAL));
    }

    public static Optional<ItemStack> result(ItemStack stamp, ItemStack input) {
        if (stamp.isEmpty() || input.isEmpty()) {
            return Optional.empty();
        }
        if (stamp.is(ZmItems.PUNCH_STAMP.get())) {
            return punch(input);
        }
        if (stamp.is(ZmItems.MOTIF_STAMP.get())) {
            return emboss(MotifStampItem.motif(stamp), input);
        }
        Seal seal = stamp.get(ZmDataComponents.SEAL);
        if (stamp.is(ZmItems.SEAL_STAMP.get()) && seal != null) {
            return seal(seal, input);
        }
        return Optional.empty();
    }

    private static Optional<ItemStack> punch(ItemStack sheet) {
        for (Denomination denomination : Denomination.values()) {
            if (sheet.is(ZmTags.commonItem("plates/" + denomination.metal()))) {
                return Optional.of(new ItemStack(ZmItems.BLANKS.get(denomination).get(), ZmConfig.COINS_PER_SHEET.get()));
            }
        }
        return Optional.empty();
    }

    private static Optional<ItemStack> emboss(de.lyserra.zahnmark.currency.Motif motif, ItemStack blank) {
        for (Denomination denomination : Denomination.values()) {
            if (blank.is(ZmItems.BLANKS.get(denomination).get())) {
                ItemStack coin = new ItemStack(ZmItems.COINS.get(denomination).get());
                coin.set(ZmDataComponents.MINTING, new Minting(motif, Optional.empty()));
                return Optional.of(coin);
            }
        }
        return Optional.empty();
    }

    private static Optional<ItemStack> seal(Seal seal, ItemStack coin) {
        Minting minting = coin.get(ZmDataComponents.MINTING);
        if (!(coin.getItem() instanceof CoinItem) || minting == null || minting.seal().isPresent()) {
            return Optional.empty();
        }
        ItemStack sealed = coin.copyWithCount(1);
        sealed.set(ZmDataComponents.MINTING, minting.sealedBy(seal.mint()));
        return Optional.of(sealed);
    }
}
