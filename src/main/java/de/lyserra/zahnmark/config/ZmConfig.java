package de.lyserra.zahnmark.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ZmConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue COINS_PER_SHEET;
    public static final ModConfigSpec.IntValue PRESS_DURATION;
    public static final ModConfigSpec.IntValue MAX_ACCOUNTS;
    public static final ModConfigSpec.IntValue HISTORY_SIZE;
    public static final ModConfigSpec.LongValue MAX_WITHDRAWAL;
    public static final ModConfigSpec.IntValue SAFE_ADMIN_LEVEL;
    public static final ModConfigSpec.IntValue SAFE_LOCKOUT_SECONDS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("minting");
        COINS_PER_SHEET = builder
                .comment("Coin blanks punched out of one metal sheet.")
                .defineInRange("coinsPerSheet", 4, 1, 64);
        PRESS_DURATION = builder
                .comment("Work units per press operation. At 16 RPM one unit is done per tick, faster rotation scales linearly.")
                .defineInRange("pressDuration", 80, 1, 12000);
        builder.pop();

        builder.push("bank");
        MAX_ACCOUNTS = builder
                .comment("Accounts a single player may own.")
                .defineInRange("maxAccountsPerPlayer", 3, 1, 64);
        HISTORY_SIZE = builder
                .comment("Transactions kept per account.")
                .defineInRange("historySize", 100, 10, 1000);
        MAX_WITHDRAWAL = builder
                .comment("Largest amount, in Stüber, paid out in one withdrawal.")
                .defineInRange("maxWithdrawal", 64_000L, 1L, 1_000_000L);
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
