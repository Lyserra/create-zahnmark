package de.lyserra.zahnmark.colony;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.permissions.ColonyPlayer;
import com.minecolonies.api.colony.permissions.IPermissions;
import com.minecolonies.api.eventbus.events.colony.ColonyCreatedModEvent;
import com.minecolonies.api.eventbus.events.colony.ColonyNameChangedModEvent;
import de.lyserra.zahnmark.mint.MintRegistry;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** Founding a colony is the only way a mint comes into existence. */
public final class ColonyMints {
    private ColonyMints() {
    }

    public static void subscribe(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            var bus = IMinecoloniesAPI.getInstance().getEventBus();
            bus.subscribe(ColonyCreatedModEvent.class, e -> onCreated(e.getColony()));
            bus.subscribe(ColonyNameChangedModEvent.class, e -> onRenamed(e.getColony()));
        });
    }

    public static void onCreated(IColony colony) {
        MinecraftServer server = colony.getWorld() == null ? null : colony.getWorld().getServer();
        UUID owner = colony.getPermissions().getOwner();
        ServerPlayer founder = server == null || owner == null ? null : server.getPlayerList().getPlayer(owner);
        if (founder != null) {
            grant(founder, colony);
        }
    }

    public static void grant(ServerPlayer founder, IColony colony) {
        MinecraftServer server = founder.server;
        UUID owner = founder.getUUID();
        Optional<IColony> membership = otherColonyOf(owner, colony);
        if (membership.isPresent()) {
            founder.sendSystemMessage(Component.translatable("zahnmark.colony.member", membership.get().getName()));
            return;
        }
        Optional<MintRegistry.Mint> mint = MintRegistry.get(server).found(owner, colony.getName());
        if (mint.isEmpty()) {
            founder.sendSystemMessage(Component.translatable("zahnmark.colony.already_founded"));
            return;
        }
        var certificate = ColonyCertificateItem.create(mint.get());
        if (!founder.getInventory().add(certificate)) {
            founder.drop(certificate, false);
        }
        founder.sendSystemMessage(Component.translatable("zahnmark.colony.certificate", mint.get().city()));
    }

    public static void onRenamed(IColony colony) {
        if (colony.getWorld() == null || colony.getWorld().getServer() == null) {
            return;
        }
        UUID owner = colony.getPermissions().getOwner();
        if (owner != null) {
            MintRegistry.get(colony.getWorld().getServer()).rename(owner, colony.getName());
        }
    }

    private static Optional<IColony> otherColonyOf(UUID player, IColony founded) {
        for (IColony colony : IMinecoloniesAPI.getInstance().getColonyManager().getAllColonies()) {
            ColonyPlayer member = colony.getPermissions().getPlayers().get(player);
            boolean same = colony.getID() == founded.getID() && colony.getDimension().equals(founded.getDimension());
            if (!same && member != null
                    && member.getRank().getId() <= IPermissions.OFFICER_RANK_ID && member.getRank().getId() >= 0) {
                return Optional.of(colony);
            }
        }
        return Optional.empty();
    }
}
