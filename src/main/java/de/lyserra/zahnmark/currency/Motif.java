package de.lyserra.zahnmark.currency;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

public enum Motif implements StringRepresentable {
    SWORD, PICKAXE, COGWHEEL, CROWN, TREE, STAR, SUN, MOON, ANCHOR, HEART, SHIELD, KEY, WHEAT, FISH, TOWER, FLAME;

    public static final Codec<Motif> CODEC = StringRepresentable.fromEnum(Motif::values);
    public static final StreamCodec<ByteBuf, Motif> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Motif::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Motif::ordinal);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "zahnmark.motif." + getSerializedName();
    }

    public Motif next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Model predicate value; zero is reserved for coins without a motif. */
    public float modelIndex() {
        return (ordinal() + 1) / 16f;
    }
}
