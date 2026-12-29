package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.GoldDrawerBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 存储抽屉：只存一种物品，容量 4096。右键存入手持物品，潜行右键取一组，空手查看存量。
 */
public class GoldDrawerBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public GoldDrawerBlock(Properties props) {
        super(props);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GoldDrawerBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof GoldDrawerBlockEntity drawer)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (!held.isEmpty()) {
                // 存入手持物品（整组）
                ItemStack rest = drawer.insert(held.copy());
                if (rest.isEmpty()) {
                    player.setItemInHand(hand, ItemStack.EMPTY);
                    level.sendBlockUpdated(pos, state, state, 2);
                } else if (rest.getCount() != held.getCount()) {
                    player.setItemInHand(hand, rest);
                    level.sendBlockUpdated(pos, state, state, 2);
                } else {
                    player.displayClientMessage(Component.translatable("msg.goldworks.drawer_full")
                            .withStyle(ChatFormatting.RED), true);
                }
            } else if (player.isShiftKeyDown()) {
                // 潜行空手：取出一组
                ItemStack out = drawer.takeGroup();
                if (!out.isEmpty()) {
                    if (!player.getInventory().add(out)) {
                        net.minecraft.world.Containers.dropItemStack(level, player.getX(), player.getY(), player.getZ(), out);
                    }
                    level.sendBlockUpdated(pos, state, state, 2);
                }
            } else {
                // 空手：查看存量
                if (drawer.isEmpty()) {
                    player.displayClientMessage(Component.translatable("msg.goldworks.drawer_empty")
                            .withStyle(ChatFormatting.GRAY), true);
                } else {
                    player.displayClientMessage(Component.translatable("msg.goldworks.drawer_count",
                            drawer.getStored().getHoverName(), drawer.getCount()), true);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof GoldDrawerBlockEntity drawer) {
            drawer.dropContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
