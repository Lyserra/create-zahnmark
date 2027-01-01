package de.lyserra.zahnmark.post;

public enum ParcelSize {
    SMALL(3, 1),
    MEDIUM(6, 2),
    LARGE(9, 3);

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
