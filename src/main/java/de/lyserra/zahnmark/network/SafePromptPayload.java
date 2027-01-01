package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SafePromptPayload(BlockPos pos, boolean setup) implements CustomPacketPayload {
    public static final Type<SafePromptPayload> TYPE = new Type<>(Zahnmark.id("safe_prompt"));
    public static final StreamCodec<FriendlyByteBuf, SafePromptPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeBoolean(payload.setup);
            },
            buf -> new SafePromptPayload(buf.readBlockPos(), buf.readBoolean()));

    @Override
    public Type<SafePromptPayload> type() {
        return TYPE;
    }

    public static void handle(SafePromptPayload payload, IPayloadContext context) {
        ClientHooks.safePrompt(payload);
    }
}
