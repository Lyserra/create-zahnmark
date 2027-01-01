package de.lyserra.zahnmark.colony;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.permissions.ColonyPlayer;
import com.minecolonies.api.colony.permissions.IPermissions;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.safe.SafeBlock;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** Who speaks for a city, and which city a place belongs to. */
public final class Colonies {
    private Colonies() {
    }

    public static boolean isOwner(MintRegistry.Mint mint, Player player) {
        return mint.owner().equals(player.getUUID());
    }

    /** Owner and officers of the colony behind a mint, and server admins. */
    public static boolean isOfficial(ServerLevel level, MintRegistry.Mint mint, Player player) {
        return isOwner(mint, player) || SafeBlock.isAdmin(player) || isOfficer(level, mint, player.getUUID());
    }

    public static boolean isOfficer(ServerLevel level, MintRegistry.Mint mint, UUID player) {
        IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getIColonyByOwner(level, mint.owner());
        ColonyPlayer member = colony == null ? null : colony.getPermissions().getPlayers().get(player);
        return member != null && member.getRank().getId() >= 0 && member.getRank().getId() <= IPermissions.OFFICER_RANK_ID;
    }

    /** The mint of the colony whose territory contains the position. */
    public static Optional<MintRegistry.Mint> mintAt(ServerLevel level, BlockPos pos) {
        IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getColonyByPosFromWorld(level, pos);
        UUID owner = colony == null ? null : colony.getPermissions().getOwner();
        return owner == null ? Optional.empty() : MintRegistry.get(level.getServer()).byOwner(owner);
    }
}
