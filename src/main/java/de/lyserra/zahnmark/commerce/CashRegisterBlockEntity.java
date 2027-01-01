package de.lyserra.zahnmark.commerce;

import de.lyserra.zahnmark.registry.ZmItems;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CashRegisterBlockEntity extends BlockEntity {
    public static final int DRAWER_SLOTS = 9;

    private UUID owner;
    private String iban = "";
    private final List<Position> positions = new ArrayList<>();
    private boolean verifier;
    private final ItemStackHandler drawer = new ItemStackHandler(DRAWER_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public CashRegisterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public boolean hasVerifier() {
        return verifier;
    }

    public void installVerifier() {
        verifier = true;
        setChanged();
    }

    /** Cash that was taken in payment but is not real money, kept for the owner to find. */
    public ItemStackHandler drawer() {
        return drawer;
    }

    public void dropContents() {
        for (int slot = 0; slot < drawer.getSlots(); slot++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    drawer.getStackInSlot(slot));
            drawer.setStackInSlot(slot, ItemStack.EMPTY);
        }
        if (verifier) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    new ItemStack(ZmItems.VERIFIER_UPGRADE.get()));
            verifier = false;
        }
    }

    public boolean isOwner(UUID player) {
        return player.equals(owner);
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public String iban() {
        return iban;
    }

    public void setIban(String iban) {
        this.iban = iban;
        setChanged();
    }

    public List<Position> positions() {
        return List.copyOf(positions);
    }

    public boolean addPosition(Position position) {
        if (positions.size() >= Position.MAX_POSITIONS || !position.valid()) {
            return false;
        }
        positions.add(position);
        setChanged();
        return true;
    }

    public void clearPositions() {
        positions.clear();
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        tag.putString("iban", iban);
        tag.putBoolean("verifier", verifier);
        tag.put("drawer", drawer.serializeNBT(registries));
        Position.LIST_CODEC.encodeStart(NbtOps.INSTANCE, positions).result().ifPresent(list -> tag.put("positions", list));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        iban = tag.getString("iban");
        verifier = tag.getBoolean("verifier");
        ItemStackHandler saved = new ItemStackHandler(DRAWER_SLOTS);
        saved.deserializeNBT(registries, tag.getCompound("drawer"));
        for (int slot = 0; slot < DRAWER_SLOTS; slot++) {
            drawer.setStackInSlot(slot, slot < saved.getSlots() ? saved.getStackInSlot(slot) : ItemStack.EMPTY);
        }
        positions.clear();
        if (tag.contains("positions")) {
            Position.LIST_CODEC.parse(NbtOps.INSTANCE, tag.get("positions")).result().ifPresent(positions::addAll);
        }
    }
}
