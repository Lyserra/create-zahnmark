package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.bank.Throttle;
import de.lyserra.zahnmark.device.Device;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record DeviceRequestPayload(BlockPos pos, String action, String text, long number) implements CustomPacketPayload {
    public static final int MAX_ACTION = 24;
    public static final int MAX_TEXT = 1024;

    public static final Type<DeviceRequestPayload> TYPE = new Type<>(Zahnmark.id("device_request"));
    public static final StreamCodec<FriendlyByteBuf, DeviceRequestPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeUtf(payload.action, MAX_ACTION);
                buf.writeUtf(payload.text, MAX_TEXT);
                buf.writeLong(payload.number);
            },
            buf -> new DeviceRequestPayload(buf.readBlockPos(), buf.readUtf(MAX_ACTION), buf.readUtf(MAX_TEXT), buf.readLong()));

    public static void send(BlockPos pos, String action, String text, long number) {
        PacketDistributor.sendToServer(new DeviceRequestPayload(pos, action, text, number));
    }

    @Override
    public Type<DeviceRequestPayload> type() {
        return TYPE;
    }

    public static void handle(DeviceRequestPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !player.level().isLoaded(payload.pos)
                || !player.canInteractWithBlock(payload.pos, 4.0) || !Throttle.allow(player)) {
            return;
        }
        if (player.level().getBlockEntity(payload.pos) instanceof Device device) {
            device.request(player, payload.action, payload.text, payload.number);
        }
    }
}
