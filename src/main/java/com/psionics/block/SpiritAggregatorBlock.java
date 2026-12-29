package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritAggregatorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 灵能汇聚器：魔法装置，没有界面。
 * 带灵能球属性的术式打中它时，把灵能按 1:10 转成相邻魔法模组装置的能量
 * （魔力盆充魔力、魔源罐充魔源……），只对魔法类模组生效。
 */
public class SpiritAggregatorBlock extends Block implements EntityBlock {

    /** 碰撞箱与模型一致：底座 + 金边 + 柱身 + 顶部晶体 */
    public static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 3, 16),
            Block.box(1, 3, 1, 15, 4, 15),
            Block.box(4, 4, 4, 12, 10, 12),
            Block.box(5, 10, 5, 11, 16, 11));

    public SpiritAggregatorBlock(Properties props) {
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritAggregatorBlockEntity(pos, state);
    }
}
