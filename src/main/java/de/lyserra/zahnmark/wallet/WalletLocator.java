package de.lyserra.zahnmark.wallet;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/** Where an opened wallet sits. Resolved again on every access so a moved wallet is never written to. */
public sealed interface WalletLocator {
    String CURIO_SLOT = "wallet";

    ItemStack find(Player player);

    /** Menu slot that must stay locked, or -1 if the wallet is not in the player inventory. */
    int inventorySlot();

    record InventorySlot(int slot) implements WalletLocator {
        @Override
        public ItemStack find(Player player) {
            return slot >= 0 && slot < player.getInventory().getContainerSize()
                    ? player.getInventory().getItem(slot)
                    : ItemStack.EMPTY;
        }

        @Override
        public int inventorySlot() {
            return slot;
        }
    }

    record Curio() implements WalletLocator {
        @Override
        public ItemStack find(Player player) {
            return CuriosApi.getCuriosInventory(player)
                    .flatMap(curios -> curios.getStacksHandler(CURIO_SLOT))
                    .filter(handler -> handler.getSlots() > 0)
                    .map(handler -> handler.getStacks().getStackInSlot(0))
                    .orElse(ItemStack.EMPTY);
        }

        @Override
        public int inventorySlot() {
            return -1;
        }
    }
}
