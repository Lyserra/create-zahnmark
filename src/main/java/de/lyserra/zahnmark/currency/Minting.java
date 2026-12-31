package de.lyserra.zahnmark.currency;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Marks a freshly struck coin. Coins without this component are regular circulating money. */
public record Minting(Motif motif, Optional<UUID> seal) {
    public static final Codec<Minting> CODEC = RecordCodecBuilder.create(i -> i.group(
            Motif.CODEC.fieldOf("motif").forGetter(Minting::motif),
            UUIDUtil.CODEC.optionalFieldOf("seal").forGetter(Minting::seal)
    ).apply(i, Minting::new));

    public static final StreamCodec<FriendlyByteBuf, Minting> STREAM_CODEC = StreamCodec.composite(
            Motif.STREAM_CODEC, Minting::motif,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Minting::seal,
            Minting::new);

    public Minting sealedBy(UUID mint) {
        return new Minting(motif, Optional.of(mint));
    }
}
