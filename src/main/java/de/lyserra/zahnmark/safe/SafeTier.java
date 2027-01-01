package de.lyserra.zahnmark.safe;

public enum SafeTier {
    SMALL("small_safe", 3),
    MEDIUM("safe", 6),
    LARGE("large_safe", 12);

    private final String id;
    private final int rows;

    SafeTier(String id, int rows) {
        this.id = id;
        this.rows = rows;
    }

    public String id() {
        return id;
    }

    public int rows() {
        return rows;
    }

    public int slots() {
        return rows * 9;
    }
}
