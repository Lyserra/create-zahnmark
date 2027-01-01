package de.lyserra.zahnmark.currency;

import de.lyserra.zahnmark.bank.BankActions;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.note.NoteItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Paying a price out of the genuine money a player carries. */
public final class Cash {
    private Cash() {
    }

    /** Takes the smallest money first and hands back the change. Takes nothing if the player cannot afford it. */
    public static boolean pay(ServerPlayer player, long price) {
        if (price <= 0) {
            return price == 0;
        }
        Inventory inventory = player.getInventory();
        List<Integer> slots = new ArrayList<>();
        long available = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            long worth = Currency.legalValue(player.server, inventory.getItem(slot));
            if (worth > 0) {
                slots.add(slot);
                available = Math.addExact(available, worth);
            }
        }
        if (available < price) {
            return false;
        }
        slots.sort(Comparator.comparingLong(slot -> Currency.unitValue(inventory.getItem(slot))));
        long taken = 0;
        for (int slot : slots) {
            if (taken >= price) {
                break;
            }
            ItemStack stack = inventory.getItem(slot);
            long each = Currency.unitValue(stack);
            int count = (int) Math.min(stack.getCount(), (price - taken + each - 1) / each);
            if (stack.getItem() instanceof NoteItem) {
                Currency.seal(stack).ifPresent(seal -> MintRegistry.get(player.server).redeem(seal, each * count));
            }
            stack.shrink(count);
            taken += each * count;
        }
        BankActions.payOut(player, taken - price);
        return true;
    }
}
