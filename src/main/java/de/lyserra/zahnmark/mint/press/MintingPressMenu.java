package de.lyserra.zahnmark.mint.press;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public class MintingPressMenu extends AbstractContainerMenu {
    private static final int MACHINE_SLOTS = 3;

    private final MintingPressBlockEntity press;
    private final ContainerData data;

    public static MintingPressMenu client(MenuType<?> type, int id, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        MintingPressBlockEntity press = playerInventory.player.level().getBlockEntity(buf.readBlockPos())
                instanceof MintingPressBlockEntity be ? be : null;
        if (press == null) {
            throw new IllegalStateException("No minting press at the given position");
        }
        return new MintingPressMenu(type, id, playerInventory, press, new SimpleContainerData(2));
    }

    public MintingPressMenu(MenuType<?> type, int id, Inventory playerInventory, MintingPressBlockEntity press,
                            ContainerData data) {
        super(type, id);
        this.press = press;
        this.data = data;
        addSlot(new SlotItemHandler(press.inventory(), MintingPressBlockEntity.STAMP, 80, 17));
        addSlot(new SlotItemHandler(press.inventory(), MintingPressBlockEntity.INPUT, 44, 44));
        addSlot(new SlotItemHandler(press.inventory(), MintingPressBlockEntity.OUTPUT, 116, 44) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
        addDataSlots(data);
    }

    public float progress() {
        int max = data.get(1);
        return max <= 0 ? 0 : Math.min(1f, data.get(0) / (float) max);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, MACHINE_SLOTS - 1, false)) {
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
        return press.stillValid(player);
    }
}
