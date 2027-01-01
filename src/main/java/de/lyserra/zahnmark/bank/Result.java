package de.lyserra.zahnmark.bank;

import java.util.Locale;

public enum Result {
    OK,
    NO_ACCOUNT,
    NO_ACCESS,
    NOT_OWNER,
    INVALID_AMOUNT,
    INSUFFICIENT_FUNDS,
    LIMIT_REACHED,
    SAME_ACCOUNT,
    NOT_EMPTY,
    INVALID_NAME,
    UNKNOWN_PLAYER,
    ALREADY_MEMBER,
    NOT_A_MEMBER,
    INVALID_PIN,
    WRONG_PIN,
    CARD_LOCKED,
    NO_CARD,
    NO_BLANK_CARD,
    NOTHING_TO_DEPOSIT,
    ALREADY_PAID,
    PRICE_CHANGED,
    NOT_LINKED,
    NO_NOTES,
    NO_CHECKBOOK,
    NO_INVOICE,
    CHECK_INVALID,
    CHECK_NOT_YOURS,
    CHECK_BOUNCED,
    CHECK_ISSUED,
    CHECK_REDEEMED;

    public boolean ok() {
        return this == OK;
    }

    public String translationKey() {
        return "zahnmark.bank.result." + name().toLowerCase(Locale.ROOT);
    }
}
