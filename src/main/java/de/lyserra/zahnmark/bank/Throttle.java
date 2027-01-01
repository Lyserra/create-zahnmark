package de.lyserra.zahnmark.bank;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** Limits how fast one player may send money requests, so nothing can be probed or guessed in bulk. */
public final class Throttle {
    private static final int MIN_TICKS = 4;
    private static final Map<UUID, Integer> LAST = new HashMap<>();

    private Throttle() {
    }

    public static boolean allow(ServerPlayer player) {
        int now = player.server.getTickCount();
        Integer last = LAST.put(player.getUUID(), now);
        if (LAST.size() > 4096) {
            LAST.clear();
        }
        return last == null || now < last || now - last >= MIN_TICKS;
    }
}
