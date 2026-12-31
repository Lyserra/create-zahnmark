package de.lyserra.zahnmark.currency;

import java.util.Locale;

public enum Denomination {
    STUEBER(1, "brass"),
    GROSCHEN(10, "copper"),
    TALER(100, "silver"),
    DUKAT(1000, "gold");

    private final long value;
    private final String metal;

    Denomination(long value, String metal) {
        this.value = value;
        this.metal = metal;
    }

    public long value() {
        return value;
    }

    public String metal() {
        return metal;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
