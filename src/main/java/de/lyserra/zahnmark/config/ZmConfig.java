package de.lyserra.zahnmark.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ZmConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue COINS_PER_SHEET;
    public static final ModConfigSpec.IntValue PRESS_DURATION;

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

        SPEC = builder.build();
    }

    private ZmConfig() {
    }
}
