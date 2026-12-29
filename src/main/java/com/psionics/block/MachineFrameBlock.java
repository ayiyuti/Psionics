package com.psionics.block;

import com.psionics.blockentity.MachineFrameBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * 通用多方块基座：铺在多方块结构底层，核心成型后由核心把基座切到 hidden 状态（隐形），
 * 由核心的大模型整体渲染；隐藏时碰撞箱按渲染模型计算（底板 + 机身截面）。
 * 隐藏状态下作为能力代理：电缆/管道接到基座上，等效于接到机器上。
 * 拐角基座带升级插孔：手持模块物品右键插入，潜行空手右键取出。
 * 以后的多方块结构可复用这个基座。
 */
public class MachineFrameBlock extends Block implements EntityBlock {
    public static final BooleanProperty HIDDEN = BooleanProperty.create("hidden");
    /** 插孔模块状态：0 无 1 速度 2 聚能 3 时运 4 精准 */
    public static final IntegerProperty MODULE = IntegerProperty.create("module", 0, 4);
    /** 是否为结构的拐角位（成型后渲染金色机身，可插模块）；边位隐形由核心大模型渲染 */
    public static final BooleanProperty CORNER = BooleanProperty.create("corner");

    public MachineFrameBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any()
                .setValue(HIDDEN, Boolean.FALSE).setValue(MODULE, 0).setValue(CORNER, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HIDDEN, MODULE, CORNER);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MachineFrameBlockEntity frame)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        ItemStack current = frame.getModule();

        if (current.isEmpty()) {
            // 插入：仅拐角位有插孔；手持模块物品且插孔为空
            if (state.getValue(CORNER) && !held.isEmpty() && MachineFrameBlockEntity.moduleIndexOf(held) > 0) {
                if (!level.isClientSide) {
                    ItemStack one = held.copy();
                    one.setCount(1);
                    frame.setModule(one);
                    if (!player.getAbilities().instabuild) held.shrink(1);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        } else {
            // 取出：潜行空手右键，无损取出
            if (player.isShiftKeyDown() && held.isEmpty()) {
                if (!level.isClientSide) {
                    ItemStack out = frame.takeModule();
                    if (!out.isEmpty() && !player.getInventory().add(out)) {
                        player.drop(out, false);
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            // 插孔已有模块时提示占用（不吞事件）
            return InteractionResult.PASS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        // 真正被破坏（而非 HIDDEN/MODULE 属性切换）时，掉出插孔中的模块
        if (state.getBlock() != newState.getBlock()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof MachineFrameBlockEntity frame) {
                ItemStack module = frame.getModule();
                if (!module.isEmpty()) {
                    popResource(level, pos, module);
                }
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return getMachineShape(state, level, pos);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return getMachineShape(state, level, pos);
    }

    private VoxelShape getMachineShape(BlockState state, BlockGetter level, BlockPos pos) {
        if (!state.getValue(HIDDEN)) return Shapes.block();
        // 找上方 3x3 内的成型核心，确定本基座相对核心的偏移，按大模型取截面
        BlockPos above = pos.above();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockState s = level.getBlockState(above.offset(dx, 0, dz));
                if (s.getBlock() instanceof SpiritHarvesterCoreBlock
                        && s.getValue(SpiritHarvesterCoreBlock.FORMED)) {
                    return frameShape(-dx, -dz);
                }
            }
        }
        return Shapes.block();
    }

    /** 基座相对核心偏移 (dx,dz) 时的碰撞：底板 3px + 机身截面（与渲染模型一致） */
    public static VoxelShape frameShape(int dx, int dz) {
        VoxelShape shape = Block.box(0, 0, 0, 16, 3, 16); // 底板
        boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
        boolean edge = (Math.abs(dx) == 1) != (Math.abs(dz) == 1);
        if (corner) {
            shape = Shapes.or(shape, Block.box(0, 3, 0, 16, 16, 16)); // 角柱：满高
        } else if (edge) {
            shape = Shapes.or(shape, Block.box(0, 3, 0, 16, 9, 16)); // 边墙：矮墙
        } else {
            shape = Shapes.or(shape, Block.box(0, 3, 0, 16, 16, 16)); // 中央塔基：满高
        }
        return shape;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineFrameBlockEntity(pos, state);
    }
}
