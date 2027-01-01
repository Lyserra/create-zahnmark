package de.lyserra.zahnmark.safe;

import de.lyserra.zahnmark.block.FacingBlock;

import com.simibubi.create.foundation.block.IBE;
import de.lyserra.zahnmark.config.ZmConfig;
import de.lyserra.zahnmark.network.SafePromptPayload;
import de.lyserra.zahnmark.registry.ZmBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.network.PacketDistributor;

public class SafeBlock extends FacingBlock implements IBE<SafeBlockEntity> {
    /**
     * The block itself is unbreakable, which is what machines such as drills and schematic cannons look at.
     * Owner and admins mine it as if it had this hardness.
     */
    private static final float OWNER_HARDNESS = 30;

    private final SafeTier tier;

    public SafeBlock(SafeTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public SafeTier tier() {
        return tier;
    }

    public static boolean isAdmin(Player player) {
        return player.hasPermissions(ZmConfig.SAFE_ADMIN_LEVEL.get());
    }

    /** Whether the player may take the safe apart: its owner, an admin, or anyone if it was never claimed. */
    public static boolean mayBreak(BlockGetter level, BlockPos pos, Player player) {
        return !(level.getBlockEntity(pos) instanceof SafeBlockEntity safe)
                || !safe.hasOwner() || safe.isOwner(player) || isAdmin(player);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer instanceof Player player) {
            withBlockEntityDo(level, pos, safe -> safe.setOwner(player.getUUID()));
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof SafeBlockEntity safe) {
            boolean owner = safe.isOwner(player);
            if (isAdmin(player) && !owner) {
                serverPlayer.openMenu(safe, buf -> buf.writeByte(tier.rows()));
            } else if (owner && (!safe.hasCode() || player.isSecondaryUseActive())) {
                PacketDistributor.sendToPlayer(serverPlayer, new SafePromptPayload(pos, true));
            } else if (!safe.hasCode()) {
                player.displayClientMessage(Component.translatable("zahnmark.safe.no_code"), true);
            } else {
                PacketDistributor.sendToPlayer(serverPlayer, new SafePromptPayload(pos, false));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (!mayBreak(level, pos, player)) {
            return 0;
        }
        int divisor = EventHooks.doPlayerHarvestCheck(player, state, level, pos) ? 30 : 100;
        return player.getDigSpeed(state, pos) / OWNER_HARDNESS / divisor;
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof SafeBlockEntity safe) {
                Containers.dropContents(level, pos, safe.items());
            }
            level.removeBlockEntity(pos);
        }
    }

    @Override
    public Class<SafeBlockEntity> getBlockEntityClass() {
        return SafeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SafeBlockEntity> getBlockEntityType() {
        return ZmBlockEntities.SAFE.get();
    }
}
