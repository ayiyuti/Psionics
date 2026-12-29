package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpellRelayMultiBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 多相中继器：单相中继器的多目标版——可绑定最多 3 个目标，
 * 光束到来时同时朝每个绑定目标续射，每个目标都完整落一次术式效果。
 * 六个朝向（放置时喷口指向玩家所视的水平方向），可链式串联。
 * 权杖「设备连接」模式右键开始绑定（每次绑定追加一个目标），潜行右键清除全部。
 */
public class SpellRelayMultiBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    /**
     * 北向基准模型碰撞箱（按模型实际大小，遵守碰撞箱约定）：
     * 石座底 12×3×12 + 机身 8×7×8 + 顶晶体柱 6×4×6
     */
    private static final double[][] BASE_BOXES = {
            {2.0, 0.0, 2.0, 14.0, 3.0, 14.0},     // 石座底
            {4.0, 3.0, 4.0, 12.0, 10.0, 12.0},    // 机身
            {5.0, 10.0, 5.0, 11.0, 14.0, 11.0},   // 顶晶体柱
    };
    private static final VoxelShape[] SHAPES = buildShapes();

    public SpellRelayMultiBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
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
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                               BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                        BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    private static VoxelShape[] buildShapes() {
        VoxelShape[] shapes = new VoxelShape[6];
        for (Direction dir : Direction.values()) {
            VoxelShape s = Shapes.empty();
            for (double[] b : BASE_BOXES) {
                int[] r = rotateBox(b, dir);
                s = Shapes.or(s, Block.box(r[0], r[1], r[2], r[3], r[4], r[5]));
            }
            shapes[dir.get3DDataValue()] = s;
        }
        return shapes;
    }

    /** 北向基准箱体按六个朝向旋转（与发射器同款算法） */
    private static int[] rotateBox(double[] b, Direction dir) {
        return switch (dir) {
            case NORTH -> new int[]{(int) Math.round(b[0]), (int) Math.round(b[1]), (int) Math.round(b[2]),
                    (int) Math.round(b[3]), (int) Math.round(b[4]), (int) Math.round(b[5])};
            case SOUTH -> new int[]{(int) Math.round(16 - b[3]), (int) Math.round(b[1]), (int) Math.round(16 - b[5]),
                    (int) Math.round(16 - b[0]), (int) Math.round(b[4]), (int) Math.round(16 - b[2])};
            case EAST -> new int[]{(int) Math.round(b[2]), (int) Math.round(b[1]), (int) Math.round(16 - b[3]),
                    (int) Math.round(b[5]), (int) Math.round(b[4]), (int) Math.round(16 - b[0])};
            case WEST -> new int[]{(int) Math.round(16 - b[5]), (int) Math.round(b[1]), (int) Math.round(b[0]),
                    (int) Math.round(16 - b[2]), (int) Math.round(b[4]), (int) Math.round(b[3])};
            case DOWN -> new int[]{(int) Math.round(b[0]), (int) Math.round(b[2]), (int) Math.round(b[1]),
                    (int) Math.round(b[3]), (int) Math.round(b[5]), (int) Math.round(b[4])};
            case UP -> new int[]{(int) Math.round(b[0]), (int) Math.round(16 - b[5]), (int) Math.round(16 - b[4]),
                    (int) Math.round(b[3]), (int) Math.round(16 - b[2]), (int) Math.round(16 - b[1])};
        };
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SpellRelayMultiBlockEntity relay)) {
            return InteractionResult.PASS;
        }
        // 权杖：设备连接模式下两步绑定（与发射器同款，每次追加一个目标）
        if (player.getItemInHand(hand).getItem() == GoldWorks.SPIRIT_WAND.get()) {
            ItemStack held = player.getItemInHand(hand);
            if (com.psionics.item.SpiritWandItem.getMode(held)
                    == com.psionics.item.SpiritWandItem.MODE_LINK) {
                if (player.isShiftKeyDown()) {
                    if (!level.isClientSide) {
                        int n = relay.getTargetCount();
                        relay.clearBindings();
                        player.displayClientMessage(Component.literal(
                                n > 0 ? "已清除全部 " + n + " 个绑定，多相中继器恢复沿朝向续射"
                                      : "多相中继器本来就没有绑定"), true);
                    }
                    return InteractionResult.CONSUME;
                }
                // 权杖已有待绑定设备且不是本方块：让位给权杖 useOn 完成绑定，不覆盖待绑定状态
                BlockPos pending = com.psionics.item.SpiritWandItem.getPendingEmitter(held);
                if (pending != null && !pending.equals(pos)) {
                    return InteractionResult.PASS;
                }
                if (!level.isClientSide) {
                    com.psionics.item.SpiritWandItem.setPendingEmitter(held, pos);
                    player.displayClientMessage(Component.literal(
                            "开始绑定：再右键目标方块追加一个目标（最多 " + SpellRelayMultiBlockEntity.MAX_TARGETS
                                    + " 个，再点已绑定的方块解绑，潜行右键清除全部）"), true);
                    level.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.2F);
                }
                return InteractionResult.CONSUME;
            } else {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.literal(
                            "长按 R 切到「设备连接」后，右键多相中继器开始绑定（潜行右键清除全部绑定）"), true);
                }
                return InteractionResult.CONSUME;
            }
        }
        // 空手右键：看状态
        if (player.getItemInHand(hand).isEmpty()) {
            if (!level.isClientSide) {
                int n = relay.getTargetCount();
                if (n > 0) {
                    player.displayClientMessage(Component.literal(
                            "多相中继器：已绑定 " + n + "/" + SpellRelayMultiBlockEntity.MAX_TARGETS
                                    + " 个目标，光束会同时朝它们续射"), true);
                } else {
                    player.displayClientMessage(Component.literal(
                            "多相中继器：沿朝向续射（权杖设备连接模式可绑定最多 "
                                    + SpellRelayMultiBlockEntity.MAX_TARGETS + " 个目标）"), true);
                }
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpellRelayMultiBlockEntity(pos, state);
    }
}
