package de.lyserra.zahnmark.mint;

import de.lyserra.zahnmark.currency.Authenticity;
import de.lyserra.zahnmark.currency.CoinItem;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.currency.Minting;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class LoupeItem extends Item {
    public LoupeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack loupe = player.getItemInHand(hand);
        ItemStack target = player.getItemInHand(hand == InteractionHand.MAIN_HAND
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        MinecraftServer server = level.getServer();
        if (server == null) {
            return InteractionResultHolder.success(loupe);
        }
        if (!(target.getItem() instanceof CoinItem)) {
            player.displayClientMessage(Component.translatable("zahnmark.loupe.no_coin"), true);
            return InteractionResultHolder.fail(loupe);
        }
        player.displayClientMessage(describe(server, target), false);
        return InteractionResultHolder.success(loupe);
    }

    private static Component describe(MinecraftServer server, ItemStack coin) {
        Authenticity authenticity = Currency.authenticity(server, coin);
        return switch (authenticity) {
            case CIRCULATING -> Component.translatable("zahnmark.loupe.circulating").withStyle(ChatFormatting.GREEN);
            case UNSEALED -> Component.translatable("zahnmark.loupe.unsealed").withStyle(ChatFormatting.YELLOW);
            case GENUINE -> Component.translatable("zahnmark.loupe.genuine", cityOf(server, coin))
                    .withStyle(ChatFormatting.GREEN);
            case COUNTERFEIT -> Component.translatable("zahnmark.loupe.counterfeit", cityOf(server, coin))
                    .withStyle(ChatFormatting.RED);
        };
    }

    private static String cityOf(MinecraftServer server, ItemStack coin) {
        Minting minting = coin.get(ZmDataComponents.MINTING);
        return minting == null ? "?" : minting.seal()
                .flatMap(id -> MintRegistry.get(server).byId(id))
                .map(MintRegistry.Mint::city)
                .orElse("?");
    }
}
