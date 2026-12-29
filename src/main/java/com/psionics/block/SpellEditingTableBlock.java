package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpellEditingTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.network.NetworkHooks;

/**
 * 术法编辑台：空术式弹 + 术式核心 + 灵能粉 → 对应术式的术式弹。
 * 核心不消耗，决定编辑成什么术式；每编辑一发消耗一个空术式弹和一份灵能粉。
 * 碰撞箱按模型大小来：底座 + 四腿 + 桌面 + 画布晶体。
 */
public class SpellEditingTableBlock extends Block implements EntityBlock {

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 2, 16),      // 底座
            Block.box(1, 2, 1, 4, 10, 4),       // 四腿
            Block.box(12, 2, 1, 15, 10, 4),
            Block.box(1, 2, 12, 4, 10, 15),
            Block.box(12, 2, 12, 15, 10, 15),
            Block.box(0, 10, 0, 16, 13, 16),    // 桌面
            Block.box(5, 13, 5, 11, 15, 11)     // 画布晶体
    );

    public SpellEditingTableBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpellEditingTableBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.SPELL_EDITING_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<SpellEditingTableBlockEntity>) SpellEditingTableBlockEntity::serverTick
                : null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SpellEditingTableBlockEntity be) {
            // 手持空术式弹：直接按画布编译这一发（消耗手上的弹 + 灵能粉）
            if (player.getItemInHand(hand).is(GoldWorks.BLANK_SPELL_ROUND.get())) {
                String err = be.compileFromHand(player);
                if (err == null) {
                    player.getItemInHand(hand).shrink(1);
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "编译完成：" + be.getGrid().describe()), true);
                } else {
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "编译失败：" + err), true);
                }
                return InteractionResult.SUCCESS;
            }
            NetworkHooks.openScreen((ServerPlayer) player, be, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof SpellEditingTableBlockEntity be) {
                be.dropContents(level, pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
