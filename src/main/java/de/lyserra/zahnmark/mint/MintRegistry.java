package de.lyserra.zahnmark.mint;

import com.mojang.logging.LogUtils;
import java.util.Collection;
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

    public record Mint(UUID id, String city, UUID owner, boolean verified) {
    }

    public static MintRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(MintRegistry::new, MintRegistry::load), NAME);
    }

    public Optional<Mint> byCity(String city) {
        return mints.values().stream().filter(m -> m.city().equalsIgnoreCase(city)).findFirst();
    }

    public Optional<Mint> byId(UUID id) {
        return Optional.ofNullable(mints.get(id));
    }

    public Collection<Mint> all() {
        return mints.values();
    }

    public boolean isVerified(UUID id) {
        Mint mint = mints.get(id);
        return mint != null && mint.verified();
    }

    public Optional<Mint> create(String city, UUID owner) {
        if (byCity(city).isPresent()) {
            return Optional.empty();
        }
        Mint mint = new Mint(UUID.randomUUID(), city, owner, false);
        mints.put(mint.id(), mint);
        setDirty();
        return Optional.of(mint);
    }

    public boolean setVerified(UUID id, boolean verified) {
        Mint mint = mints.get(id);
        if (mint == null || mint.verified() == verified) {
            return false;
        }
        mints.put(id, new Mint(mint.id(), mint.city(), mint.owner(), verified));
        setDirty();
        return true;
    }

    public boolean remove(UUID id) {
        if (mints.remove(id) == null) {
            return false;
        }
        setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Mint mint : mints.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", mint.id());
            entry.putString("city", mint.city());
            entry.putUUID("owner", mint.owner());
            entry.putBoolean("verified", mint.verified());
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
            Mint mint = new Mint(entry.getUUID("id"), entry.getString("city"), entry.getUUID("owner"),
                    entry.getBoolean("verified"));
            registry.mints.put(mint.id(), mint);
        }
        return registry;
    }
}
