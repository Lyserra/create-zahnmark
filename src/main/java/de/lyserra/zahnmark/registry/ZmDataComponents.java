package de.lyserra.zahnmark.registry;

import com.mojang.serialization.Codec;
import de.lyserra.zahnmark.post.Address;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import de.lyserra.zahnmark.check.CheckData;
import de.lyserra.zahnmark.check.CheckbookData;
import de.lyserra.zahnmark.Zahnmark;
import de.lyserra.zahnmark.currency.Minting;
import de.lyserra.zahnmark.currency.Motif;
import de.lyserra.zahnmark.currency.Seal;
import de.lyserra.zahnmark.bank.CardData;
import de.lyserra.zahnmark.commerce.InvoiceData;
import de.lyserra.zahnmark.commerce.ReceiptData;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ZmDataComponents {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Zahnmark.ID);

    public static final Supplier<DataComponentType<Minting>> MINTING = COMPONENTS.registerComponentType("minting",
            b -> b.persistent(Minting.CODEC).networkSynchronized(Minting.STREAM_CODEC));
    public static final Supplier<DataComponentType<Motif>> MOTIF = COMPONENTS.registerComponentType("motif",
            b -> b.persistent(Motif.CODEC).networkSynchronized(Motif.STREAM_CODEC));
    public static final Supplier<DataComponentType<Seal>> SEAL = COMPONENTS.registerComponentType("seal",
            b -> b.persistent(Seal.CODEC).networkSynchronized(Seal.STREAM_CODEC));

    public static final Supplier<DataComponentType<UUID>> NOTE_SEAL = COMPONENTS.registerComponentType("note_seal",
            b -> b.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));

    public static final Supplier<DataComponentType<UUID>> LINK = COMPONENTS.registerComponentType("link",
            b -> b.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));

    public static final Supplier<DataComponentType<CheckData>> CHECK = COMPONENTS.registerComponentType("check",
            b -> b.persistent(CheckData.CODEC).networkSynchronized(CheckData.STREAM_CODEC));
    public static final Supplier<DataComponentType<CheckbookData>> CHECKBOOK = COMPONENTS.registerComponentType("checkbook",
            b -> b.persistent(CheckbookData.CODEC).networkSynchronized(CheckbookData.STREAM_CODEC));

    public static final Supplier<DataComponentType<Address>> ADDRESS = COMPONENTS.registerComponentType("address",
            b -> b.persistent(Address.CODEC).networkSynchronized(Address.STREAM_CODEC));
    public static final Supplier<DataComponentType<String>> POSTMARK = COMPONENTS.registerComponentType("postmark",
            b -> b.persistent(Codec.string(0, 16)).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    public static final Supplier<DataComponentType<String>> LETTER_TEXT = COMPONENTS.registerComponentType("letter_text",
            b -> b.persistent(Codec.string(0, 1024)).networkSynchronized(StreamCodec.unit("")));

    public static final Supplier<DataComponentType<UUID>> WALLET_ID = COMPONENTS.registerComponentType("wallet_id",
            b -> b.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));

    public static final Supplier<DataComponentType<CardData>> CARD = COMPONENTS.registerComponentType("card",
            b -> b.persistent(CardData.CODEC).networkSynchronized(CardData.STREAM_CODEC));

    public static final Supplier<DataComponentType<ReceiptData>> RECEIPT = COMPONENTS.registerComponentType("receipt",
            b -> b.persistent(ReceiptData.CODEC).networkSynchronized(ReceiptData.STREAM_CODEC));

    public static final Supplier<DataComponentType<InvoiceData>> INVOICE = COMPONENTS.registerComponentType("invoice",
            b -> b.persistent(InvoiceData.CODEC).networkSynchronized(InvoiceData.STREAM_CODEC));

    private ZmDataComponents() {
    }

    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
    }
}
