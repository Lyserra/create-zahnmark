package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Opens or refreshes the screen of a device with what the server wants this player to see. */
public record DeviceViewPayload(BlockPos pos, String screen, CompoundTag data) implements CustomPacketPayload {
    public static final Type<DeviceViewPayload> TYPE = new Type<>(Zahnmark.id("device_view"));
    public static final StreamCodec<FriendlyByteBuf, DeviceViewPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos);
                buf.writeUtf(payload.screen, DeviceRequestPayload.MAX_ACTION);
                buf.writeNbt(payload.data);
            },
            buf -> {
                BlockPos pos = buf.readBlockPos();
                String screen = buf.readUtf(DeviceRequestPayload.MAX_ACTION);
                CompoundTag data = buf.readNbt(NbtAccounter.create(1 << 20)) instanceof CompoundTag tag ? tag : new CompoundTag();
                return new DeviceViewPayload(pos, screen, data);
            });

    public static void send(ServerPlayer player, BlockPos pos, String screen, CompoundTag data) {
        PacketDistributor.sendToPlayer(player, new DeviceViewPayload(pos, screen, data));
    }

    @Override
    public Type<DeviceViewPayload> type() {
        return TYPE;
    }

    public static void handle(DeviceViewPayload payload, IPayloadContext context) {
        ClientHooks.deviceView(payload);
    }
}
