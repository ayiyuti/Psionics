package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.GoldFluidPipeBlockEntity;
import com.psionics.blockentity.GoldPipeValveBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 管道开关阀：右键切换开/关，红石信号强制关闭。外观与管道一致自动连接。
 */
public class GoldPipeValveBlock extends GoldFluidPipeBlock {
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    public GoldPipeValveBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(OPEN, true));
    }

    public BooleanProperty OPEN() {
        return OPEN;
    }

    private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.computeIfAbsent(state, s -> buildShape(s, 4));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GoldPipeValveBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            boolean open = !state.getValue(OPEN);
            level.setBlock(pos, state.setValue(OPEN, open), 3);
            player.displayClientMessage(Component.translatable(open
                    ? "msg.goldworks.valve_opened" : "msg.goldworks.valve_closed"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.VALVE_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<GoldPipeValveBlockEntity>) GoldFluidPipeBlockEntity::serverTick
                : null;
    }
}
