package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.commerce.InvoiceActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PayInvoicePayload(InteractionHand hand, String iban) implements CustomPacketPayload {
    public static final Type<PayInvoicePayload> TYPE = new Type<>(Zahnmark.id("pay_invoice"));
    public static final StreamCodec<FriendlyByteBuf, PayInvoicePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeEnum(payload.hand);
                buf.writeUtf(payload.iban, 16);
            },
            buf -> new PayInvoicePayload(buf.readEnum(InteractionHand.class), buf.readUtf(16)));

    @Override
    public Type<PayInvoicePayload> type() {
        return TYPE;
    }

    public static void handle(PayInvoicePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            InvoiceActions.pay(payload, player);
        }
    }
}
