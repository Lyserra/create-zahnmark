package de.lyserra.zahnmark.wallet;

import de.lyserra.zahnmark.currency.CoinItem;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmMenus;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class WalletMenu extends AbstractContainerMenu {
    private final int rows;
    private final int lockedInventorySlot;
    private final Validity validity;

    @FunctionalInterface
    private interface Validity {
        boolean test(Player player);
    }

    public static void open(ServerPlayer player, WalletLocator locator) {
        ItemStack wallet = locator.find(player);
        if (!(wallet.getItem() instanceof WalletItem item)) {
            return;
        }
        if (!wallet.has(ZmDataComponents.WALLET_ID)) {
            wallet.set(ZmDataComponents.WALLET_ID, UUID.randomUUID());
        }
        UUID id = wallet.get(ZmDataComponents.WALLET_ID);
        int rows = item.tier().rows();
        Component title = wallet.getHoverName();
        player.openMenu(new SimpleMenuProvider((windowId, inventory, p) -> {
            Validity validity = who -> isWallet(locator.find(who), id);
            Container coins = new WalletContainer(rows * 9,
                    () -> validity.test(player) ? locator.find(player) : ItemStack.EMPTY);
            return new WalletMenu(ZmMenus.WALLET.get(), windowId, inventory, coins, rows,
                    locator.inventorySlot(), validity, player.server);
        }, title), buf -> {
            buf.writeByte(rows);
            buf.writeVarInt(locator.inventorySlot() + 1);
        });
    }

    private static boolean isWallet(ItemStack stack, UUID id) {
        return stack.getItem() instanceof WalletItem && id.equals(stack.get(ZmDataComponents.WALLET_ID));
    }

    public static WalletMenu client(MenuType<?> type, int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        int rows = Math.clamp(buf.readByte(), 1, 6);
        int locked = buf.readVarInt() - 1;
        return new WalletMenu(type, id, inventory, new SimpleContainer(rows * 9), rows, locked, player -> true, null);
    }

    private WalletMenu(MenuType<?> type, int id, Inventory inventory, Container coins, int rows,
                       int lockedInventorySlot, Validity validity, MinecraftServer server) {
        super(type, id);
        this.rows = rows;
        this.lockedInventorySlot = lockedInventorySlot;
        this.validity = validity;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(coins, col + row * 9, 8 + col * 18, 18 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return stack.getItem() instanceof CoinItem
                                && (server == null || Currency.authenticity(server, stack).legalTender());
                    }
                });
            }
        }
        int offset = (rows - 4) * 18;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(inventorySlot(inventory, col + row * 9 + 9, 8 + col * 18, 103 + row * 18 + offset));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(inventorySlot(inventory, col, 8 + col * 18, 161 + offset));
        }
    }

    private Slot inventorySlot(Inventory inventory, int index, int x, int y) {
        if (index != lockedInventorySlot) {
            return new Slot(inventory, index, x, y);
        }
        return new Slot(inventory, index, x, y) {
            @Override
            public boolean mayPickup(Player player) {
                return false;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        };
    }

    public int rows() {
        return rows;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        boolean swapsLockedSlot = clickType == ClickType.SWAP
                && (button == lockedInventorySlot || (button == Inventory.SLOT_OFFHAND && lockedInventorySlot == Inventory.SLOT_OFFHAND));
        if (swapsLockedSlot || !validity.test(player)) {
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player) || !validity.test(player)) {
            return ItemStack.EMPTY;
        }
        int walletSlots = rows * 9;
        if (index >= walletSlots && slot.getItem().has(ZmDataComponents.MINTING) && slots.get(0).mayPlace(slot.getItem())) {
            slot.set(WalletContainer.circulating(slot.getItem()));
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < walletSlots) {
            if (!moveItemStackTo(stack, walletSlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, walletSlots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return validity.test(player);
    }
}
