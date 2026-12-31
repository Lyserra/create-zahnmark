package de.lyserra.zahnmark.currency;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record Seal(UUID mint, String city) {
    public static final int MAX_CITY_LENGTH = 32;

    public static final Codec<Seal> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("mint").forGetter(Seal::mint),
            Codec.string(1, MAX_CITY_LENGTH).fieldOf("city").forGetter(Seal::city)
    ).apply(i, Seal::new));

    public static final StreamCodec<FriendlyByteBuf, Seal> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Seal::mint,
            ByteBufCodecs.stringUtf8(MAX_CITY_LENGTH), Seal::city,
            Seal::new);
}
