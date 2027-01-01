package de.lyserra.zahnmark.commerce;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import de.lyserra.zahnmark.bank.Ledger;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** One line of a sale or an invoice. */
public record Position(String label, long amount) {
    public static final int MAX_LABEL_LENGTH = 24;
    public static final int MAX_POSITIONS = 8;
    public static final long MAX_AMOUNT = 1_000_000_000_000L;

    public static final Codec<Position> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.string(0, MAX_LABEL_LENGTH).fieldOf("label").forGetter(Position::label),
            Codec.LONG.validate(Position::checkAmount).fieldOf("amount").forGetter(Position::amount)
    ).apply(instance, Position::new));
    public static final Codec<List<Position>> LIST_CODEC = CODEC.sizeLimitedListOf(MAX_POSITIONS);
    public static final StreamCodec<ByteBuf, Position> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(MAX_LABEL_LENGTH), Position::label,
            ByteBufCodecs.VAR_LONG.map(amount -> Math.clamp(amount, 1L, MAX_AMOUNT), amount -> amount), Position::amount,
            Position::new);
    public static final StreamCodec<ByteBuf, List<Position>> LIST_STREAM_CODEC =
            STREAM_CODEC.apply(ByteBufCodecs.list(MAX_POSITIONS));

    private static DataResult<Long> checkAmount(long amount) {
        return amount >= 1 && amount <= MAX_AMOUNT ? DataResult.success(amount)
                : DataResult.error(() -> "Amount out of range: " + amount);
    }

    /** The same position with formatting codes removed from its label. */
    public Position cleaned() {
        return new Position(Ledger.clean(label), amount);
    }

    public boolean valid() {
        return !label.isBlank() && label.length() <= MAX_LABEL_LENGTH && amount > 0 && amount <= MAX_AMOUNT;
    }

    public static long total(List<Position> positions) {
        long sum = 0;
        for (Position position : positions) {
            sum = Math.addExact(sum, position.amount());
        }
        return sum;
    }
}
