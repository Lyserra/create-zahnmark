package de.lyserra.zahnmark.bank;

import com.simibubi.create.foundation.block.IBE;
import de.lyserra.zahnmark.block.FacingBlock;
import de.lyserra.zahnmark.registry.ZmBlockEntities;
import de.lyserra.zahnmark.registry.ZmDataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;

import de.lyserra.zahnmark.registry.ZmMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class BankCounterBlock extends FacingBlock implements IBE<BankCounterBlockEntity> {
    public BankCounterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                    new BankMenu(ZmMenus.BANK.get(), id, inventory, ContainerLevelAccess.create(level, pos), pos),
                    Component.translatable(getDescriptionId())));
            BankActions.sync(serverPlayer, null);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.has(ZmDataComponents.CHECK)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            withBlockEntityDo(level, pos, counter -> counter.showCheck(serverPlayer, ""));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public Class<BankCounterBlockEntity> getBlockEntityClass() {
        return BankCounterBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends BankCounterBlockEntity> getBlockEntityType() {
        return ZmBlockEntities.BANK_COUNTER.get();
    }
}
