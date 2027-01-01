package de.lyserra.zahnmark.registry;

import com.tterrag.registrate.util.entry.BlockEntityEntry;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.commerce.CashRegisterBlockEntity;
import de.lyserra.zahnmark.safe.SafeBlockEntity;
import de.lyserra.zahnmark.safe.SafeTier;

public final class ZmBlockEntities {
    public static final BlockEntityEntry<CashRegisterBlockEntity> CASH_REGISTER = Zahnmark.REGISTRATE
            .blockEntity("cash_register", CashRegisterBlockEntity::new)
            .validBlocks(ZmBlocks.CASH_REGISTER)
            .register();

    public static final BlockEntityEntry<SafeBlockEntity> SAFE = Zahnmark.REGISTRATE
            .blockEntity("safe", SafeBlockEntity::new)
            .validBlocks(ZmBlocks.SAFES.get(SafeTier.SMALL), ZmBlocks.SAFES.get(SafeTier.MEDIUM), ZmBlocks.SAFES.get(SafeTier.LARGE))
            .register();

    private ZmBlockEntities() {
    }

    public static void register() {
    }
}
