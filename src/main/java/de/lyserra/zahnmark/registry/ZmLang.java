package de.lyserra.zahnmark.registry;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.currency.Motif;
import java.util.Map;

/** English texts for keys that belong to no single item or block. German lives in de_de.json. */
public final class ZmLang {
    private static final Map<String, String> ENGLISH = Map.ofEntries(
            Map.entry("zahnmark.bank.amount_hint", "e.g. 2t 5g"),
            Map.entry("zahnmark.bank.by", "By %s"),
            Map.entry("zahnmark.bank.card_active", "Card %s/%s #%s: active"),
            Map.entry("zahnmark.bank.card_locked", "Card %s/%s #%s: locked"),
            Map.entry("zahnmark.bank.close", "Close"),
            Map.entry("zahnmark.bank.deposit", "Deposit"),
            Map.entry("zahnmark.bank.iban_hint", "Recipient IBAN"),
            Map.entry("zahnmark.bank.issue_card", "Issue card"),
            Map.entry("zahnmark.bank.lock", "Lock"),
            Map.entry("zahnmark.bank.member_hint", "Player name"),
            Map.entry("zahnmark.bank.members", "%s; %s"),
            Map.entry("zahnmark.bank.name_hint", "New account name"),
            Map.entry("zahnmark.bank.no_account", "No account"),
            Map.entry("zahnmark.bank.no_account_hint", "Open one under Account"),
            Map.entry("zahnmark.bank.no_cards", "No cards"),
            Map.entry("zahnmark.bank.no_history", "No transactions yet"),
            Map.entry("zahnmark.bank.note_hint", "Reference"),
            Map.entry("zahnmark.bank.open", "Open"),
            Map.entry("zahnmark.bank.pin_hint", "PIN"),
            Map.entry("zahnmark.bank.remove_card", "Delete"),
            Map.entry("zahnmark.bank.result.already_member", "Already has access"),
            Map.entry("zahnmark.bank.result.card_locked", "Card is locked"),
            Map.entry("zahnmark.bank.result.insufficient_funds", "Insufficient funds"),
            Map.entry("zahnmark.bank.result.invalid_amount", "Invalid amount"),
            Map.entry("zahnmark.bank.result.invalid_name", "Invalid name"),
            Map.entry("zahnmark.bank.result.invalid_pin", "PIN needs 4 digits"),
            Map.entry("zahnmark.bank.result.limit_reached", "Limit reached"),
            Map.entry("zahnmark.bank.result.no_access", "No access to this account"),
            Map.entry("zahnmark.bank.result.no_account", "Account not found"),
            Map.entry("zahnmark.bank.result.no_blank_card", "You need a blank card"),
            Map.entry("zahnmark.bank.result.no_card", "Unknown card"),
            Map.entry("zahnmark.bank.result.not_a_member", "Not a member"),
            Map.entry("zahnmark.bank.result.not_empty", "Account is not empty"),
            Map.entry("zahnmark.bank.result.not_owner", "Only the owner may do that"),
            Map.entry("zahnmark.bank.result.nothing_to_deposit", "No valid coins inserted"),
            Map.entry("zahnmark.bank.result.ok", "Done"),
            Map.entry("zahnmark.bank.result.same_account", "Same account"),
            Map.entry("zahnmark.bank.result.unknown_player", "Player is not online"),
            Map.entry("zahnmark.bank.result.wrong_pin", "Wrong PIN"),
            Map.entry("zahnmark.bank.tab.account", "Account"),
            Map.entry("zahnmark.bank.tab.cards", "Cards"),
            Map.entry("zahnmark.bank.tab.cash", "Cash"),
            Map.entry("zahnmark.bank.tab.history", "History"),
            Map.entry("zahnmark.bank.tab.transfer", "Send"),
            Map.entry("zahnmark.bank.transfer", "Transfer"),
            Map.entry("zahnmark.bank.type.card", "Card"),
            Map.entry("zahnmark.bank.type.deposit", "Deposit"),
            Map.entry("zahnmark.bank.type.invoice", "Invoice"),
            Map.entry("zahnmark.bank.type.transfer", "Transfer"),
            Map.entry("zahnmark.bank.type.withdrawal", "Withdrawal"),
            Map.entry("zahnmark.bank.unlock", "Unlock"),
            Map.entry("zahnmark.bank.withdraw", "Withdraw"),
            Map.entry("zahnmark.card.number", "Card #%s"),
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
