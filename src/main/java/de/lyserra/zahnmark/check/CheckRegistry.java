package de.lyserra.zahnmark.check;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** What was actually signed. A check is worth what stands here, whatever the paper says, and only once. */
public final class CheckRegistry extends SavedData {
    private static final String NAME = "zahnmark_checks";

    public enum Status {
        OPEN, REDEEMED, BOUNCED
    }

    public record Entry(long number, String iban, long amount, String payee, Optional<UUID> invoice, Status status) {
        Entry with(Status next) {
            return new Entry(number, iban, amount, payee, invoice, next);
        }
    }

    private final Map<UUID, Entry> entries = new HashMap<>();
    private long lastNumber;

    public static CheckRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(CheckRegistry::new, CheckRegistry::load), NAME);
    }

    public Optional<Entry> find(UUID id) {
        return Optional.ofNullable(entries.get(id));
    }

    public Entry sign(UUID id, String iban, long amount, String payee, Optional<UUID> invoice) {
        Entry entry = new Entry(++lastNumber, iban, amount, payee, invoice, Status.OPEN);
        entries.put(id, entry);
        setDirty();
        return entry;
    }

    public void settle(UUID id, Status status) {
        Entry entry = entries.get(id);
        if (entry != null) {
            entries.put(id, entry.with(status));
            setDirty();
        }
    }

    private static CheckRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        CheckRegistry registry = new CheckRegistry();
        registry.lastNumber = tag.getLong("lastNumber");
        for (Tag raw : tag.getList("checks", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) raw;
            if (!saved.hasUUID("id") || saved.getLong("amount") <= 0) {
                continue;
            }
            Status status = Status.REDEEMED;
            for (Status candidate : Status.values()) {
                if (candidate.name().equals(saved.getString("status"))) {
                    status = candidate;
                }
            }
            registry.entries.put(saved.getUUID("id"), new Entry(saved.getLong("number"), saved.getString("iban"),
                    saved.getLong("amount"), saved.getString("payee"),
                    saved.hasUUID("invoice") ? Optional.of(saved.getUUID("invoice")) : Optional.empty(), status));
        }
        return registry;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        entries.forEach((id, entry) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("id", id);
            saved.putLong("number", entry.number);
            saved.putString("iban", entry.iban);
            saved.putLong("amount", entry.amount);
            saved.putString("payee", entry.payee);
            entry.invoice.ifPresent(invoice -> saved.putUUID("invoice", invoice));
            saved.putString("status", entry.status.name());
            list.add(saved);
        });
        tag.put("checks", list);
        tag.putLong("lastNumber", lastNumber);
        return tag;
    }
}
