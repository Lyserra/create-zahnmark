package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.client.BankClientState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BankStatePayload(List<AccountView> accounts, String messageKey) implements CustomPacketPayload {
    public static final Type<BankStatePayload> TYPE = new Type<>(Zahnmark.id("bank_state"));
    public static final StreamCodec<FriendlyByteBuf, BankStatePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeCollection(payload.accounts, (b, account) -> account.write(b));
                buf.writeUtf(payload.messageKey, 64);
            },
            buf -> new BankStatePayload(
                    buf.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, 256), AccountView::read),
                    buf.readUtf(64)));

    @Override
    public Type<BankStatePayload> type() {
        return TYPE;
    }

    public static void handle(BankStatePayload payload, IPayloadContext context) {
        BankClientState.accept(payload);
    }
}
