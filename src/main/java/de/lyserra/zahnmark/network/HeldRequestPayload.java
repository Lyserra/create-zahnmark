package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.bank.Throttle;
import de.lyserra.zahnmark.device.HeldDevice;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A request made in the dialog of an item the player holds. The server looks at the hands itself. */
public record HeldRequestPayload(String action, String text, String extra, long number) implements CustomPacketPayload {
    public static final Type<HeldRequestPayload> TYPE = new Type<>(Zahnmark.id("held_request"));
    public static final StreamCodec<FriendlyByteBuf, HeldRequestPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUtf(payload.action, DeviceRequestPayload.MAX_ACTION);
                buf.writeUtf(payload.text, DeviceRequestPayload.MAX_TEXT);
                buf.writeUtf(payload.extra, DeviceRequestPayload.MAX_TEXT);
                buf.writeLong(payload.number);
            },
            buf -> new HeldRequestPayload(buf.readUtf(DeviceRequestPayload.MAX_ACTION),
                    buf.readUtf(DeviceRequestPayload.MAX_TEXT), buf.readUtf(DeviceRequestPayload.MAX_TEXT), buf.readLong()));

    public static void send(String action, String text, String extra, long number) {
        PacketDistributor.sendToServer(new HeldRequestPayload(action, text, extra, number));
    }

    @Override
    public Type<HeldRequestPayload> type() {
        return TYPE;
    }

    public static void handle(HeldRequestPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || !Throttle.allow(player)) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof HeldDevice device) {
                ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND
                        ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
                device.request(player, held, other, payload.action, payload.text, payload.extra, payload.number);
                return;
            }
        }
    }
}
