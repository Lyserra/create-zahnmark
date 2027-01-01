package de.lyserra.zahnmark.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ZmNetwork {
    private static final String VERSION = "1";

    private ZmNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToServer(BankActionPayload.TYPE, BankActionPayload.STREAM_CODEC, BankActionPayload::handle);
        registrar.playToClient(BankStatePayload.TYPE, BankStatePayload.STREAM_CODEC, BankStatePayload::handle);
        registrar.playToServer(RegisterActionPayload.TYPE, RegisterActionPayload.STREAM_CODEC, RegisterActionPayload::handle);
        registrar.playToClient(RegisterStatePayload.TYPE, RegisterStatePayload.STREAM_CODEC, RegisterStatePayload::handle);
        registrar.playToServer(SignInvoicePayload.TYPE, SignInvoicePayload.STREAM_CODEC, SignInvoicePayload::handle);
        registrar.playToServer(PayInvoicePayload.TYPE, PayInvoicePayload.STREAM_CODEC, PayInvoicePayload::handle);
        registrar.playToClient(InvoiceViewPayload.TYPE, InvoiceViewPayload.STREAM_CODEC, InvoiceViewPayload::handle);
        registrar.playToServer(SafeCodePayload.TYPE, SafeCodePayload.STREAM_CODEC, SafeCodePayload::handle);
        registrar.playToClient(SafePromptPayload.TYPE, SafePromptPayload.STREAM_CODEC, SafePromptPayload::handle);
        registrar.playToServer(DeviceRequestPayload.TYPE, DeviceRequestPayload.STREAM_CODEC, DeviceRequestPayload::handle);
        registrar.playToServer(HeldRequestPayload.TYPE, HeldRequestPayload.STREAM_CODEC, HeldRequestPayload::handle);
        registrar.playToClient(DeviceViewPayload.TYPE, DeviceViewPayload.STREAM_CODEC, DeviceViewPayload::handle);
        registrar.playToServer(OpenWalletPayload.TYPE, OpenWalletPayload.STREAM_CODEC, OpenWalletPayload::handle);
    }
}
