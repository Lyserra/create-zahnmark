package de.lyserra.zahnmark.safe;

import de.lyserra.zahnmark.config.ZmConfig;
import de.lyserra.zahnmark.registry.ZmMenus;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Deliberately neither a vanilla container nor an item handler provider, so hoppers, funnels and
 * contraptions find nothing to pull from.
 */
public class SafeBlockEntity extends BlockEntity implements MenuProvider {
    public static final int ATTEMPTS = 3;

    private final SafeTier tier;
    private final SimpleContainer items;
    private final Map<UUID, long[]> failures = new HashMap<>();
    private int codeVersion;
    private UUID owner;
    private SafeCode code;

    public SafeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        tier = state.getBlock() instanceof SafeBlock block ? block.tier() : SafeTier.SMALL;
        items = new SimpleContainer(tier.slots());
        items.addListener(container -> setChanged());
    }

    public SimpleContainer items() {
        return items;
    }

    public boolean isOwner(Player player) {
        return player.getUUID().equals(owner);
    }

    public boolean hasOwner() {
        return owner != null;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public boolean hasCode() {
        return code != null;
    }

    public void setCode(SafeCode code) {
        this.code = code;
        codeVersion++;
        failures.clear();
        setChanged();
    }

    /** Seconds the player still has to wait after too many wrong codes, or 0. */
    public long lockedFor(Player player, long gameTime) {
        long[] state = failures.get(player.getUUID());
        return state == null || state[0] < ATTEMPTS ? 0 : Math.max(0, (state[1] - gameTime + 19) / 20);
    }

    public boolean tryCode(Player player, String attempt, long gameTime) {
        long[] state = failures.computeIfAbsent(player.getUUID(), id -> new long[2]);
        setChanged();
        if (state[0] >= ATTEMPTS) {
            if (gameTime < state[1]) {
                return false;
            }
            state[0] = 0;
        }
        if (code != null && code.matches(attempt)) {
            failures.remove(player.getUUID());
            return true;
        }
        state[0]++;
        state[1] = gameTime + ZmConfig.SAFE_LOCKOUT_SECONDS.get() * 20L;
        return false;
    }

    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        int opened = codeVersion;
        return new SafeMenu(ZmMenus.SAFE.get(), id, inventory, items, tier.rows(),
                who -> stillValid(who) && codeVersion == opened);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        if (code != null) {
            tag.putString("salt", code.salt());
            tag.putString("code", code.hash());
        }
        ListTag failed = new ListTag();
        failures.forEach((id, state) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", id);
            entry.putLong("count", state[0]);
            entry.putLong("until", state[1]);
            failed.add(entry);
        });
        tag.put("failures", failed);
        ContainerHelper.saveAllItems(tag, items.getItems(), registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        code = tag.contains("code") ? new SafeCode(tag.getString("salt"), tag.getString("code")) : null;
        failures.clear();
        for (Tag raw : tag.getList("failures", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            if (entry.hasUUID("id")) {
                failures.put(entry.getUUID("id"), new long[]{entry.getLong("count"), entry.getLong("until")});
            }
        }
        items.getItems().clear();
        ContainerHelper.loadAllItems(tag, items.getItems(), registries);
    }
}
