package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.commerce.InvoiceActions;
import de.lyserra.zahnmark.commerce.InvoiceData;
import de.lyserra.zahnmark.commerce.Position;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SignInvoicePayload(InteractionHand hand, String recipient, String iban, int dueDays,
                                 List<Position> positions) implements CustomPacketPayload {
    public static final Type<SignInvoicePayload> TYPE = new Type<>(Zahnmark.id("sign_invoice"));
    public static final StreamCodec<FriendlyByteBuf, SignInvoicePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeEnum(payload.hand);
                buf.writeUtf(payload.recipient, InvoiceData.MAX_NAME_LENGTH);
                buf.writeUtf(payload.iban, 16);
                buf.writeVarInt(payload.dueDays);
                Position.LIST_STREAM_CODEC.encode(buf, payload.positions);
            },
            buf -> new SignInvoicePayload(buf.readEnum(InteractionHand.class), buf.readUtf(InvoiceData.MAX_NAME_LENGTH),
                    buf.readUtf(16), buf.readVarInt(), Position.LIST_STREAM_CODEC.decode(buf)));

    @Override
    public Type<SignInvoicePayload> type() {
        return TYPE;
    }

    public static void handle(SignInvoicePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            InvoiceActions.sign(payload, player);
        }
    }
}
