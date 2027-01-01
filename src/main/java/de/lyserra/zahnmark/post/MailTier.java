package de.lyserra.zahnmark.post;

public enum MailTier {
    NORMAL(3 * 60 * 20, 1),
    FAST(60 * 20, 2),
    EXPRESS(0, 4);

    private final int ticks;
    private final int postageFactor;

    MailTier(int ticks, int postageFactor) {
        this.ticks = ticks;
        this.postageFactor = postageFactor;
    }

    public int ticks() {
        return ticks;
    }

    public int postageFactor() {
        return postageFactor;
    }

    public static MailTier byIndex(long index) {
        return index >= 0 && index < values().length ? values()[(int) index] : NORMAL;
    }
}
