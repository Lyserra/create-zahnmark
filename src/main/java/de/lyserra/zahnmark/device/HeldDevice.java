package de.lyserra.zahnmark.device;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** An item that opens a dialog while held and acts on what the player asks for there. */
public interface HeldDevice {
    void request(ServerPlayer player, ItemStack held, ItemStack otherHand, String action, String text, String extra, long number);
}
