package de.lyserra.zahnmark.device;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * A rotation-driven machine that works on one item at a time: in at the top, out at the bottom,
 * supplies through the sides. Takes between one and two seconds per item depending on speed.
 */
public abstract class WorkstationBlockEntity extends KineticBlockEntity {
    protected static final int OUTPUT_SLOTS = 9;
    private static final int SLOWEST = 40;
    private static final int FASTEST = 20;

    protected final ItemStackHandler input = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    protected final ItemStackHandler output = new ItemStackHandler(OUTPUT_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler top = new Side(Direction.UP);
    private final IItemHandler bottom = new Side(Direction.DOWN);
    private final IItemHandler sides = new Side(Direction.NORTH);
    private int progress;

    protected WorkstationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** What one input item turns into, or empty if it has to wait. Must not change anything when simulating. */
    protected abstract Optional<List<ItemStack>> work(ItemStack one, boolean simulate);

    /** Takes supplies offered through a side and returns what is left over. */
    protected abstract ItemStack supply(ItemStack stack, boolean simulate);

    protected abstract boolean isSupply(ItemStack stack);

    /** Whether the item can be worked on at all. Anything else is kept out so it cannot block the input. */
    protected abstract boolean canWork(ItemStack stack);

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(new DirectBeltInputBehaviour(this)
                .onlyInsertWhen(side -> side == Direction.DOWN)
                .setInsertionHandler((transported, side, simulate) -> canWork(transported.stack)
                        ? input.insertItem(0, transported.stack, simulate) : transported.stack));
    }

    public IItemHandler handler(Direction side) {
        return side == Direction.UP ? top : side == Direction.DOWN ? bottom : side == null ? null : sides;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) {
            return;
        }
        ejectBelow();
        ItemStack waiting = input.getStackInSlot(0);
        Optional<List<ItemStack>> result = waiting.isEmpty() || getSpeed() == 0
                ? Optional.empty() : work(waiting.copyWithCount(1), true);
        if (result.isEmpty() || !fits(result.get())) {
            progress = 0;
            return;
        }
        int duration = Mth.clamp(SLOWEST - (int) (Math.abs(getSpeed()) / 256f * (SLOWEST - FASTEST)), FASTEST, SLOWEST);
        if (++progress < duration) {
            return;
        }
        progress = 0;
        Optional<List<ItemStack>> made = work(waiting.copyWithCount(1), false);
        if (made.isEmpty()) {
            return;
        }
        input.extractItem(0, 1, false);
        for (ItemStack stack : made.get()) {
            ItemHandlerHelper.insertItemStacked(output, stack, false);
        }
        level.playSound(null, worldPosition, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.25f, 1.7f);
    }

    private boolean fits(List<ItemStack> stacks) {
        ItemStackHandler copy = new ItemStackHandler(OUTPUT_SLOTS);
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            copy.setStackInSlot(slot, output.getStackInSlot(slot).copy());
        }
        for (ItemStack stack : stacks) {
            if (!ItemHandlerHelper.insertItemStacked(copy, stack.copy(), false).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void ejectBelow() {
        DirectBeltInputBehaviour belt = BlockEntityBehaviour.get(level, worldPosition.below(), DirectBeltInputBehaviour.TYPE);
        if (belt == null || !belt.canInsertFromSide(Direction.DOWN)) {
            return;
        }
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            ItemStack stack = output.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                output.setStackInSlot(slot, belt.handleInsertion(stack, Direction.DOWN, false));
                return;
            }
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(level, worldPosition, input);
        ItemHelper.dropContents(level, worldPosition, output);
        input.setStackInSlot(0, ItemStack.EMPTY);
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            output.setStackInSlot(slot, ItemStack.EMPTY);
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
            tag.put("Input", input.serializeNBT(registries));
            tag.put("Output", output.serializeNBT(registries));
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (clientPacket) {
            return;
        }
        ItemStackHandler savedInput = new ItemStackHandler(1);
        savedInput.deserializeNBT(registries, tag.getCompound("Input"));
        input.setStackInSlot(0, savedInput.getSlots() > 0 ? savedInput.getStackInSlot(0) : ItemStack.EMPTY);
        ItemStackHandler saved = new ItemStackHandler(OUTPUT_SLOTS);
        saved.deserializeNBT(registries, tag.getCompound("Output"));
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            output.setStackInSlot(slot, slot < saved.getSlots() ? saved.getStackInSlot(slot) : ItemStack.EMPTY);
        }
    }

    private final class Side implements IItemHandler {
        private final Direction face;

        private Side(Direction face) {
            this.face = face;
        }

        @Override
        public int getSlots() {
            return face == Direction.DOWN ? OUTPUT_SLOTS : 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return face == Direction.DOWN ? output.getStackInSlot(slot)
                    : face == Direction.UP ? input.getStackInSlot(0) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (face == Direction.UP) {
                return canWork(stack) ? input.insertItem(0, stack, simulate) : stack;
            }
            return face == Direction.DOWN || level == null || level.isClientSide ? stack : supply(stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return face == Direction.DOWN ? output.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return face == Direction.UP ? canWork(stack) : face != Direction.DOWN && isSupply(stack);
        }
    }
}
