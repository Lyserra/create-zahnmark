package de.lyserra.zahnmark.tube;

import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.device.Device;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import de.lyserra.zahnmark.post.LetterItem;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

public class TubeStationBlockEntity extends BlockEntity implements Device {
    public static final int SLOTS = 9;
    public static final int MAX_NAME = 24;

    private UUID owner;
    private String name = "";
    private final ItemStackHandler arrived = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public TubeStationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public boolean isOwner(UUID player) {
        return player.equals(owner);
    }

    public String name() {
        return name;
    }

    public ItemStackHandler arrived() {
        return arrived;
    }

    /** Tubes carry money and paper: letters, invoices and checks. Parcels go by post. */
    public static boolean fits(ItemStack stack) {
        return Currency.isMoney(stack) || stack.getItem() instanceof LetterItem
                || stack.has(ZmDataComponents.INVOICE) || stack.has(ZmDataComponents.CHECK);
    }

    private static ItemStack held(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (fits(player.getItemInHand(hand))) {
                return player.getItemInHand(hand);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Shoots what the player holds to another station on the same tubes. All of it arrives or none. */
    public boolean send(ServerPlayer player, BlockPos target) {
        ItemStack cargo = held(player);
        ServerLevel here = (ServerLevel) level;
        if (cargo.isEmpty() || !TubeNetwork.reachable(here, worldPosition).containsKey(target)
                || !(here.getBlockEntity(target) instanceof TubeStationBlockEntity destination)
                || !ItemHandlerHelper.insertItemStacked(destination.arrived, cargo.copy(), true).isEmpty()) {
            return false;
        }
        ItemHandlerHelper.insertItemStacked(destination.arrived, cargo.split(cargo.getCount()), false);
        here.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5f, 1.8f);
        here.playSound(null, target, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.5f, 1.8f);
        return true;
    }

    public void show(ServerPlayer player, String messageKey) {
        CompoundTag view = new CompoundTag();
        view.putString("name", name);
        view.putBoolean("owner", isOwner(player.getUUID()));
        int waiting = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            waiting += arrived.getStackInSlot(slot).isEmpty() ? 0 : 1;
        }
        view.putInt("waiting", waiting);
        view.putBoolean("cargo", !held(player).isEmpty());
        ListTag stations = new ListTag();
        for (Map.Entry<BlockPos, Integer> entry : TubeNetwork.reachable((ServerLevel) level, worldPosition).entrySet()) {
            if (level.getBlockEntity(entry.getKey()) instanceof TubeStationBlockEntity other) {
                CompoundTag station = new CompoundTag();
                station.putLong("pos", entry.getKey().asLong());
                station.putString("name", other.name);
                station.putInt("distance", entry.getValue());
                stations.add(station);
            }
        }
        view.put("stations", stations);
        view.putString("message", messageKey);
        DeviceViewPayload.send(player, worldPosition, "tube", view);
    }

    @Override
    public void request(ServerPlayer player, String action, String text, long number) {
        switch (action) {
            case "send" -> show(player, send(player, BlockPos.of(number)) ? "zahnmark.tube.sent" : "zahnmark.tube.failed");
            case "name" -> {
                if (isOwner(player.getUUID())) {
                    String cleaned = Ledger.clean(text);
                    name = cleaned.length() > MAX_NAME ? cleaned.substring(0, MAX_NAME) : cleaned;
                    setChanged();
                    show(player, "");
                }
            }
            case "take" -> {
                if (isOwner(player.getUUID())) {
                    for (int slot = 0; slot < SLOTS; slot++) {
                        player.getInventory().placeItemBackInInventory(arrived.extractItem(slot, 64, false));
                    }
                    show(player, "");
                }
            }
            default -> {
            }
        }
    }

    public void dropContents() {
        for (int slot = 0; slot < SLOTS; slot++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    arrived.getStackInSlot(slot));
            arrived.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        tag.putString("name", name);
        tag.put("arrived", arrived.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        name = tag.getString("name");
        ItemStackHandler saved = new ItemStackHandler(SLOTS);
        saved.deserializeNBT(registries, tag.getCompound("arrived"));
        for (int slot = 0; slot < SLOTS; slot++) {
            arrived.setStackInSlot(slot, slot < saved.getSlots() ? saved.getStackInSlot(slot) : ItemStack.EMPTY);
        }
    }
}
