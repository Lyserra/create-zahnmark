package de.lyserra.zahnmark.mint.press;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import de.lyserra.zahnmark.registry.ZmBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

public class MintingPressBlock extends KineticBlock implements IBE<MintingPressBlockEntity> {
    public MintingPressBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.DOWN;
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            withBlockEntityDo(level, pos, press -> serverPlayer.openMenu(press, pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public Class<MintingPressBlockEntity> getBlockEntityClass() {
        return MintingPressBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MintingPressBlockEntity> getBlockEntityType() {
        return ZmBlockEntities.MINTING_PRESS.get();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
