package de.lyserra.zahnmark.bank;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers which city's mint office this counter works for. Without one it deals in coins only. */
public class BankCounterBlockEntity extends BlockEntity {
    private UUID mint;

    public BankCounterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public Optional<UUID> mint() {
        return Optional.ofNullable(mint);
    }

    public void link(UUID mint) {
        this.mint = mint;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (mint != null) {
            tag.putUUID("mint", mint);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mint = tag.hasUUID("mint") ? tag.getUUID("mint") : null;
    }
}
