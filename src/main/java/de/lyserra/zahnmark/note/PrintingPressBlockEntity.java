package de.lyserra.zahnmark.note;

import de.lyserra.zahnmark.device.WorkstationBlockEntity;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Prints raw notes of its plate's value onto security paper. What it makes is worth nothing until a mint office backs it. */
public class PrintingPressBlockEntity extends WorkstationBlockEntity {
    public static final int PRINTS_PER_INK = 16;
    private static final int MAX_INK = 64 * PRINTS_PER_INK;

    private ItemStack plate = ItemStack.EMPTY;
    private int ink;

    public PrintingPressBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private Optional<NoteValue> plateValue() {
        return ZmItems.NOTE_PLATES.entrySet().stream()
                .filter(entry -> plate.is(entry.getValue().get())).map(java.util.Map.Entry::getKey).findFirst();
    }

    private static boolean isPlate(ItemStack stack) {
        return ZmItems.NOTE_PLATES.values().stream().anyMatch(entry -> stack.is(entry.get()));
    }

    public boolean accepts(ItemStack held) {
        return isPlate(held) || held.is(ZmItems.PRINTING_INK.get());
    }

    public void useItem(ServerPlayer player, ItemStack held) {
        if (held.is(ZmItems.PRINTING_INK.get())) {
            int before = held.getCount();
            held.setCount(supply(held.copy(), false).getCount());
            if (held.getCount() != before) {
                inspect(player);
            }
            return;
        }
        ItemStack old = plate;
        plate = held.split(1);
        player.getInventory().placeItemBackInInventory(old);
        setChanged();
        inspect(player);
    }

    public void inspect(ServerPlayer player) {
        if (player.isShiftKeyDown() && !plate.isEmpty()) {
            player.getInventory().placeItemBackInInventory(plate);
            plate = ItemStack.EMPTY;
            setChanged();
        }
        player.displayClientMessage(Component.translatable("zahnmark.printing_press.status",
                plate.isEmpty() ? Component.translatable("zahnmark.printing_press.no_plate") : plate.getHoverName(), ink), true);
    }

    @Override
    protected Optional<List<ItemStack>> work(ItemStack one, boolean simulate) {
        Optional<NoteValue> value = plateValue();
        if (value.isEmpty() || ink <= 0 || !one.is(ZmItems.SECURITY_PAPER.get())) {
            return Optional.empty();
        }
        if (!simulate) {
            ink--;
            setChanged();
        }
        return Optional.of(List.of(new ItemStack(ZmItems.RAW_NOTES.get(value.get()).get())));
    }

    @Override
    protected boolean canWork(ItemStack stack) {
        return stack.is(ZmItems.SECURITY_PAPER.get());
    }

    @Override
    protected boolean isSupply(ItemStack stack) {
        return stack.is(ZmItems.PRINTING_INK.get());
    }

    @Override
    protected ItemStack supply(ItemStack stack, boolean simulate) {
        if (!isSupply(stack)) {
            return stack;
        }
        int take = Math.min(stack.getCount(), (MAX_INK - ink) / PRINTS_PER_INK);
        if (take <= 0) {
            return stack;
        }
        if (!simulate) {
            ink += take * PRINTS_PER_INK;
            setChanged();
        }
        return stack.copyWithCount(stack.getCount() - take);
    }

    @Override
    public void destroy() {
        super.destroy();
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), plate);
        plate = ItemStack.EMPTY;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (!clientPacket) {
            tag.put("Plate", plate.saveOptional(registries));
            tag.putInt("Ink", ink);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (!clientPacket) {
            plate = ItemStack.parseOptional(registries, tag.getCompound("Plate"));
            ink = Math.max(0, Math.min(MAX_INK, tag.getInt("Ink")));
        }
    }
}
