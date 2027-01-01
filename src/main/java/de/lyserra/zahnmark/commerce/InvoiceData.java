package de.lyserra.zahnmark.commerce;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** A signed invoice. The bank's own record of it decides what is owed; this copy is for reading. */
public record InvoiceData(UUID id, String issuer, String recipient, String iban, List<Position> positions,
                          long issuedAt, long dueAt, boolean paid) {
    public static final int MAX_NAME_LENGTH = 32;

    public static final Codec<InvoiceData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(InvoiceData::id),
            Codec.STRING.fieldOf("issuer").forGetter(InvoiceData::issuer),
            Codec.STRING.fieldOf("recipient").forGetter(InvoiceData::recipient),
            Codec.STRING.fieldOf("iban").forGetter(InvoiceData::iban),
            Position.LIST_CODEC.fieldOf("positions").forGetter(InvoiceData::positions),
            Codec.LONG.fieldOf("issued").forGetter(InvoiceData::issuedAt),
            Codec.LONG.fieldOf("due").forGetter(InvoiceData::dueAt),
            Codec.BOOL.fieldOf("paid").forGetter(InvoiceData::paid)
    ).apply(instance, InvoiceData::new));
    public static final StreamCodec<FriendlyByteBuf, InvoiceData> STREAM_CODEC = StreamCodec.of(
            (buf, invoice) -> {
                buf.writeUUID(invoice.id);
                buf.writeUtf(invoice.issuer, MAX_NAME_LENGTH);
                buf.writeUtf(invoice.recipient, MAX_NAME_LENGTH);
                buf.writeUtf(invoice.iban, 16);
                Position.LIST_STREAM_CODEC.encode(buf, invoice.positions);
                buf.writeLong(invoice.issuedAt);
                buf.writeLong(invoice.dueAt);
                buf.writeBoolean(invoice.paid);
            },
            buf -> new InvoiceData(buf.readUUID(), buf.readUtf(MAX_NAME_LENGTH), buf.readUtf(MAX_NAME_LENGTH),
                    buf.readUtf(16), Position.LIST_STREAM_CODEC.decode(buf), buf.readLong(), buf.readLong(),
                    buf.readBoolean()));

    public InvoiceData withPaid(boolean value) {
        return new InvoiceData(id, issuer, recipient, iban, positions, issuedAt, dueAt, value);
    }
}
