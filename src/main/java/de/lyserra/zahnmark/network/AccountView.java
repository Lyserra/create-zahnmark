package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.bank.Iban;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.bank.Transaction;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

/** What a player is shown of one account. */
public record AccountView(String iban, String name, String ownerName, boolean owner, long balance,
                          List<String> members, List<Card> cards, List<Transaction> history) {
    private static final int MAX_LIST = 64;
    private static final int MAX_PLAYER_NAME = 32;

    public record Card(UUID id, boolean locked) {
    }

    void write(FriendlyByteBuf buf) {
        buf.writeUtf(iban, Iban.LENGTH);
        buf.writeUtf(name, Ledger.MAX_NAME_LENGTH);
        buf.writeUtf(ownerName, MAX_PLAYER_NAME);
        buf.writeBoolean(owner);
        buf.writeLong(balance);
        buf.writeCollection(members, (b, member) -> b.writeUtf(member, MAX_PLAYER_NAME));
        buf.writeCollection(cards, (b, card) -> {
            b.writeUUID(card.id());
            b.writeBoolean(card.locked());
        });
        buf.writeCollection(history, (b, line) -> {
            b.writeLong(line.time());
            b.writeEnum(line.type());
            b.writeLong(line.amount());
            b.writeUtf(line.counterparty(), Iban.LENGTH);
            b.writeUtf(line.actor(), MAX_PLAYER_NAME);
            b.writeUtf(line.note(), Ledger.MAX_NOTE_LENGTH);
        });
    }

    static AccountView read(FriendlyByteBuf buf) {
        return new AccountView(buf.readUtf(Iban.LENGTH), buf.readUtf(Ledger.MAX_NAME_LENGTH), buf.readUtf(MAX_PLAYER_NAME),
                buf.readBoolean(), buf.readLong(),
                buf.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, MAX_LIST), b -> b.readUtf(MAX_PLAYER_NAME)),
                buf.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, MAX_LIST),
                        b -> new Card(b.readUUID(), b.readBoolean())),
                buf.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, MAX_LIST),
                        b -> new Transaction(b.readLong(), b.readEnum(Transaction.Type.class), b.readLong(),
                                b.readUtf(Iban.LENGTH), b.readUtf(MAX_PLAYER_NAME), b.readUtf(Ledger.MAX_NOTE_LENGTH))));
    }
}
