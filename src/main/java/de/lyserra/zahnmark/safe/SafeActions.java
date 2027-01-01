package de.lyserra.zahnmark.safe;

import de.lyserra.zahnmark.bank.Bank;
import de.lyserra.zahnmark.bank.Throttle;
import de.lyserra.zahnmark.mint.office.MintOfficeBlock;
import de.lyserra.zahnmark.network.SafeCodePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class SafeActions {
    private SafeActions() {
    }

    public static void handle(SafeCodePayload request, ServerPlayer player) {
        if (!player.isAlive() || !Throttle.allow(player) || !player.level().isLoaded(request.pos())
                || !player.canInteractWithBlock(request.pos(), 4.0)
                || !(player.level().getBlockEntity(request.pos()) instanceof SafeBlockEntity safe)) {
            return;
        }
        if (request.setup()) {
            if (!safe.isOwner(player) || !SafeCode.isValid(request.code())) {
                player.displayClientMessage(Component.translatable("zahnmark.safe.invalid_code"), true);
                return;
            }
            safe.setCode(SafeCode.of(request.code(), Bank.random()));
            player.displayClientMessage(Component.translatable("zahnmark.safe.code_set"), true);
            return;
        }
        long gameTime = player.level().getGameTime();
        long wait = safe.lockedFor(player, gameTime);
        if (wait > 0) {
            player.displayClientMessage(Component.translatable("zahnmark.safe.locked_out", wait), true);
        } else if (safe.tryCode(player, request.code(), gameTime)) {
            int rows = ((SafeBlock) safe.getBlockState().getBlock()).tier().rows();
            player.openMenu(safe, buf -> buf.writeByte(rows));
        } else {
            player.displayClientMessage(Component.translatable("zahnmark.safe.wrong_code"), true);
        }
    }

    /** Covers creative-mode breaking, which ignores the block's own mining speed. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        boolean refused = event.getState().getBlock() instanceof SafeBlock
                ? !SafeBlock.mayBreak(event.getLevel(), event.getPos(), event.getPlayer())
                : event.getState().getBlock() instanceof MintOfficeBlock
                && !MintOfficeBlock.mayBreak(event.getLevel(), event.getPos(), event.getPlayer());
        if (refused) {
            event.setCanceled(true);
        }
    }
}
