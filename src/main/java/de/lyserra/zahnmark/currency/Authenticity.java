package de.lyserra.zahnmark.currency;

public enum Authenticity {
    CIRCULATING(true),
    GENUINE(true),
    UNSEALED(false),
    COUNTERFEIT(false);

    private final boolean legalTender;

    Authenticity(boolean legalTender) {
        this.legalTender = legalTender;
    }

    public boolean legalTender() {
        return legalTender;
    }
}
