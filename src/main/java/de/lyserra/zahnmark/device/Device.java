package de.lyserra.zahnmark.device;

import net.minecraft.server.level.ServerPlayer;

/** A block entity that answers requests from its screen. Every request is untrusted player input. */
public interface Device {
    void request(ServerPlayer player, String action, String text, long number);
}
