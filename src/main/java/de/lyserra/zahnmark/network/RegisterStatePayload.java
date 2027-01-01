package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.client.ClientHooks;
import de.lyserra.zahnmark.commerce.Position;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RegisterStatePayload(BlockPos pos, boolean seller, String iban, String shop, List<Position> positions,
                                   String messageKey, boolean open) implements CustomPacketPayload {
    public static final Type<RegisterStatePayload> TYPE = new Type<>(Zahnmark.id("register_state"));
    public static final StreamCodec<FriendlyByteBuf, RegisterStatePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeBoolean(payload.seller);
                buf.writeUtf(payload.iban, 16);
                buf.writeUtf(payload.shop, 64);
                Position.LIST_STREAM_CODEC.encode(buf, payload.positions);
                buf.writeUtf(payload.messageKey, 64);
                buf.writeBoolean(payload.open);
            },
            buf -> new RegisterStatePayload(buf.readBlockPos(), buf.readBoolean(), buf.readUtf(16), buf.readUtf(64),
                    Position.LIST_STREAM_CODEC.decode(buf), buf.readUtf(64), buf.readBoolean()));

    @Override
    public Type<RegisterStatePayload> type() {
        return TYPE;
    }

    public static void handle(RegisterStatePayload payload, IPayloadContext context) {
        ClientHooks.registerState(payload);
    }
}
