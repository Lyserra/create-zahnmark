package de.lyserra.zahnmark.slot;

import de.lyserra.zahnmark.bank.Account;
import de.lyserra.zahnmark.bank.Bank;
import de.lyserra.zahnmark.bank.BankActions;
import de.lyserra.zahnmark.bank.Ledger;
import de.lyserra.zahnmark.bank.Result;
import de.lyserra.zahnmark.bank.Transaction;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.device.Device;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import de.lyserra.zahnmark.note.NoteItem;
import java.util.OptionalLong;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CoinSlotBlockEntity extends BlockEntity implements Device {
    public static final int MAX_SECONDS = 600;

    private UUID owner;
    private String iban = "";
    private long price;
    private int seconds = 2;

    public CoinSlotBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public boolean isOwner(UUID player) {
        return player.equals(owner);
    }

    /** Sets what the slot charges, for how long it signals and which account earns. */
    public Result configure(ServerPlayer player, long price, int seconds, String iban) {
        if (!isOwner(player.getUUID())) {
            return Result.NOT_OWNER;
        }
        Account account = Bank.get(player.server).find(iban).orElse(null);
        if (account == null) {
            return Result.NO_ACCOUNT;
        }
        if (!account.canCollect(player.getUUID())) {
            return Result.NO_ACCESS;
        }
        if (price <= 0 || price > Money.MAX_PAYOUT) {
            return Result.INVALID_AMOUNT;
        }
        this.price = price;
        this.seconds = Mth.clamp(seconds, 1, MAX_SECONDS);
        this.iban = account.iban();
        setChanged();
        return Result.OK;
    }

    /**
     * Takes the price out of the money in the player's hand, credits it and gives the signal.
     * Only genuine money counts, and it goes straight to the account, so there is nothing to steal here.
     */
    public Result pay(ServerPlayer player, ItemStack money) {
        Result result = take(player, money);
        player.displayClientMessage(result.ok()
                ? Component.translatable("zahnmark.coin_slot.paid", Money.format(price))
                : price <= 0 ? Component.translatable("zahnmark.coin_slot.unset")
                : Component.translatable("zahnmark.coin_slot.price", Money.format(price)), true);
        return result;
    }

    private Result take(ServerPlayer player, ItemStack money) {
        Ledger ledger = Bank.get(player.server);
        if (price <= 0 || ledger.find(iban).isEmpty()) {
            return Result.NO_ACCOUNT;
        }
        if (getBlockState().getValue(CoinSlotBlock.POWERED)) {
            return Result.ALREADY_PAID;
        }
        long each = Currency.unitValue(money);
        if (Currency.legalValue(player.server, money) < price) {
            return Result.INSUFFICIENT_FUNDS;
        }
        int count = (int) ((price + each - 1) / each);
        Result credited = ledger.credit(iban, player.getGameProfile().getName(), price, "", Transaction.Type.SALE,
                System.currentTimeMillis());
        if (!credited.ok()) {
            return credited;
        }
        if (money.getItem() instanceof NoteItem) {
            Currency.seal(money).ifPresent(seal -> MintRegistry.get(player.server).redeem(seal, each * count));
        }
        money.shrink(count);
        BankActions.payOut(player, each * count - price);
        ((CoinSlotBlock) getBlockState().getBlock()).power((ServerLevel) level, worldPosition, getBlockState(), seconds * 20);
        level.playSound(null, worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8f, 1.6f);
        return Result.OK;
    }

    public void show(ServerPlayer player, String messageKey) {
        if (!isOwner(player.getUUID())) {
            player.displayClientMessage(price <= 0 ? Component.translatable("zahnmark.coin_slot.unset")
                    : Component.translatable("zahnmark.coin_slot.price", Money.format(price)), true);
            return;
        }
        CompoundTag view = new CompoundTag();
        view.putLong("price", price);
        view.putInt("seconds", seconds);
        view.putString("iban", iban);
        view.putString("message", messageKey);
        DeviceViewPayload.send(player, worldPosition, "coin_slot", view);
    }

    @Override
    public void request(ServerPlayer player, String action, String text, long number) {
        if (!action.equals("configure")) {
            return;
        }
        String[] fields = text.split("\n", 2);
        OptionalLong parsed = Money.parse(fields[0]);
        Result result = configure(player, parsed.isPresent() ? parsed.getAsLong() : 0,
                (int) Mth.clamp(number, 1, MAX_SECONDS), fields.length > 1 ? fields[1] : "");
        show(player, result.translationKey());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        tag.putString("iban", iban);
        tag.putLong("price", price);
        tag.putInt("seconds", seconds);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        iban = tag.getString("iban");
        price = Math.max(0, tag.getLong("price"));
        seconds = Mth.clamp(tag.getInt("seconds"), 1, MAX_SECONDS);
    }
}
