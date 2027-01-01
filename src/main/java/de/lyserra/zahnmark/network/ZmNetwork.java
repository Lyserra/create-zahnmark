package de.lyserra.zahnmark.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ZmNetwork {
    private static final String VERSION = "1";

    private ZmNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToServer(OpenWalletPayload.TYPE, OpenWalletPayload.STREAM_CODEC, OpenWalletPayload::handle);
    }
}
