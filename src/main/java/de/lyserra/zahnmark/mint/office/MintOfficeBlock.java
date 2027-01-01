package de.lyserra.zahnmark.mint.office;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import de.lyserra.zahnmark.registry.ZmBlockEntities;
import de.lyserra.zahnmark.safe.SafeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.EventHooks;

public class MintOfficeBlock extends HorizontalKineticBlock implements IBE<MintOfficeBlockEntity> {
    /** Unbreakable for machines; whoever may take it apart mines it as if it had this hardness. */
    private static final float OWNER_HARDNESS = 30;

    public MintOfficeBlock(Properties properties) {
        super(properties);
    }

    /** Anyone while it holds no seal; afterwards only the city's owner and admins. */
    public static boolean mayBreak(BlockGetter level, BlockPos pos, Player player) {
        return !(level.getBlockEntity(pos) instanceof MintOfficeBlockEntity office)
                || !office.hasSeal() || office.isOwner(player) || SafeBlock.isAdmin(player);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(HORIZONTAL_FACING).getOpposite();
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof MintOfficeBlockEntity office && office.accepts(stack)) {
            if (player instanceof ServerPlayer serverPlayer) {
                office.useItem(serverPlayer, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            withBlockEntityDo(level, pos, office -> office.show(serverPlayer));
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
    public Class<MintOfficeBlockEntity> getBlockEntityClass() {
        return MintOfficeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MintOfficeBlockEntity> getBlockEntityType() {
        return ZmBlockEntities.MINT_OFFICE.get();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
