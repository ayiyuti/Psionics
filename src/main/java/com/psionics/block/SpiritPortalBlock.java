package com.psionics.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 群系传送门方块：无碰撞、发光，实体进入后传送到绑定的维度。
 * 在目标维度落点自动放一个回程传送门，走进去即返回。
 */
public class SpiritPortalBlock extends Block {

    private static final String COOLDOWN_KEY = "goldworks_portal_cooldown";
    private static final ResourceLocation BOUNDARY_DIM =
            new ResourceLocation("goldworks", "boundary_dim");
    /** 传送门薄片：门洞在 X 平面时薄边朝 Z，反之亦然（与原版地狱门一致） */
    private static final VoxelShape SHAPE_X = Block.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape SHAPE_Z = Block.box(6, 0, 0, 10, 16, 16);
    /** 门洞平面朝向：X 或 Z（与原版地狱门一致） */
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis> AXIS =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS;
    /** 门洞尺寸限制（与激活时一致）：最大 21x21，最小 1x2 */
    public static final int MIN_WIDTH = 1, MAX_WIDTH = 21, MIN_HEIGHT = 2, MAX_HEIGHT = 21;

    private final ResourceLocation targetDimension;
    private final java.util.function.Supplier<Block> frameBlock;
    /** 交界维度内镜面回程门用的相对颜色传送门（生灵↔血灵），null 表示同色 */
    private final java.util.function.Supplier<Block> mirrorPortal;
    /** 与主世界的坐标比例：生灵 4、血灵 32（维度 1 格 = 主世界 N 格） */
    private final double coordinateScale;

    public SpiritPortalBlock(Properties props, ResourceLocation targetDimension,
                             java.util.function.Supplier<Block> frameBlock, double coordinateScale) {
        this(props, targetDimension, frameBlock, coordinateScale, null);
    }

    public SpiritPortalBlock(Properties props, ResourceLocation targetDimension,
                             java.util.function.Supplier<Block> frameBlock, double coordinateScale,
                             java.util.function.Supplier<Block> mirrorPortal) {
        super(props);
        this.targetDimension = targetDimension;
        this.frameBlock = frameBlock;
        this.coordinateScale = coordinateScale;
        this.mirrorPortal = mirrorPortal;
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AXIS);
    }

    /** 一次门洞测量的结果：门洞内所有空位 + 门洞平面朝向 */
    public record MeasuredPortal(java.util.List<BlockPos> interior, Direction.Axis axis) {
    }

    public ResourceLocation targetDimension() {
        return targetDimension;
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
        long until = player.getPersistentData().getLong(COOLDOWN_KEY);
        if (now < until) return;
        player.getPersistentData().putLong(COOLDOWN_KEY, now + 80L); // 4 秒冷却

        // 交界维度内：生灵/血灵传送门变成跨 X 轴的镜面门（z 取反，同维度传送）
        if (serverLevel.dimension().location().equals(BOUNDARY_DIM)) {
            BlockPos mirror = new BlockPos(pos.getX(), pos.getY(), -pos.getZ());
            level.playSound(null, pos, SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 1.0F);
            BlockPos landing = findSafeSpot(serverLevel, mirror);
            if (!(serverLevel.getBlockState(landing).getBlock() instanceof SpiritPortalBlock)) {
                // 镜面回程门用相对颜色：生灵门对面是血灵门，血灵门对面是生灵门（门框同色）
                Block mirrorBlock = mirrorPortal != null ? mirrorPortal.get() : null;
                BlockState portalState = defaultBlockState();
                Block frame = frameBlock.get();
                if (mirrorBlock instanceof SpiritPortalBlock mirrorPortalBlock) {
                    portalState = mirrorBlock.defaultBlockState();
                    frame = mirrorPortalBlock.getFrameBlock();
                }
                buildReturnPortal(serverLevel, landing, portalState, frame);
            }
            BlockPos stand = landing;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = landing.relative(d);
                if (serverLevel.getBlockState(side).isAir() && serverLevel.getBlockState(side.above()).isAir()) {
                    stand = side;
                    break;
                }
            }
            player.teleportTo(serverLevel, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5,
                    player.getYRot(), player.getXRot());
            serverLevel.playSound(null, stand, SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 1.0F);
            player.sendSystemMessage(Component.translatable("message.goldworks.boundary_mirror"));
            return;
        }

        // 判断去向：在目标维度就回主世界，否则去目标维度
        boolean inTarget = serverLevel.dimension().location().equals(targetDimension);
        ResourceLocation dest = inTarget
                ? new ResourceLocation("minecraft", "overworld")
                : targetDimension;

        ServerLevel target = serverLevel.getServer().getLevel(
                ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dest));
        if (target == null) return;

        // 传送音效：起跳与落地各响一次
        level.playSound(null, pos, SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 1.0F);

        // 维度坐标换算：去程除以比例，回程乘回比例（生灵 1:4、血灵 1:32）
        BlockPos origin = pos;
        if (inTarget) {
            origin = scalePos(pos, coordinateScale);
        } else if (serverLevel.dimension().location().equals(new ResourceLocation("minecraft", "overworld"))) {
            origin = scalePos(pos, 1.0 / coordinateScale);
        }

        BlockPos landing = findSafeSpot(target, origin);
        // 放回程门（落点处没有传送门时）：带框架的地狱门样式
        if (!(target.getBlockState(landing).getBlock() instanceof SpiritPortalBlock)) {
            buildReturnPortal(target, landing, defaultBlockState(), frameBlock.get());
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
        player.sendSystemMessage(Component.translatable(inTarget
                ? "message.goldworks.portal_back" : "message.goldworks.portal_enter"));
    }

    /** 按比例换算水平坐标（Y 不变） */
    private static BlockPos scalePos(BlockPos pos, double factor) {
        return new BlockPos((int) Math.round(pos.getX() * factor), pos.getY(),
                (int) Math.round(pos.getZ() * factor));
    }

    /** 门框方块访问器（供相对颜色门搭门框用） */
    public Block getFrameBlock() {
        return frameBlock.get();
    }

    /**
     * 在落点搭一个带框架的回程门：4 宽 5 高的门框，内部 2x3 灌满传送门。
     * 先立满门框再灌传送门：灌浆时传送门会校验门框，边框必须完整。
     */
    private void buildReturnPortal(ServerLevel target, BlockPos landing, BlockState portalState, Block frame) {
        for (int dx = -1; dx <= 2; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                boolean border = dx == -1 || dx == 2 || dy == -1 || dy == 3;
                if (border) {
                    target.setBlock(landing.offset(dx, dy, 0), frame.defaultBlockState(), 3);
                }
            }
        }
        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                target.setBlock(landing.offset(dx, dy, 0), portalState, 3);
            }
        }
    }

    /** 打掉任意一格传送门，整个连在一起的门一起消失（地狱门行为） */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!level.isClientSide && !(newState.getBlock() instanceof SpiritPortalBlock)) {
            for (Direction d : Direction.values()) {
                BlockPos n = pos.relative(d);
                if (level.getBlockState(n).getBlock() instanceof SpiritPortalBlock) {
                    level.setBlock(n, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    /** 邻居变化时重新验证门框：框架被拆导致门洞不完整时，整扇门塌掉（地狱门行为） */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                BlockPos fromPos, boolean moving) {
        super.neighborChanged(state, level, pos, neighborBlock, fromPos, moving);
        if (level.isClientSide) return;
        if (measureInterior(level, pos, frameBlock.get(), this) == null) {
            // 门框被拆，整扇门塌掉：播放传送门关闭音效
            level.playSound(null, pos, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    /** 门洞内的空位：空气或传送门方块 */
    private static boolean isEmptyAt(Level level, BlockPos pos, Block portalBlock) {
        BlockState s = level.getBlockState(pos);
        return s.isAir() || s.getBlock() == portalBlock;
    }

    /** 合法边框：框架方块、框架核心方块或传送门方块 */
    private static boolean isFrameAt(Level level, BlockPos pos, Block frameBlock, Block portalBlock) {
        Block b = level.getBlockState(pos).getBlock();
        return b == frameBlock || b == portalBlock || b instanceof FrameCoreBlock;
    }

    /**
     * 参照原版 PortalShape：门洞一定在某个竖直平面上（X 轴或 Z 轴）。
     * 从门洞内的一个空位出发，往下滑到门底、往左找到左边框，量宽量高，
     * 逐块验证上下左右边框，全部通过才返回门洞内的所有空位，否则返回 null。
     * 激活识别与拆框塌门共用同一套测量逻辑。
     */
    public static MeasuredPortal measureInterior(Level level, BlockPos cell,
                                                 Block frameBlock, Block portalBlock) {
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            Direction right = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
            Direction left = right.getOpposite();

            // 1. 往下滑到门底（原版：下方为空就继续下滑）
            BlockPos cursor = cell;
            while (isEmptyAt(level, cursor.below(), portalBlock) && cursor.getY() > level.getMinBuildHeight()) {
                cursor = cursor.below();
            }
            // 2. 往左平移到门洞左下角（原版：当前格为空就左移）
            int slide = 0;
            while (slide < MAX_WIDTH && isEmptyAt(level, cursor.relative(left), portalBlock)) {
                cursor = cursor.relative(left);
                slide++;
            }
            BlockPos bottomLeft = cursor;
            // 左边框必须是门框
            if (!isFrameAt(level, bottomLeft.relative(left), frameBlock, portalBlock)) continue;

            // 3. 量宽度：从左下角往右数连续空位
            int width = 0;
            BlockPos p = bottomLeft;
            while (width < MAX_WIDTH && isEmptyAt(level, p, portalBlock)) {
                p = p.relative(right);
                width++;
            }
            if (width < MIN_WIDTH || width > MAX_WIDTH) continue;
            if (!isFrameAt(level, p, frameBlock, portalBlock)) continue; // 右边框

            // 4. 量高度：从底行往上，整行都是空位才算一行
            int height = 0;
            boolean rowOk = true;
            while (height < MAX_HEIGHT && rowOk) {
                BlockPos rowStart = bottomLeft.above(height);
                for (int c = 0; c < width; c++) {
                    if (!isEmptyAt(level, rowStart.relative(right, c), portalBlock)) {
                        rowOk = false;
                        break;
                    }
                }
                if (rowOk) height++;
            }
            if (height < MIN_HEIGHT || height > MAX_HEIGHT) continue;

            // 5. 验证顶行、底行、左右两列全是门框（左右列检查的是门洞两侧的方块）
            boolean frameOk = true;
            for (int c = 0; c < width && frameOk; c++) {
                if (!isFrameAt(level, bottomLeft.above(height).relative(right, c), frameBlock, portalBlock)) frameOk = false;
                if (!isFrameAt(level, bottomLeft.below().relative(right, c), frameBlock, portalBlock)) frameOk = false;
            }
            for (int r = 0; r < height && frameOk; r++) {
                if (!isFrameAt(level, bottomLeft.relative(left).above(r), frameBlock, portalBlock)) frameOk = false;
                if (!isFrameAt(level, bottomLeft.above(r).relative(right, width), frameBlock, portalBlock)) frameOk = false;
            }
            if (!frameOk) continue;

            // 6. 验证通过，收集门洞内所有空位
            java.util.List<BlockPos> interior = new java.util.ArrayList<>();
            for (int r = 0; r < height; r++) {
                for (int c = 0; c < width; c++) {
                    interior.add(bottomLeft.above(r).relative(right, c));
                }
            }
            return new MeasuredPortal(interior, axis);
        }
        return null;
    }

    /** 从高处往下找安全落点：两格空气 + 下方硬地面；找不到就强造一个石台 */
    private BlockPos findSafeSpot(ServerLevel target, BlockPos origin) {
        int x = origin.getX();
        int z = origin.getZ();
        // 先看这一列上有没有现成的传送门（之前建的回程门），有就直接复用，不再新建
        BlockPos portalHit = null;
        int top = Math.min(target.getMaxBuildHeight(), 190);
        int bottom = target.getMinBuildHeight() + 1;
        for (int y = top; y > bottom; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (target.getBlockState(p).getBlock() instanceof SpiritPortalBlock) {
                portalHit = p; // 记住最低的那格传送门
            }
        }
        if (portalHit != null) {
            return portalHit;
        }
        for (int y = top; y > bottom; y--) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState ground = target.getBlockState(p.below());
            if (!ground.isAir() && ground.isSolidRender(target, p.below())
                    && target.getBlockState(p).isAir()
                    && target.getBlockState(p.above()).isAir()) {
                return p;
            }
        }
        // 找不到就在地表强造一个石台
        BlockPos surface = new BlockPos(x, top, z);
        for (int y = top; y > bottom; y--) {
            if (!target.getBlockState(new BlockPos(x, y, z)).isAir()) {
                surface = new BlockPos(x, y + 1, z);
                break;
            }
        }
        target.setBlock(surface.below(), Blocks.STONE.defaultBlockState(), 3);
        return surface;
    }
}
