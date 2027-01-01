package de.lyserra.zahnmark.mint;

import com.mojang.logging.LogUtils;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.currency.Seal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.Logger;

public final class MintRegistry extends SavedData {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NAME = "zahnmark_mints";

    private final Map<UUID, Mint> mints = new LinkedHashMap<>();

    public record Mint(UUID id, String city, UUID owner) {
    }

    public static MintRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(MintRegistry::new, MintRegistry::load), NAME);
    }

    public Optional<Mint> byId(UUID id) {
        return Optional.ofNullable(mints.get(id));
    }

    public Optional<Mint> byOwner(UUID owner) {
        return mints.values().stream().filter(m -> m.owner().equals(owner)).findFirst();
    }

    /** A player founds at most one mint, ever; empty if they already have one. */
    public Optional<Mint> found(UUID owner, String city) {
        if (byOwner(owner).isPresent()) {
            return Optional.empty();
        }
        Mint mint = new Mint(UUID.randomUUID(), cityName(city), owner);
        mints.put(mint.id(), mint);
        setDirty();
        return Optional.of(mint);
    }

    public void rename(UUID owner, String city) {
        byOwner(owner).ifPresent(mint -> {
            mints.put(mint.id(), new Mint(mint.id(), cityName(city), mint.owner()));
            setDirty();
        });
    }

    private static String cityName(String raw) {
        String cleaned = Ledger.clean(raw);
        cleaned = cleaned.length() > Seal.MAX_CITY_LENGTH ? cleaned.substring(0, Seal.MAX_CITY_LENGTH).strip() : cleaned;
        return cleaned.isEmpty() ? "?" : cleaned;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Mint mint : mints.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", mint.id());
            entry.putString("city", mint.city());
            entry.putUUID("owner", mint.owner());
            list.add(entry);
        }
        tag.put("mints", list);
        return tag;
    }

    private static MintRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        MintRegistry registry = new MintRegistry();
        for (Tag raw : tag.getList("mints", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            if (!entry.hasUUID("id") || !entry.hasUUID("owner")) {
                LOGGER.warn("Skipping malformed mint entry: {}", entry);
                continue;
            }
            Mint mint = new Mint(entry.getUUID("id"), entry.getString("city"), entry.getUUID("owner"));
            registry.mints.put(mint.id(), mint);
        }
        return registry;
    }
}
