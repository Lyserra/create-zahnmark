package de.lyserra.zahnmark.safe;

import java.util.function.Predicate;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class SafeMenu extends AbstractContainerMenu {
    public static final int ROWS_PER_PAGE = 6;

    private final int rows;
    private final Predicate<Player> validity;
    private final DataSlot page = DataSlot.standalone();

    public static SafeMenu client(MenuType<?> type, int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        int rows = Math.clamp(buf.readByte(), 1, 12);
        return new SafeMenu(type, id, inventory, new SimpleContainer(rows * 9), rows, player -> true);
    }

    public SafeMenu(MenuType<?> type, int id, Inventory inventory, Container items, int rows, Predicate<Player> validity) {
        super(type, id);
        this.rows = rows;
        this.validity = validity;
        addDataSlot(page);
        for (int row = 0; row < rows; row++) {
            int slotPage = row / ROWS_PER_PAGE;
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(items, col + row * 9, 8 + col * 18, 18 + (row % ROWS_PER_PAGE) * 18) {
                    @Override
                    public boolean isActive() {
                        return page.get() == slotPage;
                    }
                });
            }
        }
        int offset = (visibleRows() - 4) * 18;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 103 + row * 18 + offset));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 161 + offset));
        }
    }

    public int visibleRows() {
        return Math.min(rows, ROWS_PER_PAGE);
    }

    public int pages() {
        return (rows + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE;
    }

    public int page() {
        return page.get();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= pages()) {
            return false;
        }
        page.set(id);
        return true;
    }

    /** Shift-clicked items go to the page that is shown first, then to the rest of the safe. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int safeSlots = rows * 9;
        if (index < safeSlots) {
            if (!moveItemStackTo(stack, safeSlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            int start = page.get() * ROWS_PER_PAGE * 9;
            int end = Math.min(safeSlots, start + ROWS_PER_PAGE * 9);
            if (!moveItemStackTo(stack, start, end, false) && !moveItemStackTo(stack, 0, safeSlots, false)) {
                return ItemStack.EMPTY;
            }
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
