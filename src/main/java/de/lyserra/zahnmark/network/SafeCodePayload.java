package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.safe.SafeActions;
import de.lyserra.zahnmark.safe.SafeCode;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SafeCodePayload(BlockPos pos, String code, boolean setup) implements CustomPacketPayload {
    public static final Type<SafeCodePayload> TYPE = new Type<>(Zahnmark.id("safe_code"));
    public static final StreamCodec<FriendlyByteBuf, SafeCodePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeUtf(payload.code, SafeCode.MAX_LENGTH);
                buf.writeBoolean(payload.setup);
            },
            buf -> new SafeCodePayload(buf.readBlockPos(), buf.readUtf(SafeCode.MAX_LENGTH), buf.readBoolean()));

    @Override
    public Type<SafeCodePayload> type() {
        return TYPE;
    }

    public static void handle(SafeCodePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            SafeActions.handle(payload, player);
        }
    }
}
