package de.lyserra.zahnmark.registry;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.currency.Motif;
import java.util.Map;

/** English texts for keys that belong to no single item or block. German lives in de_de.json. */
public final class ZmLang {
    private static final Map<String, String> ENGLISH = Map.ofEntries(
            Map.entry("zahnmark.coin.value", "Value: %s"),
            Map.entry("zahnmark.coin.motif", "Motif: %s"),
            Map.entry("zahnmark.coin.unsealed", "No seal - not legal tender"),
            Map.entry("zahnmark.motif_stamp.hint", "Sneak and use to change the motif"),
            Map.entry("zahnmark.seal_stamp.blank", "Not assigned to a city"),
            Map.entry("zahnmark.seal_stamp.city", "Mint of %s"),
            Map.entry("zahnmark.loupe.no_coin", "Hold a coin in your other hand"),
            Map.entry("zahnmark.loupe.circulating", "Genuine: circulating coin"),
            Map.entry("zahnmark.loupe.unsealed", "Not valid: the coin carries no seal"),
            Map.entry("zahnmark.loupe.genuine", "Genuine: minted in %s"),
            Map.entry("zahnmark.loupe.counterfeit", "Counterfeit: the seal of %s is not recognised"),
            Map.entry("zahnmark.wallet.balance", "Contains: %s"),
            Map.entry("key.zahnmark.open_wallet", "Open Wallet"),
            Map.entry("key.categories.zahnmark", "Create: Zahnmark"),
            Map.entry("curios.identifier.wallet", "Wallet"),
            Map.entry("zahnmark.command.mint.exists", "A mint named %s already exists"),
            Map.entry("zahnmark.command.mint.unknown", "There is no mint named %s"),
            Map.entry("zahnmark.command.mint.issued", "Issued the seal stamp of %s to %s"),
            Map.entry("zahnmark.command.mint.verified", "The mint of %s is now recognised"),
            Map.entry("zahnmark.command.mint.revoked", "The mint of %s is no longer recognised"),
            Map.entry("zahnmark.command.mint.removed", "Removed the mint of %s"),
            Map.entry("zahnmark.command.mint.unchanged", "Nothing changed for the mint of %s"),
            Map.entry("zahnmark.command.mint.list.empty", "There are no mints"),
            Map.entry("zahnmark.command.mint.list.entry", "%s - %s"),
            Map.entry("zahnmark.command.mint.state.verified", "recognised"),
            Map.entry("zahnmark.command.mint.state.pending", "not recognised"));

    private ZmLang() {
    }

    public static void register() {
        ENGLISH.forEach(Zahnmark.REGISTRATE::addRawLang);
        for (Motif motif : Motif.values()) {
            String name = motif.getSerializedName();
            Zahnmark.REGISTRATE.addRawLang(motif.translationKey(), Character.toUpperCase(name.charAt(0)) + name.substring(1));
        }
    }
}
