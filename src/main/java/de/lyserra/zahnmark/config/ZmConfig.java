package de.lyserra.zahnmark.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ZmConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue MAX_ACCOUNTS;
    public static final ModConfigSpec.IntValue MAX_COMPANIES;
    public static final ModConfigSpec.IntValue HISTORY_SIZE;
    public static final ModConfigSpec.LongValue MAX_WITHDRAWAL;
    public static final ModConfigSpec.LongValue CHECK_BOUNCE_FEE;
    public static final ModConfigSpec.LongValue STAMP_PRICE;
    public static final ModConfigSpec.IntValue SAFE_ADMIN_LEVEL;
    public static final ModConfigSpec.IntValue SAFE_LOCKOUT_SECONDS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("bank");
        MAX_ACCOUNTS = builder
                .comment("Accounts a single player may own.")
                .defineInRange("maxAccountsPerPlayer", 3, 1, 64);
        MAX_COMPANIES = builder
                .comment("Company accounts a single player may own, on top of the private ones.")
                .defineInRange("maxCompaniesPerPlayer", 2, 0, 64);
        HISTORY_SIZE = builder
                .comment("Transactions kept per account.")
                .defineInRange("historySize", 100, 10, 1000);
        MAX_WITHDRAWAL = builder
                .comment("Largest amount, in Stüber, paid out in one withdrawal.")
                .defineInRange("maxWithdrawal", 64_000L, 1L, 1_000_000L);
        STAMP_PRICE = builder
                .comment("Price, in Stüber, of one postage stamp at a post office.")
                .defineInRange("stampPrice", 5L, 0L, 1_000_000L);
        CHECK_BOUNCE_FEE = builder
                .comment("Fee, in Stüber, the issuer of an uncovered check pays to the city whose bank counter it was presented at.")
                .defineInRange("checkBounceFee", 50L, 0L, 1_000_000L);
        builder.pop();

        builder.push("safe");
        SAFE_ADMIN_LEVEL = builder
                .comment("Operator level that may open and remove any safe.")
                .defineInRange("adminLevel", 2, 1, 4);
        SAFE_LOCKOUT_SECONDS = builder
                .comment("How long a player is locked out of a safe after three wrong codes.")
                .defineInRange("lockoutSeconds", 60, 1, 86_400);
        builder.pop();

        SPEC = builder.build();
    }

    private ZmConfig() {
    }
}
