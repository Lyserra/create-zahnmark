package de.lyserra.zahnmark.registry;

import com.tterrag.registrate.util.entry.BlockEntityEntry;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.bank.BankCounterBlockEntity;
import de.lyserra.zahnmark.mint.office.MintOfficeBlockEntity;
import de.lyserra.zahnmark.note.PrintingPressBlockEntity;
import de.lyserra.zahnmark.post.PostBlockEntity;
import de.lyserra.zahnmark.tube.TubeStationBlockEntity;
import de.lyserra.zahnmark.slot.CoinSlotBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import de.lyserra.zahnmark.commerce.CashRegisterBlockEntity;
import de.lyserra.zahnmark.safe.SafeBlockEntity;
import de.lyserra.zahnmark.safe.SafeTier;

public final class ZmBlockEntities {
    public static final BlockEntityEntry<MintOfficeBlockEntity> MINT_OFFICE = Zahnmark.REGISTRATE
            .blockEntity("mint_office", MintOfficeBlockEntity::new)
            .validBlocks(ZmBlocks.MINT_OFFICE)
            .register();

    public static final BlockEntityEntry<PrintingPressBlockEntity> PRINTING_PRESS = Zahnmark.REGISTRATE
            .blockEntity("printing_press", PrintingPressBlockEntity::new)
            .validBlocks(ZmBlocks.PRINTING_PRESS)
            .register();

    public static final BlockEntityEntry<CoinSlotBlockEntity> COIN_SLOT = Zahnmark.REGISTRATE
            .blockEntity("coin_slot", CoinSlotBlockEntity::new)
            .validBlocks(ZmBlocks.COIN_SLOT)
            .register();

    public static final BlockEntityEntry<PostBlockEntity> POST = Zahnmark.REGISTRATE
            .blockEntity("post", PostBlockEntity::new)
            .validBlocks(ZmBlocks.MAILBOX, ZmBlocks.POST_OFFICE)
            .register();

    public static final BlockEntityEntry<TubeStationBlockEntity> TUBE_STATION = Zahnmark.REGISTRATE
            .blockEntity("tube_station", TubeStationBlockEntity::new)
            .validBlocks(ZmBlocks.TUBE_STATION)
            .register();

    public static final BlockEntityEntry<BankCounterBlockEntity> BANK_COUNTER = Zahnmark.REGISTRATE
            .blockEntity("bank_counter", BankCounterBlockEntity::new)
            .validBlocks(ZmBlocks.BANK_COUNTER)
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
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MINT_OFFICE.get(), MintOfficeBlockEntity::handler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PRINTING_PRESS.get(), PrintingPressBlockEntity::handler);
    }
}
