package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.client.ClientHooks;
import de.lyserra.zahnmark.commerce.InvoiceData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record InvoiceViewPayload(InteractionHand hand, InvoiceData invoice, boolean known, List<Option> accounts,
                                 String messageKey) implements CustomPacketPayload {
    public record Option(String iban, String name, long balance) {
    }

    public static final Type<InvoiceViewPayload> TYPE = new Type<>(Zahnmark.id("invoice_view"));
    public static final StreamCodec<FriendlyByteBuf, InvoiceViewPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeEnum(payload.hand);
                InvoiceData.STREAM_CODEC.encode(buf, payload.invoice);
                buf.writeBoolean(payload.known);
                buf.writeCollection(payload.accounts, (b, option) -> {
                    b.writeUtf(option.iban, 16);
                    b.writeUtf(option.name, 32);
                    b.writeLong(option.balance);
                });
                buf.writeUtf(payload.messageKey, 64);
            },
            buf -> new InvoiceViewPayload(buf.readEnum(InteractionHand.class), InvoiceData.STREAM_CODEC.decode(buf),
                    buf.readBoolean(),
                    buf.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, 64),
                            b -> new Option(b.readUtf(16), b.readUtf(32), b.readLong())),
                    buf.readUtf(64)));

    @Override
    public Type<InvoiceViewPayload> type() {
        return TYPE;
    }

    public static void handle(InvoiceViewPayload payload, IPayloadContext context) {
        ClientHooks.invoiceView(payload);
    }
}
