package de.lyserra.zahnmark.mint.office;

import de.lyserra.zahnmark.bank.BankActions;
import de.lyserra.zahnmark.colony.CityAccounts;
import de.lyserra.zahnmark.colony.Colonies;
import de.lyserra.zahnmark.currency.Currency;
import de.lyserra.zahnmark.currency.Money;
import de.lyserra.zahnmark.currency.Seal;
import de.lyserra.zahnmark.note.NoteItem;
import de.lyserra.zahnmark.currency.Minting;
import de.lyserra.zahnmark.device.Device;
import de.lyserra.zahnmark.device.WorkstationBlockEntity;
import de.lyserra.zahnmark.mint.MintRegistry;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class MintOfficeBlockEntity extends WorkstationBlockEntity implements Device {
    private ItemStack stamp = ItemStack.EMPTY;

    public MintOfficeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public boolean hasSeal() {
        return !stamp.isEmpty();
    }

    public boolean isOwner(Player player) {
        return mint().map(mint -> Colonies.isOwner(mint, player)).orElse(false);
    }

    public Optional<MintRegistry.Mint> mint() {
        Seal seal = stamp.get(ZmDataComponents.SEAL);
        return seal == null || level == null || level.getServer() == null
                ? Optional.empty() : MintRegistry.get(level.getServer()).byId(seal.mint());
    }

    public boolean accepts(ItemStack held) {
        return (stamp.isEmpty() && held.is(ZmItems.SEAL_STAMP.get()) && held.has(ZmDataComponents.SEAL))
                || Currency.denomination(held).isPresent();
    }

    public void useItem(ServerPlayer player, ItemStack held) {
        if (held.is(ZmItems.SEAL_STAMP.get())) {
            Seal seal = held.get(ZmDataComponents.SEAL);
            Optional<MintRegistry.Mint> city = seal == null ? Optional.empty() : MintRegistry.get(player.server).byId(seal.mint());
            if (!stamp.isEmpty() || city.isEmpty()) {
                player.displayClientMessage(Component.translatable("zahnmark.mint_office.invalid_stamp"), true);
                return;
            }
            ServerLevel here = (ServerLevel) level;
            if (!Colonies.isOfficial(here, city.get(), player) || !Colonies.mintAt(here, worldPosition).equals(city)) {
                player.displayClientMessage(Component.translatable("zahnmark.mint_office.not_here"), true);
                return;
            }
            stamp = held.split(1);
            CityAccounts.ensure(player.server, city.get());
            notifyUpdate();
            player.displayClientMessage(Component.translatable("zahnmark.mint_office.installed", seal.city()), true);
            return;
        }
        Optional<MintRegistry.Mint> mint = mint();
        long value = MintOfficeLogic.coverValue(player.server, held);
        if (mint.isEmpty() || value <= 0) {
            player.displayClientMessage(Component.translatable("zahnmark.mint_office.no_cover"), true);
            return;
        }
        held.setCount(0);
        MintRegistry.get(player.server).addCover(mint.get().id(), value);
        player.displayClientMessage(Component.translatable("zahnmark.mint_office.covered", Money.format(value)), true);
    }

    public void show(ServerPlayer player) {
        CompoundTag data = new CompoundTag();
        mint().ifPresent(mint -> {
            MintRegistry.Treasury treasury = MintRegistry.get(player.server).treasury(mint.id());
            data.putString("city", mint.city());
            data.putLong("cover", treasury.cover());
            data.putLong("backing", treasury.backing());
            data.putInt("tax", treasury.taxPermille());
            data.putString("iban", treasury.iban());
            data.putBoolean("official", Colonies.isOfficial((ServerLevel) level, mint, player));
        });
        DeviceViewPayload.send(player, worldPosition, "mint_office", data);
    }

    @Override
    public void request(ServerPlayer player, String action, String text, long number) {
        Optional<MintRegistry.Mint> mint = mint();
        if (mint.isEmpty() || !Colonies.isOfficial((ServerLevel) level, mint.get(), player)) {
            return;
        }
        MintRegistry registry = MintRegistry.get(player.server);
        if (action.equals("withdraw_cover")) {
            long amount = Money.parse(text).orElse(0);
            if (amount > 0 && amount <= Money.MAX_PAYOUT && registry.takeCover(mint.get().id(), amount)) {
                BankActions.payOut(player, amount);
            }
        } else if (action.equals("tax")) {
            registry.setTax(mint.get().id(), (int) Mth.clamp(number, 0, MintRegistry.MAX_TAX_PERMILLE));
        }
        show(player);
    }

    @Override
    protected Optional<List<ItemStack>> work(ItemStack one, boolean simulate) {
        return mint().flatMap(mint -> MintOfficeLogic.process(level.getServer(), mint, one, simulate));
    }

    @Override
    protected boolean canWork(ItemStack stack) {
        if (stack.getItem() instanceof NoteItem note) {
            return !note.sealed() || mint().map(MintRegistry.Mint::id).equals(Currency.seal(stack));
        }
        Minting minting = stack.get(ZmDataComponents.MINTING);
        return Currency.denomination(stack).isPresent() && minting != null && minting.seal().isEmpty();
    }

    @Override
    protected boolean isSupply(ItemStack stack) {
        return Currency.denomination(stack).isPresent() && !stack.has(ZmDataComponents.MINTING);
    }

    @Override
    protected ItemStack supply(ItemStack stack, boolean simulate) {
        Optional<MintRegistry.Mint> mint = mint();
        long value = mint.isEmpty() ? 0 : MintOfficeLogic.coverValue(level.getServer(), stack);
        if (value <= 0) {
            return stack;
        }
        if (!simulate) {
            MintRegistry.get(level.getServer()).addCover(mint.get().id(), value);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void destroy() {
        super.destroy();
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stamp);
        stamp = ItemStack.EMPTY;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("Sealed", !stamp.isEmpty());
        if (!clientPacket) {
            tag.put("Stamp", stamp.saveOptional(registries));
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        stamp = clientPacket
                ? (tag.getBoolean("Sealed") ? new ItemStack(ZmItems.SEAL_STAMP.get()) : ItemStack.EMPTY)
                : ItemStack.parseOptional(registries, tag.getCompound("Stamp"));
    }
}
