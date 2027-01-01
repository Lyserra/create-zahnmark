package de.lyserra.zahnmark.note;

import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.currency.Motif;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A banknote. Sealed notes are money, raw ones are printed paper that a mint office still has to back. */
public class NoteItem extends Item {
    private final NoteValue value;
    private final boolean sealed;

    public NoteItem(NoteValue value, boolean sealed, Properties properties) {
        super(properties);
        this.value = value;
        this.sealed = sealed;
    }

    public NoteValue value() {
        return value;
    }

    public boolean sealed() {
        return sealed;
    }

    public static ItemStack sealed(NoteValue value, UUID mint, Motif motif, int count) {
        ItemStack note = new ItemStack(ZmItems.NOTES.get(value).get(), count);
        note.set(ZmDataComponents.NOTE_SEAL, mint);
        if (motif != null) {
            note.set(ZmDataComponents.MOTIF, motif);
        }
        return note;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("zahnmark.coin.value", Money.format(value.value())).withStyle(ChatFormatting.GRAY));
        Motif motif = stack.get(ZmDataComponents.MOTIF);
        if (motif != null) {
            tooltip.add(Component.translatable("zahnmark.coin.motif", Component.translatable(motif.translationKey()))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (!sealed) {
            tooltip.add(Component.translatable("zahnmark.note.raw").withStyle(ChatFormatting.RED));
        }
    }
}
