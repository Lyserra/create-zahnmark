package de.lyserra.zahnmark.post;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Who a letter or parcel is from and the one player who may open it. */
public record Address(String sender, UUID recipient, String recipientName) {
    public static final Codec<Address> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("sender").forGetter(Address::sender),
            UUIDUtil.CODEC.fieldOf("recipient").forGetter(Address::recipient),
            Codec.STRING.fieldOf("recipientName").forGetter(Address::recipientName)
    ).apply(instance, Address::new));
    public static final StreamCodec<ByteBuf, Address> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
}
