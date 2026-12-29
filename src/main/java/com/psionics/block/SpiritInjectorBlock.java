package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritInjectorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 灵脉注入石板：半砖大小的魔法装置。
 * 点对点绑定：权杖潜行+右键台座选中，再右键注入石板完成绑定（一对一/一对多）；
 * 之后消耗台座石板的灵能，把下方 3x3 的九格充盈灵脉（或同种矿石）逐格转化为涌泉原胚。
 */
public class SpiritInjectorBlock extends Block implements EntityBlock {

    /** 碰撞箱与模型一致：底座 + 金边 + 石板层 + 悬浮晶体 */
    public static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 4, 16),
            Block.box(2, 4, 2, 14, 7, 14),
            Block.box(5, 9, 5, 11, 13, 11));

    public SpiritInjectorBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                               BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                        BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() == GoldWorks.SPIRIT_WAND.get()) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof SpiritInjectorBlockEntity injector) {
                if (com.psionics.item.SpiritWandItem.getMode(held)
                        == com.psionics.item.SpiritWandItem.MODE_LINK) {
                    injector.toggleBinding(player, held);
                } else {
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "长按 R 呼出权杖轮盘，切到「设备连接」后再右键装置"), true);
                }
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritInjectorBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.SPIRIT_INJECTOR_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<SpiritInjectorBlockEntity>) SpiritInjectorBlockEntity::serverTick
                : null;
    }
}
