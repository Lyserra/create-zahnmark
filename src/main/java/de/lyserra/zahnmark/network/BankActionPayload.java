package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.bank.BankActions;
import de.lyserra.zahnmark.bank.Ledger;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A request made at a bank counter. Nothing in it is trusted. */
public record BankActionPayload(Action action, String iban, String text, long amount, String extra)
        implements CustomPacketPayload {
    private static final int MAX_TEXT = 48;

    public enum Action {
        REFRESH, OPEN, OPEN_COMPANY, SET_RIGHTS, SET_WAGE, CLOSE, DEPOSIT, WITHDRAW, WITHDRAW_NOTES, TRANSFER, ADD_MEMBER, REMOVE_MEMBER, LEAVE,
        ISSUE_CARD, ISSUE_CHECKBOOK, LOCK_CARD, UNLOCK_CARD, REMOVE_CARD
    }

    public static final Type<BankActionPayload> TYPE = new Type<>(Zahnmark.id("bank_action"));
    public static final StreamCodec<FriendlyByteBuf, BankActionPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeEnum(payload.action);
                buf.writeUtf(payload.iban, 16);
                buf.writeUtf(payload.text, MAX_TEXT);
                buf.writeLong(payload.amount);
                buf.writeUtf(payload.extra, Ledger.MAX_NOTE_LENGTH);
            },
            buf -> new BankActionPayload(buf.readEnum(Action.class), buf.readUtf(16), buf.readUtf(MAX_TEXT),
                    buf.readLong(), buf.readUtf(Ledger.MAX_NOTE_LENGTH)));

    @Override
    public Type<BankActionPayload> type() {
        return TYPE;
    }

    public static void handle(BankActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            BankActions.handle(payload, player);
        }
    }
}
