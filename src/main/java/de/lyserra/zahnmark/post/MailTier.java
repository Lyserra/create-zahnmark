package de.lyserra.zahnmark.post;

import java.util.Locale;

/** How fast mail travels. Each speed has its own stamp. */
public enum MailTier {
    NORMAL(3 * 60 * 20),
    FAST(60 * 20),
    EXPRESS(0);

    private final int ticks;

    MailTier(int ticks) {
        this.ticks = ticks;
    }

    public int ticks() {
        return ticks;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static MailTier byIndex(long index) {
        return index >= 0 && index < values().length ? values()[(int) index] : NORMAL;
    }
}
