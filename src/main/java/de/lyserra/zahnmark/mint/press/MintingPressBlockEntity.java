package de.lyserra.zahnmark.mint.press;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.item.ItemHelper;
import de.lyserra.zahnmark.config.ZmConfig;
import de.lyserra.zahnmark.registry.ZmMenus;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public class MintingPressBlockEntity extends KineticBlockEntity implements MenuProvider {
    public static final int STAMP = 0;
    public static final int INPUT = 1;
    public static final int OUTPUT = 2;

    private final ItemStackHandler inventory = createInventory(this::setChanged);

    private final IItemHandler automation = new AutomationHandler();
    private int progress;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? progress : ZmConfig.PRESS_DURATION.get();
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public MintingPressBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static ItemStackHandler createInventory(Runnable onChange) {
        return new ItemStackHandler(3) {
            @Override
            protected void onContentsChanged(int slot) {
                onChange.run();
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return switch (slot) {
                    case STAMP -> MintingLogic.isStamp(stack);
                    case INPUT -> !MintingLogic.isStamp(stack);
                    default -> false;
                };
            }

            @Override
            public int getSlotLimit(int slot) {
                return slot == STAMP ? 1 : super.getSlotLimit(slot);
            }
        };
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public IItemHandler automation() {
        return automation;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) {
            return;
        }
        Optional<ItemStack> result = MintingLogic.result(inventory.getStackInSlot(STAMP), inventory.getStackInSlot(INPUT));
        if (getSpeed() == 0 || result.isEmpty() || !fitsOutput(result.get())) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            return;
        }
        progress += Mth.clamp((int) Math.abs(getSpeed() / 16f), 1, 16);
        if (progress >= ZmConfig.PRESS_DURATION.get()) {
            progress = 0;
            inventory.extractItem(INPUT, 1, false);
            ItemStack output = inventory.getStackInSlot(OUTPUT);
            if (output.isEmpty()) {
                inventory.setStackInSlot(OUTPUT, result.get());
            } else {
                output.grow(result.get().getCount());
                inventory.setStackInSlot(OUTPUT, output);
            }
            level.playSound(null, worldPosition, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.3f, 1.6f);
        }
        setChanged();
    }

    private boolean fitsOutput(ItemStack result) {
        ItemStack output = inventory.getStackInSlot(OUTPUT);
        if (output.isEmpty()) {
            return true;
        }
        return ItemStack.isSameItemSameComponents(output, result)
                && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(level, worldPosition, inventory);
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    @Override
    public void invalidate() {
        super.invalidate();
        invalidateCapabilities();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (!clientPacket) {
            tag.put("Inventory", inventory.serializeNBT(registries));
            tag.putInt("Progress", progress);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (!clientPacket) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
            progress = tag.getInt("Progress");
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new MintingPressMenu(ZmMenus.MINTING_PRESS.get(), id, playerInventory, inventory, data, this::stillValid);
    }

    public boolean stillValid(Player player) {
        return !isRemoved() && level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64;
    }

    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        private int map(int slot) {
            return slot == 0 ? INPUT : OUTPUT;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(map(slot));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? inventory.insertItem(INPUT, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 1 ? inventory.extractItem(OUTPUT, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(map(slot));
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && inventory.isItemValid(INPUT, stack);
        }
    }
}
