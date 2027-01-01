package de.lyserra.zahnmark.wallet;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

public final class WalletEvents {
    private WalletEvents() {
    }

    /**
     * Wallets are lost on death even when the inventory is kept. Drops are only collected once a player
     * actually dies, so a knocked-out player waiting for rescue keeps the wallet. The equipped wallet is
     * handled by its accessory slot's drop rule.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof WalletItem) {
                inventory.setItem(slot, ItemStack.EMPTY);
                ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getEyeY() - 0.3, player.getZ(), stack);
                drop.setPickUpDelay(40);
                event.getDrops().add(drop);
            }
        }
    }
}
