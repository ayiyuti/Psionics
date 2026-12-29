package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.GoldFluidPipeBlockEntity;
import com.psionics.util.IWrenchConfigurable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 流体管道：自动连接相邻的管道和储液设备，把液体从产出端搬到消耗端。
 */
public class GoldFluidPipeBlock extends Block implements EntityBlock {
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    private static final VoxelShape CENTER = Block.box(5, 5, 5, 11, 11, 11);
    private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    public GoldFluidPipeBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any()
                .setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
                .setValue(WEST, false).setValue(UP, false).setValue(DOWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    /** 相邻方块能不能连：是管道，或者有流体接口。物品管道子类重写为物品栏判定 */
    public boolean connectsTo(BlockGetter level, BlockPos pos, Direction dir) {
        BlockPos np = pos.relative(dir);
        BlockState ns = level.getBlockState(np);
        if (ns.getBlock() instanceof GoldFluidPipeBlock) return true;
        BlockEntity be = level.getBlockEntity(np);
        return be != null && be.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER, dir.getOpposite()).isPresent();
    }

    /** 实际连接判定：本面没被扳手关闭、对面（若为管道）那面也没被关闭，且邻接设备可连。任一侧关闭即断开 */
    public boolean effectiveConnects(BlockGetter level, BlockPos pos, Direction dir) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof IWrenchConfigurable cfg && cfg.faceMode(dir) == IWrenchConfigurable.MODE_NONE) return false;
        BlockPos np = pos.relative(dir);
        BlockEntity nbe = level.getBlockEntity(np);
        if (nbe instanceof IWrenchConfigurable ncfg
                && ncfg.faceMode(dir.getOpposite()) == IWrenchConfigurable.MODE_NONE) return false;
        return connectsTo(level, pos, dir);
    }

    /** 模式切换后刷新该面的连接属性（关闭 = 断开，重新开启 = 恢复连接） */
    public static void refreshFaceState(Level level, BlockPos pos, Direction face) {
        BlockState st = level.getBlockState(pos);
        if (st.getBlock() instanceof GoldFluidPipeBlock pipe) {
            BlockState ns = st.setValue(propFor(face), pipe.effectiveConnects(level, pos, face));
            if (ns != st) level.setBlock(pos, ns, 3);
        }
    }

    public static BooleanProperty propFor(Direction dir) {
        return switch (dir) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            case UP -> UP;
            case DOWN -> DOWN;
        };
    }

    /**
     * 判断点击位置落在哪根连接短管上（短管 = 截面 4/16..12/16、从中心块延伸到方块面的部分）。
     * 朝机器的面贴在邻居上点不到，玩家实际点的是短管的侧面，
     * 按点击坐标判断落在哪根短管的体积内。不在任何短管上返回 null。
     */
    public static Direction stubDirection(BlockPos pos, net.minecraft.world.phys.Vec3 hit) {
        double x = hit.x - pos.getX();
        double y = hit.y - pos.getY();
        double z = hit.z - pos.getZ();
        double eps = 0.001;
        double lo = 4 / 16.0 - eps, hi = 12 / 16.0 + eps;
        boolean inX = x > lo && x < hi;
        boolean inY = y > lo && y < hi;
        boolean inZ = z > lo && z < hi;
        // 轴向坐标已进入该方向短管的延伸段（超出中心块 5..11）即命中
        if (inX && inZ && y >= 11 / 16.0 - eps) return Direction.UP;
        if (inX && inZ && y <= 5 / 16.0 + eps) return Direction.DOWN;
        if (inY && inZ && x >= 11 / 16.0 - eps) return Direction.EAST;
        if (inY && inZ && x <= 5 / 16.0 + eps) return Direction.WEST;
        if (inX && inY && z >= 11 / 16.0 - eps) return Direction.SOUTH;
        if (inX && inY && z <= 5 / 16.0 + eps) return Direction.NORTH;
        return null;
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = defaultBlockState();
        for (Direction dir : Direction.values()) {
            state = state.setValue(propFor(dir), effectiveConnects(level, pos, dir));
        }
        return state;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.setValue(propFor(dir), effectiveConnects(level, pos, dir));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        VoxelShape shape = buildShape(state, 5);
        // 关闭断开的连接：留一截封口短管，看得见摸得着，方便扳手点回来重新开启
        if (level != null) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof IWrenchConfigurable cfg) {
                for (Direction dir : Direction.values()) {
                    if (!state.getValue(propFor(dir))
                            && cfg.faceMode(dir) == IWrenchConfigurable.MODE_NONE
                            && connectsTo(level, pos, dir)) {
                        shape = Shapes.or(shape, NUBS[dir.ordinal()]);
                    }
                }
            }
        }
        return shape;
    }

    /** 封口短管：截面 4..12，从管身边缘 11/16 伸到 14/16，与渲染的敞开管口一致 */
    private static final VoxelShape[] NUBS = {
            Block.box(4, 2, 4, 12, 5, 12),    // DOWN
            Block.box(4, 11, 4, 12, 14, 12),  // UP
            Block.box(4, 4, 2, 12, 12, 5),    // NORTH
            Block.box(4, 4, 11, 12, 12, 14),  // SOUTH
            Block.box(2, 4, 4, 5, 12, 12),    // WEST
            Block.box(11, 4, 4, 14, 12, 12),  // EAST
    };

    /**
     * 中心块 c..16-c，连接短管截面加宽到 4..12（与渲染的彩色连接头一致，
     * 输入模式喇叭口也是 4..12），保证玩家点到的连接头就是可点击区域；c=5 即普通管道。
     */
    protected static VoxelShape buildShape(BlockState s, int c) {
        VoxelShape shape = Block.box(c, c, c, 16 - c, 16 - c, 16 - c);
        if (s.getValue(NORTH)) shape = Shapes.or(shape, Block.box(4, 4, 0, 12, 12, 5));
        if (s.getValue(SOUTH)) shape = Shapes.or(shape, Block.box(4, 4, 11, 12, 12, 16));
        if (s.getValue(WEST)) shape = Shapes.or(shape, Block.box(0, 4, 4, 5, 12, 12));
        if (s.getValue(EAST)) shape = Shapes.or(shape, Block.box(11, 4, 4, 16, 12, 12));
        if (s.getValue(UP)) shape = Shapes.or(shape, Block.box(4, 11, 4, 12, 16, 12));
        if (s.getValue(DOWN)) shape = Shapes.or(shape, Block.box(4, 0, 4, 12, 5, 12));
        return shape;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GoldFluidPipeBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.PIPE_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<GoldFluidPipeBlockEntity>) GoldFluidPipeBlockEntity::serverTick
                : null;
    }
}
