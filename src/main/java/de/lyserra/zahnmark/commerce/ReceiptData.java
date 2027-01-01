package de.lyserra.zahnmark.commerce;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record ReceiptData(String shop, String iban, List<Position> positions, long time, boolean card) {
    public static final Codec<ReceiptData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("shop").forGetter(ReceiptData::shop),
            Codec.STRING.fieldOf("iban").forGetter(ReceiptData::iban),
            Position.LIST_CODEC.fieldOf("positions").forGetter(ReceiptData::positions),
            Codec.LONG.fieldOf("time").forGetter(ReceiptData::time),
            Codec.BOOL.fieldOf("card").forGetter(ReceiptData::card)
    ).apply(instance, ReceiptData::new));
    public static final StreamCodec<ByteBuf, ReceiptData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), ReceiptData::shop,
            ByteBufCodecs.stringUtf8(16), ReceiptData::iban,
            Position.LIST_STREAM_CODEC, ReceiptData::positions,
            ByteBufCodecs.VAR_LONG, ReceiptData::time,
            ByteBufCodecs.BOOL, ReceiptData::card,
            ReceiptData::new);
}
