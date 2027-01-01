package de.lyserra.zahnmark.registry;

import com.tterrag.registrate.util.entry.BlockEntityEntry;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.commerce.CashRegisterBlockEntity;
import de.lyserra.zahnmark.mint.press.MintingPressBlockEntity;
import de.lyserra.zahnmark.safe.SafeBlockEntity;
import de.lyserra.zahnmark.safe.SafeTier;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class ZmBlockEntities {
    public static final BlockEntityEntry<MintingPressBlockEntity> MINTING_PRESS = Zahnmark.REGISTRATE
            .blockEntity("minting_press", MintingPressBlockEntity::new)
            .validBlocks(ZmBlocks.MINTING_PRESS)
            .register();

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

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MINTING_PRESS.get(),
                (press, side) -> press.automation());
    }
}
