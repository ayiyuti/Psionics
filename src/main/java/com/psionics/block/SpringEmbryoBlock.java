package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpringEmbryoBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 涌泉原胚：注入石板转化原矿得到的胚胎。
 * 放在灵能扩散核心下方 3x3x1 范围内会慢慢演化成真正的涌泉；
 * 挖掉即消散（无掉落）。
 */
public class SpringEmbryoBlock extends Block implements EntityBlock {

    /** 碰撞箱与模型一致：基座 + 三根晶体柱 */
    public static final VoxelShape SHAPE = Shapes.or(
            Block.box(3, 0, 3, 13, 2, 13),
            Block.box(6, 2, 6, 10, 12, 10),
            Block.box(3, 2, 3, 7, 9, 7),
            Block.box(9, 2, 9, 13, 8, 13));

    public SpringEmbryoBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                               BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpringEmbryoBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.SPRING_EMBRYO_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<SpringEmbryoBlockEntity>) SpringEmbryoBlockEntity::serverTick
                : null;
    }
}
