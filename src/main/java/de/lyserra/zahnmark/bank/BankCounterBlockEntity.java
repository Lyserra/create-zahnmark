package de.lyserra.zahnmark.bank;

import de.lyserra.zahnmark.check.CheckActions;
import de.lyserra.zahnmark.check.CheckData;
import de.lyserra.zahnmark.check.CheckRegistry;
import de.lyserra.zahnmark.colony.CityAccounts;
import de.lyserra.zahnmark.device.Device;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers which city's mint office this counter works for. Without one it deals in coins only. */
public class BankCounterBlockEntity extends BlockEntity implements Device {
    private UUID mint;

    public BankCounterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public Optional<UUID> mint() {
        return Optional.ofNullable(mint);
    }

    public void link(UUID mint) {
        this.mint = mint;
        setChanged();
    }

    private static ItemStack heldCheck(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).has(ZmDataComponents.CHECK)) {
                return player.getItemInHand(hand);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Shows the check the player holds as the bank knows it, so a forged copy cannot claim another sum. */
    public void showCheck(ServerPlayer player, String messageKey) {
        CompoundTag view = new CompoundTag();
        CheckData written = heldCheck(player).get(ZmDataComponents.CHECK);
        CheckRegistry.Entry entry = written == null ? null
                : CheckRegistry.get(player.server).find(written.id()).orElse(null);
        if (entry != null) {
            view.putLong("number", entry.number());
            view.putLong("amount", entry.amount());
            view.putString("iban", entry.iban());
            view.putString("issuer", written.issuer());
            view.putString("payee", written.payee());
            view.putString("note", written.note());
            view.putBoolean("open", entry.status() == CheckRegistry.Status.OPEN);
        }
        view.putString("message", messageKey);
        DeviceViewPayload.send(player, worldPosition, "check", view);
    }

    @Override
    public void request(ServerPlayer player, String action, String text, long number) {
        ItemStack check = heldCheck(player);
        if (check.isEmpty() || (!action.equals("redeem_cash") && !action.equals("redeem_account"))) {
            return;
        }
        if (action.equals("redeem_account") && text.isBlank()) {
            showCheck(player, Result.NO_ACCOUNT.translationKey());
            return;
        }
        CityAccounts.refresh(player.server);
        Result result = CheckActions.redeem(player, check, action.equals("redeem_cash") ? "" : text, mint());
        showCheck(player, result.translationKey());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (mint != null) {
            tag.putUUID("mint", mint);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mint = tag.hasUUID("mint") ? tag.getUUID("mint") : null;
    }
}
