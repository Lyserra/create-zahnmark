package de.lyserra.zahnmark.post;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Everything the post holds: mail on its way, mail that has arrived, and who has a mailbox where.
 * Arrived mail stays here until it is collected, so breaking a mailbox loses nothing.
 */
public final class PostRegistry extends SavedData {
    public static final int MAX_WAITING = 54;
    private static final String NAME = "zahnmark_post";

    public record Known(UUID id, String name) {
    }

    private record Shipment(UUID recipient, ItemStack mail, long due) {
    }

    private final Map<UUID, String> names = new HashMap<>();
    private final Map<UUID, GlobalPos> mailboxes = new HashMap<>();
    private final List<Shipment> transit = new ArrayList<>();
    private final Map<UUID, List<ItemStack>> arrived = new HashMap<>();

    public static PostRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(PostRegistry::new, PostRegistry::load), NAME);
    }

    /** Notes a player's current name. A name belongs to one player at a time, so older holders of it lose it. */
    public void remember(UUID id, String name) {
        boolean changed = names.entrySet().removeIf(entry -> !entry.getKey().equals(id) && entry.getValue().equalsIgnoreCase(name));
        if (!name.equals(names.put(id, name)) || changed) {
            setDirty();
        }
    }

    /** A player who is online, or one the post has seen before. */
    public Optional<Known> resolve(MinecraftServer server, String name) {
        String wanted = name.strip();
        ServerPlayer online = wanted.isEmpty() ? null : server.getPlayerList().getPlayerByName(wanted);
        if (online != null) {
            return Optional.of(new Known(online.getUUID(), online.getGameProfile().getName()));
        }
        return names.entrySet().stream().filter(entry -> entry.getValue().equalsIgnoreCase(wanted))
                .map(entry -> new Known(entry.getKey(), entry.getValue())).findFirst();
    }

    public Optional<GlobalPos> mailbox(UUID owner) {
        return Optional.ofNullable(mailboxes.get(owner));
    }

    public void setMailbox(UUID owner, GlobalPos pos) {
        mailboxes.put(owner, pos);
        setDirty();
    }

    public void removeMailbox(UUID owner, GlobalPos pos) {
        if (mailboxes.remove(owner, pos)) {
            setDirty();
        }
    }

    /** Mail waiting for or on its way to a player. */
    public int load(UUID recipient) {
        return arrived.getOrDefault(recipient, List.of()).size()
                + (int) transit.stream().filter(shipment -> shipment.recipient.equals(recipient)).count();
    }

    public int waiting(UUID recipient) {
        return arrived.getOrDefault(recipient, List.of()).size();
    }

    public boolean send(UUID recipient, ItemStack mail, long due) {
        if (mail.isEmpty() || load(recipient) >= MAX_WAITING) {
            return false;
        }
        transit.add(new Shipment(recipient, mail.copy(), due));
        setDirty();
        return true;
    }

    /** Moves everything that is due into its recipient's waiting mail and says who got something. */
    public List<UUID> deliver(long now) {
        List<UUID> recipients = new ArrayList<>();
        for (Iterator<Shipment> iterator = transit.iterator(); iterator.hasNext(); ) {
            Shipment shipment = iterator.next();
            if (shipment.due <= now) {
                arrived.computeIfAbsent(shipment.recipient, key -> new ArrayList<>()).add(shipment.mail);
                recipients.add(shipment.recipient);
                iterator.remove();
                setDirty();
            }
        }
        return recipients;
    }

    public List<ItemStack> collect(UUID recipient) {
        List<ItemStack> mail = arrived.remove(recipient);
        if (mail == null) {
            return List.of();
        }
        setDirty();
        return mail;
    }

    private static PostRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        PostRegistry registry = new PostRegistry();
        for (Tag raw : tag.getList("players", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) raw;
            if (!saved.hasUUID("id")) {
                continue;
            }
            UUID id = saved.getUUID("id");
            registry.names.put(id, saved.getString("name"));
            if (saved.contains("mailbox")) {
                GlobalPos.CODEC.parse(NbtOps.INSTANCE, saved.get("mailbox")).result()
                        .ifPresent(pos -> registry.mailboxes.put(id, pos));
            }
            for (Tag mail : saved.getList("arrived", Tag.TAG_COMPOUND)) {
                ItemStack.parse(registries, mail).ifPresent(stack ->
                        registry.arrived.computeIfAbsent(id, key -> new ArrayList<>()).add(stack));
            }
        }
        for (Tag raw : tag.getList("transit", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) raw;
            if (saved.hasUUID("recipient")) {
                ItemStack.parse(registries, saved.getCompound("mail")).ifPresent(stack ->
                        registry.transit.add(new Shipment(saved.getUUID("recipient"), stack, saved.getLong("due"))));
            }
        }
        return registry;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag players = new ListTag();
        java.util.Set<UUID> ids = new java.util.LinkedHashSet<>(names.keySet());
        ids.addAll(mailboxes.keySet());
        ids.addAll(arrived.keySet());
        for (UUID id : ids) {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("id", id);
            saved.putString("name", names.getOrDefault(id, ""));
            mailbox(id).flatMap(pos -> GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, pos).result())
                    .ifPresent(pos -> saved.put("mailbox", pos));
            ListTag mail = new ListTag();
            arrived.getOrDefault(id, List.of()).forEach(stack -> mail.add(stack.save(registries)));
            saved.put("arrived", mail);
            players.add(saved);
        }
        tag.put("players", players);
        ListTag moving = new ListTag();
        for (Shipment shipment : transit) {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("recipient", shipment.recipient);
            saved.put("mail", shipment.mail.save(registries));
            saved.putLong("due", shipment.due);
            moving.add(saved);
        }
        tag.put("transit", moving);
        return tag;
    }
}
