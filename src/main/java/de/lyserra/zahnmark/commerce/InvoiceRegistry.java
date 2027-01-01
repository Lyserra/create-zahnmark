package de.lyserra.zahnmark.commerce;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** What was actually signed: payee and sum of every invoice, and whether it has been paid. */
public final class InvoiceRegistry extends SavedData {
    private static final String NAME = "zahnmark_invoices";

    public record Entry(String iban, long total, boolean paid) {
    }

    private final Map<UUID, Entry> entries = new HashMap<>();

    public static InvoiceRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(InvoiceRegistry::new, InvoiceRegistry::load), NAME);
    }

    public Entry find(UUID id) {
        return entries.get(id);
    }

    public void sign(UUID id, String iban, long total) {
        entries.put(id, new Entry(iban, total, false));
        setDirty();
    }

    public void markPaid(UUID id) {
        Entry entry = entries.get(id);
        if (entry != null) {
            entries.put(id, new Entry(entry.iban, entry.total, true));
            setDirty();
        }
    }

    private static InvoiceRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        InvoiceRegistry registry = new InvoiceRegistry();
        for (Tag raw : tag.getList("invoices", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            if (entry.hasUUID("id") && entry.getLong("total") > 0) {
                registry.entries.put(entry.getUUID("id"),
                        new Entry(entry.getString("iban"), entry.getLong("total"), entry.getBoolean("paid")));
            }
        }
        return registry;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        entries.forEach((id, entry) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("id", id);
            saved.putString("iban", entry.iban);
            saved.putLong("total", entry.total);
            saved.putBoolean("paid", entry.paid);
            list.add(saved);
        });
        tag.put("invoices", list);
        return tag;
    }
}
