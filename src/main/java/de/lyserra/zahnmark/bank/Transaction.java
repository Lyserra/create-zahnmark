package de.lyserra.zahnmark.bank;

/** One line of an account's history. The amount is negative when money left the account. */
public record Transaction(long time, Type type, long amount, String counterparty, String actor, String note) {
    public enum Type {
        DEPOSIT, WITHDRAWAL, TRANSFER, CARD, INVOICE, SALE, CHECK, FEE, TAX, WAGE;

        public static Type byName(String name) {
            for (Type type : values()) {
                if (type.name().equals(name)) {
                    return type;
                }
            }
            return TRANSFER;
        }
    }
}
