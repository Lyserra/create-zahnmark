package de.lyserra.zahnmark.post;

import com.simibubi.create.foundation.block.IBE;
import de.lyserra.zahnmark.block.FacingBlock;
import de.lyserra.zahnmark.registry.ZmBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A player's own mailbox, or a post office counter for everyone. Mail can be posted at both. */
public class PostBlock extends FacingBlock implements IBE<PostBlockEntity> {
    private static final VoxelShape MAILBOX_SHAPE = Block.box(2, 0, 3, 14, 15, 13);
    private final boolean mailbox;

    public PostBlock(boolean mailbox, Properties properties) {
        super(properties);
        this.mailbox = mailbox;
    }

    public boolean isMailbox() {
        return mailbox;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return mailbox ? MAILBOX_SHAPE : super.getShape(state, level, pos, context);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (mailbox && placer instanceof ServerPlayer player) {
            withBlockEntityDo(level, pos, box -> box.setOwner(player.getUUID()));
            PostRegistry registry = PostRegistry.get(player.server);
            registry.remember(player.getUUID(), player.getGameProfile().getName());
            registry.setMailbox(player.getUUID(), GlobalPos.of(level.dimension(), pos));
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (mailbox && !state.is(newState.getBlock()) && level.getServer() != null
                && level.getBlockEntity(pos) instanceof PostBlockEntity box && box.owner() != null) {
            PostRegistry.get(level.getServer()).removeMailbox(box.owner(), GlobalPos.of(level.dimension(), pos));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!Post.isMail(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            withBlockEntityDo(level, pos, post -> post.showSend(serverPlayer, ""));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            withBlockEntityDo(level, pos, post -> post.open(serverPlayer));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public Class<PostBlockEntity> getBlockEntityClass() {
        return PostBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PostBlockEntity> getBlockEntityType() {
        return ZmBlockEntities.POST.get();
    }
}
