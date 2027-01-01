package de.lyserra.zahnmark.commerce;

import de.lyserra.zahnmark.registry.ZmItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import de.lyserra.zahnmark.block.FacingBlock;

import com.simibubi.create.foundation.block.IBE;
import de.lyserra.zahnmark.registry.ZmBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class CashRegisterBlock extends FacingBlock implements IBE<CashRegisterBlockEntity> {
    public CashRegisterBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer instanceof Player player) {
            withBlockEntityDo(level, pos, register -> register.setOwner(player.getUUID()));
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            withBlockEntityDo(level, pos, register -> {
                RegisterActions.emptyDrawer(serverPlayer, register);
                RegisterActions.sync(serverPlayer, register, "", true);
            });
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ZmItems.VERIFIER_UPGRADE.get())
                || !(level.getBlockEntity(pos) instanceof CashRegisterBlockEntity register)
                || register.hasVerifier() || !register.isOwner(player.getUUID())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            register.installVerifier();
            stack.consume(1, player);
            player.displayClientMessage(Component.translatable("zahnmark.register.verifier_installed"), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            withBlockEntityDo(level, pos, CashRegisterBlockEntity::dropContents);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public Class<CashRegisterBlockEntity> getBlockEntityClass() {
        return CashRegisterBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CashRegisterBlockEntity> getBlockEntityType() {
        return ZmBlockEntities.CASH_REGISTER.get();
    }
}
