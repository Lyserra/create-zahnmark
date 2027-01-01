package de.lyserra.zahnmark.post;

import de.lyserra.zahnmark.bank.Bank;
import de.lyserra.zahnmark.bank.Transaction;
import de.lyserra.zahnmark.colony.CityAccounts;
import de.lyserra.zahnmark.colony.Colonies;
import de.lyserra.zahnmark.config.ZmConfig;
import de.lyserra.zahnmark.currency.Cash;
import de.lyserra.zahnmark.device.Device;
import de.lyserra.zahnmark.network.DeviceViewPayload;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import de.lyserra.zahnmark.registry.ZmItems;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class PostBlockEntity extends BlockEntity implements Device {
    private static final int MAX_STAMPS_PER_PURCHASE = 64;
    private UUID owner;

    public PostBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public UUID owner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    private boolean isMailbox() {
        return getBlockState().getBlock() instanceof PostBlock block && block.isMailbox();
    }

    /** Mail is handed out at the recipient's own mailbox, or at any post office if they have none. */
    private boolean handsOutTo(ServerPlayer player) {
        PostRegistry registry = PostRegistry.get(player.server);
        GlobalPos here = GlobalPos.of(level.dimension(), worldPosition);
        return isMailbox() ? registry.mailbox(player.getUUID()).filter(here::equals).isPresent()
                : registry.mailbox(player.getUUID()).isEmpty();
    }

    public void open(ServerPlayer player) {
        if (!isMailbox()) {
            showOffice(player, "");
        } else if (!handsOutTo(player)) {
            player.displayClientMessage(Component.translatable("zahnmark.post.foreign_mailbox"), true);
        } else {
            int count = Post.collect(player);
            player.displayClientMessage(count == 0 ? Component.translatable("zahnmark.post.no_mail")
                    : Component.translatable("zahnmark.post.collected", count), true);
        }
    }

    public void showSend(ServerPlayer player, String messageKey) {
        ItemStack mail = Post.heldMail(player);
        CompoundTag view = new CompoundTag();
        if (!mail.isEmpty()) {
            Address address = mail.get(ZmDataComponents.ADDRESS);
            view.putString("mail", mail.getHoverName().getString());
            view.putString("recipient", address == null ? "" : address.recipientName());
            view.putBoolean("addressed", address != null);
            for (MailTier tier : MailTier.values()) {
                view.putInt("stamps" + tier.ordinal(), Post.stampsNeeded(mail, tier));
                view.putInt("seconds" + tier.ordinal(), tier.ticks() / 20);
            }
        }
        view.putInt("owned", player.getInventory().countItem(ZmItems.POSTAGE_STAMP.get()));
        view.putString("message", messageKey);
        DeviceViewPayload.send(player, worldPosition, "mail", view);
    }

    private void showOffice(ServerPlayer player, String messageKey) {
        CompoundTag view = new CompoundTag();
        view.putInt("waiting", handsOutTo(player) ? PostRegistry.get(player.server).waiting(player.getUUID()) : -1);
        view.putLong("price", ZmConfig.STAMP_PRICE.get());
        view.putString("message", messageKey);
        DeviceViewPayload.send(player, worldPosition, "post_office", view);
    }

    @Override
    public void request(ServerPlayer player, String action, String text, long number) {
        switch (action) {
            case "send" -> showSend(player,
                    Post.send(player, Post.heldMail(player), text, MailTier.byIndex(number)).translationKey());
            case "buy" -> {
                if (!isMailbox()) {
                    showOffice(player, buyStamps(player, (int) Mth.clamp(number, 1, MAX_STAMPS_PER_PURCHASE))
                            ? "zahnmark.post.bought" : "zahnmark.bank.result.insufficient_funds");
                }
            }
            case "collect" -> {
                if (!isMailbox() && handsOutTo(player)) {
                    Post.collect(player);
                    showOffice(player, "");
                }
            }
            default -> {
            }
        }
    }

    /** Sells stamps for cash. The money goes to the city the post office stands in, if there is one. */
    private boolean buyStamps(ServerPlayer player, int count) {
        long price = Math.multiplyExact(ZmConfig.STAMP_PRICE.get(), (long) count);
        if (!Cash.pay(player, price)) {
            return false;
        }
        player.getInventory().placeItemBackInInventory(new ItemStack(ZmItems.POSTAGE_STAMP.get(), count));
        if (price > 0) {
            Colonies.mintAt((ServerLevel) level, worldPosition)
                    .flatMap(mint -> CityAccounts.find(player.server, mint.id()))
                    .ifPresent(city -> Bank.get(player.server).credit(city.iban(), player.getGameProfile().getName(), price,
                            "", Transaction.Type.SALE, System.currentTimeMillis()));
        }
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }
}
