package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.GoldItemPipeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 物品管道：自动连接相邻的管道和带物品栏的设备，把物品从产出端搬到消耗端。
 * 连接判定与外形和流体管道一致，仅能力不同（物品栏 vs 流体接口）。
 */
public class GoldItemPipeBlock extends GoldFluidPipeBlock implements EntityBlock {
    public GoldItemPipeBlock(Properties props) {
        super(props);
    }

    @Override
    public boolean connectsTo(BlockGetter level, BlockPos pos, Direction dir) {
        BlockPos np = pos.relative(dir);
        BlockState ns = level.getBlockState(np);
        if (ns.getBlock() instanceof GoldItemPipeBlock) return true;
        // 与搬运同一套判定：物品能力优先，通用容器兜底
        return GoldItemPipeBlockEntity.resolveHandler(level, np, dir.getOpposite()) != null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GoldItemPipeBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.ITEM_PIPE_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<GoldItemPipeBlockEntity>) GoldItemPipeBlockEntity::serverTick
                : null;
    }
}
