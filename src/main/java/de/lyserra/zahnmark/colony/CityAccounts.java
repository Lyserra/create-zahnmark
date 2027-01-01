package de.lyserra.zahnmark.colony;

import com.minecolonies.api.IMinecoloniesAPI;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.permissions.ColonyPlayer;
import com.minecolonies.api.colony.permissions.IPermissions;
import de.lyserra.zahnmark.bank.Account;
import de.lyserra.zahnmark.bank.Bank;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.mint.MintRegistry;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** Every city with a sealed mint office has one account. Its owner runs it, its officers may use it. */
public final class CityAccounts {
    private CityAccounts() {
    }

    /** The city's account, opened on first use. */
    public static Optional<Account> ensure(MinecraftServer server, MintRegistry.Mint mint) {
        MintRegistry registry = MintRegistry.get(server);
        Ledger ledger = Bank.get(server);
        Optional<Account> existing = ledger.find(registry.treasury(mint.id()).iban());
        if (existing.isPresent()) {
            return existing;
        }
        String ownerName = server.getProfileCache() == null ? ""
                : server.getProfileCache().get(mint.owner()).map(profile -> profile.getName()).orElse("");
        Account account = ledger.open(mint.owner(), ownerName, mint.city(), Account.Kind.CITY, Integer.MAX_VALUE,
                Bank.random()).account();
        if (account != null) {
            registry.setIban(mint.id(), account.iban());
        }
        return Optional.ofNullable(account);
    }

    public static Optional<Account> find(MinecraftServer server, UUID mint) {
        return Bank.get(server).find(MintRegistry.get(server).treasury(mint).iban());
    }

    /** Brings the members of every city account in line with who currently is an officer there. */
    public static void refresh(MinecraftServer server) {
        MintRegistry registry = MintRegistry.get(server);
        Ledger ledger = Bank.get(server);
        for (MintRegistry.Mint mint : registry.all()) {
            String iban = registry.treasury(mint.id()).iban();
            if (iban.isEmpty()) {
                continue;
            }
            Map<UUID, String> officers = new LinkedHashMap<>();
            for (ServerLevel level : server.getAllLevels()) {
                IColony colony = IMinecoloniesAPI.getInstance().getColonyManager().getIColonyByOwner(level, mint.owner());
                if (colony == null) {
                    continue;
                }
                for (ColonyPlayer member : colony.getPermissions().getPlayers().values()) {
                    int rank = member.getRank().getId();
                    if (rank >= 0 && rank <= IPermissions.OFFICER_RANK_ID && !member.getID().equals(mint.owner())) {
                        officers.put(member.getID(), member.getName());
                    }
                }
            }
            ledger.setMembers(iban, officers);
        }
    }
}
