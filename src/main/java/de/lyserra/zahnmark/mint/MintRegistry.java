package de.lyserra.zahnmark.mint;

import com.mojang.logging.LogUtils;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.currency.Seal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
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
    public static final int MAX_TAX_PERMILLE = 500;

    private final Map<UUID, Mint> mints = new LinkedHashMap<>();

    public record Mint(UUID id, String city, UUID owner) {
    }

    /**
     * A city's books. Cover is coin value paid in and not yet spoken for, backing is the part that stands
     * behind banknotes in circulation. Both are amounts, never items, so breaking the mint office loses nothing.
     */
    public static final class Treasury {
        private long cover;
        private long backing;
        private int taxPermille;
        private String iban = "";
        private final Map<String, Integer> noteStock = new TreeMap<>();

        public long cover() {
            return cover;
        }

        public long backing() {
            return backing;
        }

        public int taxPermille() {
            return taxPermille;
        }

        public String iban() {
            return iban;
        }

        public Map<String, Integer> noteStock() {
            return noteStock;
        }
    }

    private final Map<UUID, Treasury> treasuries = new HashMap<>();

    public Treasury treasury(UUID mint) {
        return treasuries.computeIfAbsent(mint, id -> new Treasury());
    }

    public void addCover(UUID mint, long amount) {
        Treasury treasury = treasury(mint);
        treasury.cover = Math.addExact(treasury.cover, amount);
        setDirty();
    }

    public boolean takeCover(UUID mint, long amount) {
        Treasury treasury = treasury(mint);
        if (amount <= 0 || treasury.cover < amount) {
            return false;
        }
        treasury.cover -= amount;
        setDirty();
        return true;
    }

    /** Moves cover behind a freshly sealed note. */
    public boolean back(UUID mint, long amount) {
        if (!takeCover(mint, amount)) {
            return false;
        }
        Treasury treasury = treasury(mint);
        treasury.backing = Math.addExact(treasury.backing, amount);
        return true;
    }

    /** Releases the backing of a note that is handed back for coins. */
    public boolean redeem(UUID mint, long amount) {
        Treasury treasury = treasury(mint);
        if (amount <= 0 || treasury.backing < amount) {
            return false;
        }
        treasury.backing -= amount;
        setDirty();
        return true;
    }

    public void setTax(UUID mint, int permille) {
        treasury(mint).taxPermille = Math.max(0, Math.min(MAX_TAX_PERMILLE, permille));
        setDirty();
    }

    public void setIban(UUID mint, String iban) {
        treasury(mint).iban = iban;
        setDirty();
    }

    public int stock(UUID mint, String key) {
        return treasury(mint).noteStock.getOrDefault(key, 0);
    }

    public void changeStock(UUID mint, String key, int delta) {
        Treasury treasury = treasury(mint);
        int count = treasury.noteStock.getOrDefault(key, 0) + delta;
        if (count < 0) {
            throw new IllegalStateException("negative note stock");
        }
        if (count == 0) {
            treasury.noteStock.remove(key);
        } else {
            treasury.noteStock.put(key, count);
        }
        setDirty();
    }

    public static MintRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(MintRegistry::new, MintRegistry::load), NAME);
    }

    public java.util.Collection<Mint> all() {
        return java.util.List.copyOf(mints.values());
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
            Treasury treasury = treasuries.get(mint.id());
            if (treasury != null) {
                entry.putLong("cover", treasury.cover);
                entry.putLong("backing", treasury.backing);
                entry.putInt("tax", treasury.taxPermille);
                entry.putString("iban", treasury.iban);
                CompoundTag stock = new CompoundTag();
                treasury.noteStock.forEach(stock::putInt);
                entry.put("stock", stock);
            }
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
            Treasury treasury = registry.treasury(mint.id());
            treasury.cover = Math.max(0, entry.getLong("cover"));
            treasury.backing = Math.max(0, entry.getLong("backing"));
            treasury.taxPermille = Math.max(0, Math.min(MAX_TAX_PERMILLE, entry.getInt("tax")));
            treasury.iban = Ledger.clean(entry.getString("iban"));
            CompoundTag stock = entry.getCompound("stock");
            for (String key : stock.getAllKeys()) {
                if (stock.getInt(key) > 0 && key.length() <= 64) {
                    treasury.noteStock.put(key, stock.getInt(key));
                }
            }
        }
        return registry;
    }
}
