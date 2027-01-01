package de.lyserra.zahnmark.post;

public enum ParcelSize {
    SMALL(3, 2),
    MEDIUM(6, 4),
    LARGE(9, 6);

    private final int slots;
    private final int stamps;

    ParcelSize(int slots, int stamps) {
        this.slots = slots;
        this.stamps = stamps;
    }

    public int slots() {
        return slots;
    }

    public int stamps() {
        return stamps;
    }
}
