package de.lyserra.zahnmark.bank;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Pays company wages once per in-game day and catches up on what is still owed in between. */
public final class Payroll {
    private static final int INTERVAL = 200;
    private static final long DAY = 24_000L;

    private Payroll() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % INTERVAL == 0) {
            Bank.get(server).runPayroll(server.overworld().getDayTime() / DAY, System.currentTimeMillis());
        }
    }
}
