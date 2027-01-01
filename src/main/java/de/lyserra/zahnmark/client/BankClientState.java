package de.lyserra.zahnmark.client;

import de.lyserra.zahnmark.network.AccountView;
import de.lyserra.zahnmark.network.BankStatePayload;
import java.util.List;

/** Last account data the server sent. Holds plain data only, so it is safe to load anywhere. */
public final class BankClientState {
    private static List<AccountView> accounts = List.of();
    private static String messageKey = "";

    private BankClientState() {
    }

    public static void accept(BankStatePayload payload) {
        accounts = List.copyOf(payload.accounts());
        messageKey = payload.messageKey();
    }

    public static List<AccountView> accounts() {
        return accounts;
    }

    public static String messageKey() {
        return messageKey;
    }

    public static void setMessageKey(String key) {
        messageKey = key;
    }
}
