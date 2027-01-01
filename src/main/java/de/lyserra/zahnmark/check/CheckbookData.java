package de.lyserra.zahnmark.check;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record CheckbookData(String iban, int leaves) {
    public static final int LEAVES = 10;

    public static final Codec<CheckbookData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("iban").forGetter(CheckbookData::iban),
            Codec.intRange(1, LEAVES).fieldOf("leaves").forGetter(CheckbookData::leaves)
    ).apply(instance, CheckbookData::new));
    public static final StreamCodec<ByteBuf, CheckbookData> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
}
