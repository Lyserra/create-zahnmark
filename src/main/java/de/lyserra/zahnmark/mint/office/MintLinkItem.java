package de.lyserra.zahnmark.mint.office;

import de.lyserra.zahnmark.bank.BankCounterBlockEntity;
import de.lyserra.zahnmark.colony.Colonies;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Carries a city's authority from its mint office to a bank counter. Only the city's officials can charge it. */
public class MintLinkItem extends Item {
    public MintLinkItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockEntity target = context.getLevel().getBlockEntity(context.getClickedPos());
        if (!(target instanceof MintOfficeBlockEntity) && !(target instanceof BankCounterBlockEntity)) {
            return InteractionResult.PASS;
        }
        if (!(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack link = context.getItemInHand();
        MintRegistry registry = MintRegistry.get(player.server);
        if (target instanceof MintOfficeBlockEntity office) {
            Optional<MintRegistry.Mint> mint = office.mint();
            if (mint.isEmpty() || !Colonies.isOfficial((ServerLevel) context.getLevel(), mint.get(), player)) {
                player.displayClientMessage(Component.translatable("zahnmark.mint_link.refused"), true);
                return InteractionResult.FAIL;
            }
            link.set(ZmDataComponents.LINK, mint.get().id());
            player.displayClientMessage(Component.translatable("zahnmark.mint_link.charged", mint.get().city()), true);
            return InteractionResult.SUCCESS;
        }
        UUID id = link.get(ZmDataComponents.LINK);
        Optional<MintRegistry.Mint> mint = id == null ? Optional.empty() : registry.byId(id);
        if (mint.isEmpty() || !Colonies.isOfficial((ServerLevel) context.getLevel(), mint.get(), player)) {
            player.displayClientMessage(Component.translatable("zahnmark.mint_link.refused"), true);
            return InteractionResult.FAIL;
        }
        BankCounterBlockEntity counter = (BankCounterBlockEntity) target;
        boolean free = counter.mint().flatMap(registry::byId)
                .map(current -> Colonies.isOfficial((ServerLevel) context.getLevel(), current, player)).orElse(true);
        if (!free) {
            player.displayClientMessage(Component.translatable("zahnmark.mint_link.refused"), true);
            return InteractionResult.FAIL;
        }
        counter.link(mint.get().id());
        player.displayClientMessage(Component.translatable("zahnmark.mint_link.linked", mint.get().city()), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(stack.has(ZmDataComponents.LINK)
                ? "zahnmark.mint_link.hint_bank" : "zahnmark.mint_link.hint_office").withStyle(ChatFormatting.DARK_GRAY));
    }
}
