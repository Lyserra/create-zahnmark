package de.lyserra.zahnmark.wallet;

public enum WalletTier {
    SMALL("small_wallet", 1),
    MEDIUM("wallet", 2),
    LARGE("large_wallet", 3);

    private final String id;
    private final int rows;

    WalletTier(String id, int rows) {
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
