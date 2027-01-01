package de.lyserra.zahnmark.note;

import de.lyserra.zahnmark.device.WorkstationBlockEntity;
import de.lyserra.zahnmark.post.MailTier;
import de.lyserra.zahnmark.registry.ZmItems;
import net.minecraft.world.item.Item;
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

/**
 * Prints what its plate shows: raw notes onto security paper, or stamp sheets onto stamp paper.
 * A raw note is worth nothing until a mint office backs it.
 */
public class PrintingPressBlockEntity extends WorkstationBlockEntity {
    public static final int PRINTS_PER_INK = 16;
    private static final int MAX_INK = 64 * PRINTS_PER_INK;

    /** What a plate prints: onto which paper, with which ink, giving what. */
    private record Job(Item paper, MailTier ink, Item product) {
    }

    private ItemStack plate = ItemStack.EMPTY;
    private final int[] ink = new int[MailTier.values().length];

    public PrintingPressBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private static Optional<Job> job(ItemStack plate) {
        for (NoteValue value : NoteValue.values()) {
            if (plate.is(ZmItems.NOTE_PLATES.get(value).get())) {
                return Optional.of(new Job(ZmItems.SECURITY_PAPER.get(), MailTier.NORMAL, ZmItems.RAW_NOTES.get(value).get()));
            }
        }
        for (MailTier tier : MailTier.values()) {
            if (plate.is(ZmItems.STAMP_PLATES.get(tier).get())) {
                return Optional.of(new Job(ZmItems.STAMP_PAPER.get(), tier, ZmItems.STAMP_SHEETS.get(tier).get()));
            }
        }
        return Optional.empty();
    }

    private static Optional<MailTier> inkOf(ItemStack stack) {
        return ZmItems.STAMP_INKS.entrySet().stream().filter(entry -> stack.is(entry.getValue().get()))
                .map(java.util.Map.Entry::getKey).findFirst();
    }

    public boolean accepts(ItemStack held) {
        return job(held).isPresent() || inkOf(held).isPresent();
    }

    public void useItem(ServerPlayer player, ItemStack held) {
        if (inkOf(held).isPresent()) {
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
                plate.isEmpty() ? Component.translatable("zahnmark.printing_press.no_plate") : plate.getHoverName(),
                job(plate).map(job -> ink[job.ink().ordinal()]).orElse(0)), true);
    }

    @Override
    protected Optional<List<ItemStack>> work(ItemStack one, boolean simulate) {
        Optional<Job> job = job(plate);
        if (job.isEmpty() || ink[job.get().ink().ordinal()] <= 0 || !one.is(job.get().paper())) {
            return Optional.empty();
        }
        if (!simulate) {
            ink[job.get().ink().ordinal()]--;
            setChanged();
        }
        return Optional.of(List.of(new ItemStack(job.get().product())));
    }

    @Override
    protected boolean canWork(ItemStack stack) {
        return stack.is(ZmItems.SECURITY_PAPER.get()) || stack.is(ZmItems.STAMP_PAPER.get());
    }

    @Override
    protected boolean isSupply(ItemStack stack) {
        return inkOf(stack).isPresent();
    }

    @Override
    protected ItemStack supply(ItemStack stack, boolean simulate) {
        Optional<MailTier> colour = inkOf(stack);
        if (colour.isEmpty()) {
            return stack;
        }
        int slot = colour.get().ordinal();
        int take = Math.min(stack.getCount(), (MAX_INK - ink[slot]) / PRINTS_PER_INK);
        if (take <= 0) {
            return stack;
        }
        if (!simulate) {
            ink[slot] += take * PRINTS_PER_INK;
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
            tag.putIntArray("Inks", ink);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (!clientPacket) {
            plate = ItemStack.parseOptional(registries, tag.getCompound("Plate"));
            int[] saved = tag.getIntArray("Inks");
            for (int slot = 0; slot < ink.length; slot++) {
                int amount = slot < saved.length ? saved[slot] : slot == 0 ? tag.getInt("Ink") : 0;
                ink[slot] = Math.max(0, Math.min(MAX_INK, amount));
            }
        }
    }
}
