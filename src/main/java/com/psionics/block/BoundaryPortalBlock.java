package com.psionics.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

/**
 * 交界传送门：双向门。
 * 主世界一侧走进去 → 传送到交界维度，落点传送门固定生成在 x=0, z=0 的
 * 长廊顶面上（3x3 门洞，正对 Z 轴），永远在地表、不埋地底；
 * 交界维度一侧走进去 → 回到主世界进入前的位置。
 */
public class BoundaryPortalBlock extends Block {

    private static final String COOLDOWN_KEY = "goldworks_boundary_cooldown";
    private static final String RETURN_X_KEY = "goldworks_boundary_return_x";
    private static final String RETURN_Y_KEY = "goldworks_boundary_return_y";
    private static final String RETURN_Z_KEY = "goldworks_boundary_return_z";

    private static final ResourceLocation BOUNDARY_DIM =
            new ResourceLocation("goldworks", "boundary_dim");
    private static final ResourceLocation OVERWORLD =
            new ResourceLocation("minecraft", "overworld");

    /** 交界维度固定落点：长廊顶面上的门洞左下角（内部 3x3，y=65..67） */
    private static final BlockPos FIXED_LANDING = new BlockPos(0, 65, 0);

    private static final VoxelShape SHAPE_X = Block.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape SHAPE_Z = Block.box(6, 0, 0, 10, 16, 16);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    private final Supplier<Block> frameBlock;

    public BoundaryPortalBlock(Properties props, Supplier<Block> frameBlock) {
        super(props);
        this.frameBlock = frameBlock;
    }

    @Override
    protected void createBlockStateDefinition(
            net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AXIS);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        if (!(level instanceof ServerLevel serverLevel)) return;

        long now = serverLevel.getGameTime();
        if (now < player.getPersistentData().getLong(COOLDOWN_KEY)) return;
        player.getPersistentData().putLong(COOLDOWN_KEY, now + 80L); // 4 秒冷却

        // 自愈登记：旧版本开的未登记门，穿过一次即纳入同维度唯一管理
        var regData = com.psionics.world.BoundaryPortalSavedData.get(serverLevel.getServer());
        if (regData != null) {
            regData.set(serverLevel.dimension().location(),
                    new com.psionics.world.BoundaryPortalSavedData.BlockPosHolder(
                            pos.getX(), pos.getY(), pos.getZ()));
        }

        boolean inBoundary = serverLevel.dimension().location().equals(BOUNDARY_DIM);
        ResourceLocation dest = inBoundary ? OVERWORLD : BOUNDARY_DIM;
        ServerLevel target = serverLevel.getServer().getLevel(
                ResourceKey.create(Registries.DIMENSION, dest));
        if (target == null) return;

        level.playSound(null, pos, SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 1.0F);

        BlockPos landing;
        if (inBoundary) {
            // 回主世界：回到进入交界维度前的位置
            landing = getReturnPos(player, pos);
        } else {
            // 去交界维度：固定在 0,0 的长廊顶面传送门，并记下回程坐标
            landing = FIXED_LANDING;
            player.getPersistentData().putInt(RETURN_X_KEY, pos.getX());
            player.getPersistentData().putInt(RETURN_Y_KEY, pos.getY());
            player.getPersistentData().putInt(RETURN_Z_KEY, pos.getZ());
        }

        if (!(target.getBlockState(landing).getBlock() instanceof BoundaryPortalBlock)) {
            buildPortal(target, landing);
        }

        // 玩家站到门旁一格，避免落地即在门内反复触发
        BlockPos stand = landing;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = landing.relative(d);
            if (target.getBlockState(side).isAir() && target.getBlockState(side.above()).isAir()) {
                stand = side;
                break;
            }
        }
        player.teleportTo(target, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        target.playSound(null, stand, SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 1.0F);
        player.sendSystemMessage(Component.translatable(inBoundary
                ? "message.goldworks.portal_back" : "message.goldworks.portal_enter"));
    }

    /** 回程落点：优先用进入时记录的位置；记录丢失就在同一 XZ 的地表重建 */
    private BlockPos getReturnPos(ServerPlayer player, BlockPos portalPos) {
        var data = player.getPersistentData();
        if (data.contains(RETURN_X_KEY)) {
            BlockPos stored = new BlockPos(data.getInt(RETURN_X_KEY),
                    data.getInt(RETURN_Y_KEY), data.getInt(RETURN_Z_KEY));
            ServerLevel overworld = player.server.getLevel(
                    ResourceKey.create(Registries.DIMENSION, OVERWORLD));
            if (overworld != null) {
                if (overworld.getBlockState(stored).getBlock() instanceof BoundaryPortalBlock) {
                    return stored;
                }
                // 原门没了：在同一 XZ 的地表重建
                int top = Math.min(overworld.getMaxBuildHeight(), 190);
                for (int y = top; y > overworld.getMinBuildHeight() + 1; y--) {
                    BlockPos p = new BlockPos(stored.getX(), y, stored.getZ());
                    BlockState ground = overworld.getBlockState(p.below());
                    if (!ground.isAir() && ground.isSolidRender(overworld, p.below())
                            && overworld.getBlockState(p).isAir()
                            && overworld.getBlockState(p.above()).isAir()) {
                        return p;
                    }
                }
                return stored;
            }
        }
        // 没有记录：退回同坐标
        return portalPos;
    }

    /**
     * 搭一扇 3x3 门洞的交界传送门：门洞正对 Z 轴（薄片沿 X 展开），
     * 底边框落在长廊顶面（交界维度里与长廊同材质，天衣无缝）。
     */
    private void buildPortal(ServerLevel target, BlockPos landing) {
        Block frame = frameBlock.get();
        BlockState portal = defaultBlockState().setValue(AXIS, Direction.Axis.X);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                boolean border = dx == -2 || dx == 2 || dy == -1 || dy == 3;
                if (border) {
                    target.setBlock(landing.offset(dx, dy, 0), frame.defaultBlockState(), 3);
                }
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                target.setBlock(landing.offset(dx, dy, 0), portal, 3);
            }
        }

        // 自动搭门后登记到目标维度，纳入同维度唯一管理
        var regData = com.psionics.world.BoundaryPortalSavedData.get(target.getServer());
        if (regData != null) {
            regData.set(target.dimension().location(),
                    new com.psionics.world.BoundaryPortalSavedData.BlockPosHolder(
                            landing.getX(), landing.getY(), landing.getZ()));
        }
    }

    /** 打掉任意一格传送门，整扇门一起消失（地狱门行为） */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!level.isClientSide && !(newState.getBlock() instanceof BoundaryPortalBlock)) {
            // 当前登记的唯一门被拆掉时清除记录，方便再开新门
            if (level instanceof ServerLevel serverLevel) {
                var data = com.psionics.world.BoundaryPortalSavedData.get(serverLevel.getServer());
                if (data != null && data.matches(serverLevel.dimension().location(),
                        pos.getX(), pos.getY(), pos.getZ())) {
                    data.clear(serverLevel.dimension().location());
                }
            }
            for (Direction d : Direction.values()) {
                BlockPos n = pos.relative(d);
                if (level.getBlockState(n).getBlock() instanceof BoundaryPortalBlock) {
                    level.setBlock(n, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    /** 邻居变化时重新验证门框：框架被拆整扇门塌掉 */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                BlockPos fromPos, boolean moving) {
        super.neighborChanged(state, level, pos, neighborBlock, fromPos, moving);
        if (level.isClientSide) return;
        if (SpiritPortalBlock.measureInterior(level, pos, frameBlock.get(), this) == null) {
            level.playSound(null, pos, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }
}
