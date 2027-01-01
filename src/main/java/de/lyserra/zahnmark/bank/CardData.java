package de.lyserra.zahnmark.bank;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import io.netty.buffer.ByteBuf;

/** What a bank card item carries. The PIN is never on the item, only in the bank's records. */
public record CardData(String iban, UUID id) {
    public static final Codec<CardData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.string(Iban.LENGTH, Iban.LENGTH).fieldOf("iban").forGetter(CardData::iban),
            UUIDUtil.CODEC.fieldOf("id").forGetter(CardData::id)
    ).apply(instance, CardData::new));
    public static final StreamCodec<ByteBuf, CardData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(Iban.LENGTH), CardData::iban,
            UUIDUtil.STREAM_CODEC, CardData::id,
            CardData::new);

    public static String shortId(UUID id) {
        return id.toString().substring(0, 4).toUpperCase(Locale.ROOT);
    }
}
