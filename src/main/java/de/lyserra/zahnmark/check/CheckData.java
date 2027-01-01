package de.lyserra.zahnmark.check;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What is written on a check. The bank's own record decides what it is worth; this copy is for reading. */
public record CheckData(UUID id, long number, String iban, String issuer, String payee, long amount, String note,
                        boolean bounced) {
    public static final int MAX_PAYEE = 16;

    public static final Codec<CheckData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(CheckData::id),
            Codec.LONG.fieldOf("number").forGetter(CheckData::number),
            Codec.STRING.fieldOf("iban").forGetter(CheckData::iban),
            Codec.STRING.fieldOf("issuer").forGetter(CheckData::issuer),
            Codec.STRING.fieldOf("payee").forGetter(CheckData::payee),
            Codec.LONG.fieldOf("amount").forGetter(CheckData::amount),
            Codec.STRING.fieldOf("note").forGetter(CheckData::note),
            Codec.BOOL.fieldOf("bounced").forGetter(CheckData::bounced)
    ).apply(instance, CheckData::new));
    public static final StreamCodec<ByteBuf, CheckData> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public CheckData asBounced() {
        return new CheckData(id, number, iban, issuer, payee, amount, note, true);
    }
}
