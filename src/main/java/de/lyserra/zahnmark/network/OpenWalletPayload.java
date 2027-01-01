package de.lyserra.zahnmark.network;

import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.wallet.WalletLocator;
import de.lyserra.zahnmark.wallet.WalletMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Asks the server to open the wallet worn in the accessory slot. Carries no data the server would trust. */
public record OpenWalletPayload() implements CustomPacketPayload {
    public static final OpenWalletPayload INSTANCE = new OpenWalletPayload();
    public static final Type<OpenWalletPayload> TYPE = new Type<>(Zahnmark.id("open_wallet"));
    public static final StreamCodec<ByteBuf, OpenWalletPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<OpenWalletPayload> type() {
        return TYPE;
    }

    public static void handle(OpenWalletPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
            WalletMenu.open(player, new WalletLocator.Curio());
        }
    }
}
