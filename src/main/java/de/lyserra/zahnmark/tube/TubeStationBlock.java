package de.lyserra.zahnmark.tube;

import com.simibubi.create.foundation.block.IBE;
import de.lyserra.zahnmark.block.FacingBlock;
import de.lyserra.zahnmark.registry.ZmBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Where capsules go in and come out. The tube leaves through the top. */
public class TubeStationBlock extends FacingBlock implements IBE<TubeStationBlockEntity> {
    public TubeStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer instanceof Player player) {
            withBlockEntityDo(level, pos, station -> station.setOwner(player.getUUID()));
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            withBlockEntityDo(level, pos, station -> station.show(serverPlayer, ""));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            withBlockEntityDo(level, pos, TubeStationBlockEntity::dropContents);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public Class<TubeStationBlockEntity> getBlockEntityClass() {
        return TubeStationBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends TubeStationBlockEntity> getBlockEntityType() {
        return ZmBlockEntities.TUBE_STATION.get();
    }
}
