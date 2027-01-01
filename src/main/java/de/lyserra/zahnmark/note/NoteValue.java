package de.lyserra.zahnmark.note;

import de.lyserra.zahnmark.currency.Denomination;

public enum NoteValue {
    TEN(10),
    FIFTY(50),
    HUNDRED(100);

    private final int dukats;

    NoteValue(int dukats) {
        this.dukats = dukats;
    }

    public int dukats() {
        return dukats;
    }

    /** Worth in Stüber. */
    public long value() {
        return dukats * Denomination.DUKAT.value();
    }

    public String suffix() {
        return Integer.toString(dukats);
    }
}
