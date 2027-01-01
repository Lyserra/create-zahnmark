package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.commerce.RegisterActions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A request made at a cash register. Nothing in it is trusted. */
public record RegisterActionPayload(BlockPos pos, Action action, String text, long amount) implements CustomPacketPayload {
    public enum Action {
        LINK, ADD, CLEAR, PAY_CASH, PAY_CARD
    }

    public static final Type<RegisterActionPayload> TYPE = new Type<>(Zahnmark.id("register_action"));
    public static final StreamCodec<FriendlyByteBuf, RegisterActionPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeEnum(payload.action);
                buf.writeUtf(payload.text, 32);
                buf.writeLong(payload.amount);
            },
            buf -> new RegisterActionPayload(buf.readBlockPos(), buf.readEnum(Action.class), buf.readUtf(32), buf.readLong()));

    @Override
    public Type<RegisterActionPayload> type() {
        return TYPE;
    }

    public static void handle(RegisterActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            RegisterActions.handle(payload, player);
        }
    }
}
