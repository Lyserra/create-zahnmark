package de.lyserra.zahnmark.commerce;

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
    private UUID owner;
    private String iban = "";
    private final List<Position> positions = new ArrayList<>();

    public CashRegisterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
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
        Position.LIST_CODEC.encodeStart(NbtOps.INSTANCE, positions).result().ifPresent(list -> tag.put("positions", list));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        iban = tag.getString("iban");
        positions.clear();
        if (tag.contains("positions")) {
            Position.LIST_CODEC.parse(NbtOps.INSTANCE, tag.get("positions")).result().ifPresent(positions::addAll);
        }
    }
}
