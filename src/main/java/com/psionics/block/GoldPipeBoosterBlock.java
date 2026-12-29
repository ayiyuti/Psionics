package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.GoldFluidPipeBlockEntity;
import com.psionics.blockentity.GoldPipeBoosterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 管道增压泵：外观与管道一致自动连接，搬运速度 4 倍、缓冲更大。
 */
public class GoldPipeBoosterBlock extends GoldFluidPipeBlock {

    private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    public GoldPipeBoosterBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.computeIfAbsent(state, s -> buildShape(s, 3));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GoldPipeBoosterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.BOOSTER_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<GoldPipeBoosterBlockEntity>) GoldFluidPipeBlockEntity::serverTick
                : null;
    }
}
