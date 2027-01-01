package de.lyserra.zahnmark.bank;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.registry.ZmBlocks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class BankMenu extends AbstractContainerMenu {
    public static final int DEPOSIT_SLOTS = 9;

    private final Container deposit = new SimpleContainer(DEPOSIT_SLOTS);
    private final ContainerLevelAccess access;
    private final BlockPos pos;
    private boolean depositVisible = true;

    public static BankMenu client(MenuType<?> type, int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        return new BankMenu(type, id, inventory, ContainerLevelAccess.NULL, BlockPos.ZERO);
    }

    public BankMenu(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access, BlockPos pos) {
        super(type, id);
        this.access = access;
        this.pos = pos;
        MinecraftServer server = inventory.player.getServer();
        for (int slot = 0; slot < DEPOSIT_SLOTS; slot++) {
            addSlot(new Slot(deposit, slot, 8 + slot * 18, 50) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return Currency.isMoney(stack)
                            && (server == null || Currency.authenticity(server, stack).legalTender());
                }

                @Override
                public boolean isActive() {
                    return depositVisible;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        }
    }

    /** The mint office this counter works for, looked up fresh so a new link applies at once. */
    public Optional<UUID> mint(Level level) {
        return level.getBlockEntity(pos) instanceof BankCounterBlockEntity counter ? counter.mint() : Optional.empty();
    }

    public Container deposit() {
        return deposit;
    }

    /** Client only: hides the deposit row while another tab is shown. */
    public void setDepositVisible(boolean visible) {
        depositVisible = visible;
    }

    /** The screen reports which tab is shown, so coins are never shift-clicked into a hidden row. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        depositVisible = id == 1;
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !depositVisible) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < DEPOSIT_SLOTS) {
            if (!moveItemStackTo(stack, DEPOSIT_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, DEPOSIT_SLOTS, false)) {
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
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            clearContainer(player, deposit);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ZmBlocks.BANK_COUNTER.get());
    }
}
